package com.gyan.sora.engine;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hybrid intent router + live snippet fetcher + autocomplete.
 * Snippets come from Tavily / Serper / Exa when the user added a key,
 * otherwise the zero-key DuckDuckGo instant + HTML endpoints.
 */
public class SoraSearchEngine {

    public static class Snippet {
        public final String title, url, text;
        Snippet(String title, String url, String text) {
            this.title = title; this.url = url; this.text = text;
        }
    }

    // ---------------------------------------------------------- intent

    public static boolean looksLikeUrl(String q) {
        if (q == null) return false;
        q = q.trim();
        if (q.isEmpty() || q.contains(" ")) return false;
        String lower = q.toLowerCase(Locale.US);
        if (lower.startsWith("http://") || lower.startsWith("https://")) return true;
        if (lower.startsWith("localhost") || lower.matches("\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?"))
            return true;
        String host = q.split("[/?#]")[0];
        return host.contains(".") && !host.endsWith(".")
            && host.matches("[A-Za-z0-9\\-._~:%]+")
            && host.substring(host.lastIndexOf('.') + 1)
                .matches("[A-Za-z]{2,24}");
    }

    public static String normalizeUrl(String q) {
        q = q.trim();
        String lower = q.toLowerCase(Locale.US);
        String url;
        if (lower.startsWith("http://") || lower.startsWith("https://")) url = q;
        else if (lower.startsWith("localhost")
                || lower.matches("\\d{1,3}(\\.\\d{1,3}){3}.*")) url = "http://" + q;
        else url = "https://" + q;
        return encodeUtf8(url);
    }

    /** Percent-encode non-ASCII / spaces in path+query, keep URL structure. */
    static String encodeUtf8(String url) {
        StringBuilder out = new StringBuilder();
        for (byte b : url.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xff;
            if (c < 128 && c != ' ' && c != '"' && c != '<' && c != '>'
                    && c != '`' && c != '{' && c != '}' && c != '|' && c != '^') {
                out.append((char) c);
            } else {
                out.append('%').append(String.format("%02X", c));
            }
        }
        return out.toString();
    }

    private static final String[] QUESTION_STARTS = {
        "what", "how", "why", "who", "whom", "when", "where", "which",
        "best", "compare", "explain", "define", "is", "are", "can", "should",
        "kya", "kaise", "kyu", "kyun", "kaun", "kab", "kahan", "konsa",
        "kaunsa", "batao", "samjhao"
    };

    public static boolean isQuestion(String q) {
        if (q == null) return false;
        String t = q.trim().toLowerCase(Locale.US);
        if (t.isEmpty()) return false;
        if (t.endsWith("?")) return true;
        String first = t.split("\\s+")[0].replaceAll("[^a-z]", "");
        for (String s : QUESTION_STARTS) if (s.equals(first)) return true;
        return t.contains(" vs ") || t.contains(" versus ")
            || t.startsWith("tell me") || t.startsWith("difference between");
    }

    /** Persisted search-engine registry (id -> label + query template). */
    public static final String[][] ENGINES = {
        {"google", "Google", "https://www.google.com/search?q=%s"},
        {"duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q=%s"},
        {"brave", "Brave", "https://search.brave.com/search?q=%s"},
        {"bing", "Bing", "https://www.bing.com/search?q=%s"},
        {"startpage", "Startpage", "https://www.startpage.com/sp/search?query=%s"},
        {"yahoo", "Yahoo", "https://search.yahoo.com/search?p=%s"},
        {"youtube", "YouTube", "https://www.youtube.com/results?search_query=%s"},
    };

    public static String engineId(String engine) {
        if (engine != null) {
            String e = engine.trim().toLowerCase(Locale.US);
            for (String[] row : ENGINES)
                if (row[0].equals(e) || row[1].equalsIgnoreCase(engine.trim()))
                    return row[0];
            if (e.contains("duck")) return "duckduckgo";
            if (e.contains("brave")) return "brave";
            if (e.contains("bing")) return "bing";
            if (e.contains("startpage")) return "startpage";
            if (e.contains("yahoo")) return "yahoo";
            if (e.contains("youtube")) return "youtube";
        }
        return "google";
    }

    public static String engineLabel(String engine) {
        String id = engineId(engine);
        for (String[] row : ENGINES) if (row[0].equals(id)) return row[1];
        return "Google";
    }

    public static String searchUrl(String query, String engine) {
        String e;
        try { e = URLEncoder.encode(query, "UTF-8"); }
        catch (Exception ex) { e = query; }
        String id = engineId(engine);
        for (String[] row : ENGINES)
            if (row[0].equals(id)) return String.format(row[2], e);
        return "https://www.google.com/search?q=" + e;
    }

    // ------------------------------------------------------ autocomplete

    /** DuckDuckGo suggest JSON. Returns up to 6 suggestions. */
    public static List<String> autocomplete(String query, BooleanSupplier cancelled) {
        List<String> out = new ArrayList<>();
        try {
            String url = "https://duckduckgo.com/ac/?q="
                + URLEncoder.encode(query, "UTF-8") + "&type=list";
            String body = httpGet(url, 4000);
            if (body == null || cancelled.getAsBoolean()) return out;
            JSONArray arr = new JSONArray(body);
            if (arr.length() > 1 && arr.optJSONArray(1) != null) {
                JSONArray sugg = arr.getJSONArray(1);
                for (int i = 0; i < sugg.length() && out.size() < 6; i++) {
                    String s = sugg.optString(i, "");
                    if (!s.isEmpty()) out.add(s);
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    // ---------------------------------------------------------- snippets

    public static List<Snippet> fetchSnippets(String query, SecureKeys keys,
                                              BooleanSupplier cancelled) {
        String tavily = keys.get(SecureKeys.TAVILY);
        if (tavily != null && !tavily.isEmpty()) {
            List<Snippet> r = tavilySnippets(query, tavily);
            if (!r.isEmpty() || cancelled.getAsBoolean()) return r;
        }
        String serper = keys.get(SecureKeys.SERPER);
        if (serper != null && !serper.isEmpty()) {
            List<Snippet> r = serperSnippets(query, serper);
            if (!r.isEmpty() || cancelled.getAsBoolean()) return r;
        }
        String exa = keys.get(SecureKeys.EXA);
        if (exa != null && !exa.isEmpty()) {
            List<Snippet> r = exaSnippets(query, exa);
            if (!r.isEmpty() || cancelled.getAsBoolean()) return r;
        }
        return duckSnippets(query, cancelled);
    }

    private static List<Snippet> tavilySnippets(String query, String key) {
        List<Snippet> out = new ArrayList<>();
        try {
            JSONObject body = new JSONObject()
                .put("api_key", key).put("query", query).put("max_results", 5);
            String resp = httpPost("https://api.tavily.com/search",
                body.toString(), null);
            JSONArray results = new JSONObject(resp).optJSONArray("results");
            if (results != null)
                for (int i = 0; i < results.length() && out.size() < 5; i++) {
                    JSONObject r = results.optJSONObject(i);
                    if (r != null) out.add(new Snippet(r.optString("title"),
                        r.optString("url"), r.optString("content")));
                }
        } catch (Exception ignored) {}
        return out;
    }

    private static List<Snippet> serperSnippets(String query, String key) {
        List<Snippet> out = new ArrayList<>();
        try {
            JSONObject body = new JSONObject().put("q", query).put("num", 5);
            String resp = httpPost("https://google.serper.dev/search",
                body.toString(), key);
            JSONArray organic = new JSONObject(resp).optJSONArray("organic");
            if (organic != null)
                for (int i = 0; i < organic.length() && out.size() < 5; i++) {
                    JSONObject r = organic.optJSONObject(i);
                    if (r != null) out.add(new Snippet(r.optString("title"),
                        r.optString("link"), r.optString("snippet")));
                }
        } catch (Exception ignored) {}
        return out;
    }

    private static List<Snippet> exaSnippets(String query, String key) {
        List<Snippet> out = new ArrayList<>();
        try {
            JSONObject body = new JSONObject().put("query", query)
                .put("numResults", 5)
                .put("contents", new JSONObject().put("text",
                    new JSONObject().put("maxCharacters", 500)));
            HttpURLConnection conn = (HttpURLConnection)
                new URL("https://api.exa.ai/search").openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("x-api-key", key);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            String resp = readAll(conn);
            JSONArray results = new JSONObject(resp).optJSONArray("results");
            if (results != null)
                for (int i = 0; i < results.length() && out.size() < 5; i++) {
                    JSONObject r = results.optJSONObject(i);
                    if (r != null) out.add(new Snippet(r.optString("title"),
                        r.optString("url"), r.optString("text")));
                }
        } catch (Exception ignored) {}
        return out;
    }

    private static List<Snippet> duckSnippets(String query, BooleanSupplier cancelled) {
        List<Snippet> out = new ArrayList<>();
        try {
            String instant = httpGet("https://api.duckduckgo.com/?q="
                + URLEncoder.encode(query, "UTF-8")
                + "&format=json&no_html=1&skip_disambig=1", 8000);
            if (instant != null) {
                JSONObject j = new JSONObject(instant);
                String abs = j.optString("AbstractText", "");
                if (!abs.isEmpty())
                    out.add(new Snippet(j.optString("Heading", query),
                        j.optString("AbstractURL", ""), abs));
                JSONArray topics = j.optJSONArray("RelatedTopics");
                if (topics != null)
                    for (int i = 0; i < topics.length() && out.size() < 5; i++) {
                        JSONObject t = topics.optJSONObject(i);
                        if (t == null) continue;
                        String text = t.optString("Text", "");
                        if (!text.isEmpty())
                            out.add(new Snippet(text, t.optString("FirstURL", ""), text));
                    }
            }
        } catch (Exception ignored) {}
        if (out.size() >= 3 || cancelled.getAsBoolean()) return out;
        try {
            String html = httpGet("https://html.duckduckgo.com/html/?q="
                + URLEncoder.encode(query, "UTF-8"), 10000);
            if (html != null) {
                Pattern p = Pattern.compile(
                    "result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>.*?"
                        + "result__snippet\"[^>]*>(.*?)</a>",
                    Pattern.DOTALL);
                Matcher m = p.matcher(html);
                while (m.find() && out.size() < 5) {
                    String url = unescape(m.group(1));
                    int u = url.indexOf("uddg=");
                    if (u >= 0) {
                        String enc = url.substring(u + 5);
                        int amp = enc.indexOf('&');
                        if (amp >= 0) enc = enc.substring(0, amp);
                        url = java.net.URLDecoder.decode(enc, "UTF-8");
                    }
                    out.add(new Snippet(stripTags(m.group(2)), url,
                        stripTags(m.group(3))));
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    // ------------------------------------------------------------- http

    static String httpGet(String url, int timeoutMs) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setRequestProperty("User-Agent",
                "Mozilla/5.0 (Linux; Android 14) SoraBrowser/3.2");
            return readAll(conn);
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String httpPost(String url, String json, String apiKeyHeader)
            throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(12000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        if (apiKeyHeader != null) conn.setRequestProperty("X-API-KEY", apiKeyHeader);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(json.getBytes(StandardCharsets.UTF_8));
        }
        try {
            return readAll(conn);
        } finally {
            conn.disconnect();
        }
    }

    private static String readAll(HttpURLConnection conn) throws Exception {
        int code = conn.getResponseCode();
        InputStream in = code >= 200 && code < 300
            ? conn.getInputStream() : conn.getErrorStream();
        if (in == null) return null;
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
        }
        return sb.toString();
    }

    private static String stripTags(String s) {
        return unescape(s.replaceAll("<[^>]+>", "")).trim();
    }

    private static String unescape(String s) {
        return s.replace("&amp;", "&").replace("&quot;", "\"")
            .replace("&#x27;", "'").replace("&lt;", "<").replace("&gt;", ">");
    }
}
