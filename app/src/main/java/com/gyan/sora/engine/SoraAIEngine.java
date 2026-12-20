package com.gyan.sora.engine;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Streaming multi-provider AI with automatic failover.
 *
 * Fast tasks:  Groq -> Gemini Flash -> OpenRouter :free -> Pollinations.
 * Long tasks:  Gemini Flash -> Groq -> OpenRouter :free -> Pollinations.
 * A provider is skipped when its key is absent and abandoned on
 * HTTP 429 / 5xx / timeout, as long as it has not emitted tokens yet
 * (after partial output we stop rather than duplicate the answer).
 * Pollinations is the zero-key last resort; if it is also unreachable
 * the listener gets an honest NOT CONFIGURED / unavailable message.
 */
public class SoraAIEngine {
    public enum Task { FAST, LONG }

    public interface Listener {
        void onProvider(String providerLabel);
        void onToken(String token);
        void onDone(String providerLabel);
        void onError(String message);
    }

    private static final MediaType JSON =
        MediaType.get("application/json; charset=utf-8");

    private final SecureKeys keys;
    private final OkHttpClient http = new OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build();
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final AtomicInteger generation = new AtomicInteger();
    private volatile okhttp3.Call currentCall;

    public SoraAIEngine(SecureKeys keys) { this.keys = keys; }

    /** Cancels any in-flight stream (tab switch, clear, new request). */
    public void cancel() {
        generation.incrementAndGet();
        okhttp3.Call c = currentCall;
        if (c != null) c.cancel();
    }

    public void stream(String prompt, Task task, Listener listener) {
        final int gen = generation.incrementAndGet();
        okhttp3.Call old = currentCall;
        if (old != null) old.cancel();
        pool.execute(() -> run(prompt, task, listener, gen));
    }

    private boolean alive(int gen) { return gen == generation.get(); }

    private void run(String prompt, Task task, Listener listener, int gen) {
        List<String> chain = new ArrayList<>();
        if (task == Task.LONG) {
            chain.add(SecureKeys.GEMINI);
            chain.add(SecureKeys.GROQ);
            chain.add(SecureKeys.OPENROUTER);
        } else {
            chain.add(SecureKeys.GROQ);
            chain.add(SecureKeys.GEMINI);
            chain.add(SecureKeys.OPENROUTER);
        }
        chain.add("pollinations");

        String lastError = null;
        for (String provider : chain) {
            if (!alive(gen)) return;
            String key = "pollinations".equals(provider) ? null : keys.get(provider);
            if (!"pollinations".equals(provider) && (key == null || key.isEmpty()))
                continue;
            boolean[] emitted = {false};
            try {
                listener.onProvider(label(provider));
                streamProvider(provider, key, prompt, gen, token -> {
                    emitted[0] = true;
                    listener.onToken(token);
                });
                if (!alive(gen)) return;
                if (emitted[0]) { listener.onDone(label(provider)); return; }
                lastError = label(provider) + " returned an empty answer";
            } catch (Exception e) {
                if (!alive(gen)) return;
                lastError = label(provider) + ": " + shortMsg(e);
                if (emitted[0]) {
                    listener.onError("Stream interrupted (" + lastError + ")");
                    return;
                }
                // 429 / 5xx / timeout / network: fall through to next provider.
            }
        }
        if (!alive(gen)) return;
        listener.onError(keys.hasAnyAi()
            ? "All AI providers are unavailable right now. " + (lastError == null ? "" : lastError)
            : "Sora AI — NOT CONFIGURED. Add your own Groq, Gemini or OpenRouter "
                + "key in Settings → API Keys & Engine. Keys stay encrypted in this app only. "
                + (lastError == null ? "" : "(" + lastError + ")"));
    }

    private interface TokenSink { void token(String t); }

    private void streamProvider(String provider, String key, String prompt,
                                int gen, TokenSink sink) throws Exception {
        switch (provider) {
            case SecureKeys.GROQ:
                streamOpenAi("https://api.groq.com/openai/v1/chat/completions",
                    key, "llama-3.3-70b-versatile", prompt, gen, sink);
                break;
            case SecureKeys.OPENROUTER:
                streamOpenAi("https://openrouter.ai/api/v1/chat/completions",
                    key, "meta-llama/llama-3.3-70b-instruct:free", prompt, gen, sink);
                break;
            case SecureKeys.GEMINI:
                streamGemini(key, prompt, gen, sink);
                break;
            default:
                streamPollinations(prompt, gen, sink);
        }
    }

    private void streamOpenAi(String endpoint, String key, String model,
                              String prompt, int gen, TokenSink sink) throws Exception {
        JSONObject message = new JSONObject().put("role", "user").put("content", prompt);
        JSONObject body = new JSONObject()
            .put("model", model)
            .put("stream", true)
            .put("messages", new JSONArray().put(message));
        Request req = new Request.Builder().url(endpoint)
            .header("Authorization", "Bearer " + key)
            .post(RequestBody.create(body.toString(), JSON))
            .build();
        executeSse(req, gen, line -> {
            try {
                JSONObject json = new JSONObject(line);
                JSONArray choices = json.optJSONArray("choices");
                if (choices == null || choices.length() == 0) return;
                JSONObject delta = choices.optJSONObject(0) == null ? null
                    : choices.optJSONObject(0).optJSONObject("delta");
                String text = delta == null ? "" : delta.optString("content", "");
                if (!text.isEmpty()) sink.token(text);
            } catch (Exception ignored) {}
        });
    }

    private void streamGemini(String key, String prompt, int gen,
                              TokenSink sink) throws Exception {
        JSONObject part = new JSONObject().put("text", prompt);
        JSONObject content = new JSONObject().put("parts", new JSONArray().put(part));
        JSONObject body = new JSONObject().put("contents", new JSONArray().put(content));
        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
            + "gemini-2.0-flash:streamGenerateContent?alt=sse&key="
            + URLEncoder.encode(key, "UTF-8");
        Request req = new Request.Builder().url(url)
            .post(RequestBody.create(body.toString(), JSON))
            .build();
        executeSse(req, gen, line -> {
            try {
                JSONObject json = new JSONObject(line);
                JSONArray candidates = json.optJSONArray("candidates");
                if (candidates == null || candidates.length() == 0) return;
                JSONObject c = candidates.optJSONObject(0) == null ? null
                    : candidates.optJSONObject(0).optJSONObject("content");
                JSONArray parts = c == null ? null : c.optJSONArray("parts");
                if (parts == null) return;
                for (int i = 0; i < parts.length(); i++) {
                    String text = parts.optJSONObject(i) == null ? ""
                        : parts.optJSONObject(i).optString("text", "");
                    if (!text.isEmpty()) sink.token(text);
                }
            } catch (Exception ignored) {}
        });
    }

    /** Zero-key fallback. Plain-text endpoint, read in chunks. */
    private void streamPollinations(String prompt, int gen,
                                    TokenSink sink) throws Exception {
        String trimmed = prompt.length() > 6000 ? prompt.substring(0, 6000) : prompt;
        String url = "https://text.pollinations.ai/"
            + URLEncoder.encode(trimmed, "UTF-8").replace("+", "%20")
            + "?model=openai";
        Request req = new Request.Builder().url(url)
            .header("User-Agent", "SoraBrowser/3.2 Android")
            .get().build();
        okhttp3.Call call = http.newCall(req);
        currentCall = call;
        try (Response resp = call.execute()) {
            if (!resp.isSuccessful())
                throw new Exception("HTTP " + resp.code());
            if (resp.body() == null) throw new Exception("empty response");
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    resp.body().byteStream(), StandardCharsets.UTF_8))) {
                char[] buf = new char[256];
                int n;
                while (alive(gen) && (n = reader.read(buf)) > 0)
                    sink.token(new String(buf, 0, n));
            }
        }
    }

    private interface LineSink { void line(String json); }

    private void executeSse(Request req, int gen, LineSink sink) throws Exception {
        okhttp3.Call call = http.newCall(req);
        currentCall = call;
        try (Response resp = call.execute()) {
            if (!resp.isSuccessful()) {
                String detail = "";
                try {
                    if (resp.body() != null) {
                        String b = resp.body().string();
                        detail = b.length() > 160 ? b.substring(0, 160) : b;
                    }
                } catch (Exception ignored) {}
                throw new Exception("HTTP " + resp.code()
                    + (detail.isEmpty() ? "" : " " + detail));
            }
            if (resp.body() == null) throw new Exception("empty response");
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    resp.body().byteStream(), StandardCharsets.UTF_8))) {
                String line;
                while (alive(gen) && (line = reader.readLine()) != null) {
                    line = line.trim();
                    if (!line.startsWith("data:")) continue;
                    String data = line.substring(5).trim();
                    if (data.isEmpty() || "[DONE]".equals(data)) continue;
                    sink.line(data);
                }
            }
        }
    }

    static String label(String provider) {
        switch (provider) {
            case SecureKeys.GROQ: return "Groq";
            case SecureKeys.GEMINI: return "Gemini Flash";
            case SecureKeys.OPENROUTER: return "OpenRouter";
            default: return "Pollinations (zero-key)";
        }
    }

    private static String shortMsg(Exception e) {
        String m = e.getMessage();
        if (m == null || m.isEmpty()) m = e.getClass().getSimpleName();
        return m.length() > 200 ? m.substring(0, 200) : m;
    }
}
