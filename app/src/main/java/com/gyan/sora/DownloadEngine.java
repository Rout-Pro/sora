package com.gyan.sora;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.CookieManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Universal media downloader: direct files (4 parallel Range chunks),
 * HLS playlists (parallel segment fetch + merge/remux), pause/resume/
 * cancel/retry, saved to Downloads/Sora and indexed in MediaStore.
 * All work runs on background executors.
 */
public class DownloadEngine {
    public interface Listener { void onJobsChanged(); }

    public static class Job {
        public long id;
        public String url = "", title = "Download", quality = "", status = "Queued";
        public String error = "", savedPath = "", cookie, ua, referer;
        public boolean vault = false;
        public int progress = 0;
        public long total = 0, done = 0, speed = 0;
        final AtomicBoolean paused = new AtomicBoolean(false);
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        volatile boolean running = false;
    }

    private final Context ctx;
    private final SharedPreferences prefs;
    private final Listener listener;
    private final ExecutorService pool = Executors.newCachedThreadPool();
    public final List<Job> jobs = Collections.synchronizedList(new ArrayList<>());
    private long nextId = System.currentTimeMillis();

    public DownloadEngine(Context ctx, SharedPreferences prefs, Listener listener) {
        this.ctx = ctx.getApplicationContext();
        this.prefs = prefs;
        this.listener = listener;
        restore();
    }

    // ------------------------------------------------------------------ API

    public Job start(String url, String title, String quality,
                     String cookie, String ua, String referer) {
        return start(url, title, quality, cookie, ua, referer, false);
    }

    /** Download straight into the Private Vault (internal storage). */
    public Job start(String url, String title, String quality,
                     String cookie, String ua, String referer, boolean vault) {
        Job j = new Job();
        j.vault = vault;
        j.id = nextId++;
        j.url = url;
        j.title = (title == null || title.isEmpty()) ? fileNameOf(url) : title;
        j.quality = quality == null ? "" : quality;
        j.cookie = cookie; j.ua = ua; j.referer = referer;
        jobs.add(0, j);
        persist();
        notifyChanged();
        run(j);
        return j;
    }

    public void pause(long id) {
        Job j = byId(id);
        if (j != null && j.running) { j.paused.set(true); j.status = "Paused"; persist(); notifyChanged(); }
    }

    public void resume(long id) {
        Job j = byId(id);
        if (j == null || j.running) return;
        j.paused.set(false); j.cancelled.set(false); j.error = "";
        run(j);
    }

    public void cancel(long id) {
        Job j = byId(id);
        if (j == null) return;
        j.cancelled.set(true); j.paused.set(false);
        j.status = "Cancelled";
        LiveUpdates.cancel(ctx, notifId(j));
        persist(); notifyChanged();
    }

    public void retry(long id) { resume(id); }

    public boolean hasActive() {
        synchronized (jobs) {
            for (Job j : jobs) if (j.running) return true;
        }
        return false;
    }

    Job byId(long id) {
        synchronized (jobs) {
            for (Job j : jobs) if (j.id == id) return j;
        }
        return null;
    }

    int notifId(Job j) { return 1000 + (int) (j.id % 100000); }

    void notifyChanged() { if (listener != null) listener.onJobsChanged(); }

    // ------------------------------------------------------------ execution

    void run(Job j) {
        j.running = true;
        j.status = "Downloading";
        pool.execute(() -> {
            try {
                String lower = j.url.toLowerCase(Locale.US);
                if (lower.contains(".m3u8")) downloadHls(j);
                else if (lower.contains(".mpd")) downloadDash(j);
                else downloadFile(j);
                if (j.cancelled.get()) { j.status = "Cancelled"; }
                else if (!j.paused.get()) {
                    j.progress = 100; j.status = "Complete";
                    LiveUpdates.complete(ctx, notifId(j), j.title,
                        "Saved to Downloads/Sora");
                }
            } catch (PausedException e) {
                j.status = "Paused";
            } catch (Exception e) {
                if (j.cancelled.get()) j.status = "Cancelled";
                else {
                    j.status = "Failed";
                    j.error = e.getMessage() == null ? "Download failed" : e.getMessage();
                    LiveUpdates.complete(ctx, notifId(j), j.title, j.error);
                }
            } finally {
                j.running = false;
                j.speed = 0;
                persist();
                notifyChanged();
            }
        });
    }

    static class PausedException extends Exception {}

    void checkState(Job j) throws PausedException {
        if (j.cancelled.get()) throw new PausedException();
        if (j.paused.get()) throw new PausedException();
    }

    HttpURLConnection open(Job j, String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(60000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", j.ua != null ? j.ua
            : "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36");
        String cookie = j.cookie;
        if (cookie == null) {
            try { cookie = CookieManager.getInstance().getCookie(url); } catch (Exception ignored) {}
        }
        if (cookie != null) c.setRequestProperty("Cookie", cookie);
        if (j.referer != null) c.setRequestProperty("Referer", j.referer);
        return c;
    }

    String fetchText(Job j, String url) throws Exception {
        HttpURLConnection c = open(j, url);
        int code = c.getResponseCode();
        if (code < 200 || code >= 300) throw new Exception("HTTP " + code + " fetching playlist");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(c.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
        } finally { c.disconnect(); }
        return sb.toString();
    }

    // ------------------------------------------------------------ direct file

    void downloadFile(Job j) throws Exception {
        HttpURLConnection head = open(j, j.url);
        head.setRequestMethod("HEAD");
        long total = -1;
        boolean ranges = false;
        try {
            int code = head.getResponseCode();
            if (code >= 200 && code < 300) {
                total = head.getContentLengthLong();
                String ar = head.getHeaderField("Accept-Ranges");
                ranges = ar != null && ar.toLowerCase(Locale.US).contains("bytes");
            }
        } catch (Exception ignored) {
        } finally { head.disconnect(); }

        File dir = new File(ctx.getCacheDir(), "sora-dl/" + j.id);
        dir.mkdirs();
        if (total > 4 * 1024 * 1024 && ranges) {
            downloadChunked(j, dir, total);
        } else {
            downloadSingle(j, dir, total);
        }
        if (j.paused.get() || j.cancelled.get()) throw new PausedException();
        File merged = new File(dir, "merged.bin");
        publish(j, merged);
    }

    void downloadSingle(Job j, File dir, long total) throws Exception {
        File part = new File(dir, "part0");
        long have = part.exists() ? part.length() : 0;
        HttpURLConnection c = open(j, j.url);
        if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
        int code = c.getResponseCode();
        if (code != 200 && code != 206) throw new Exception("HTTP " + code);
        if (code == 200) have = 0;
        if (total <= 0) total = c.getContentLengthLong() + have;
        j.total = total;
        copyStream(j, c.getInputStream(), part, have > 0, new AtomicLong(have));
        c.disconnect();
        File merged = new File(dir, "merged.bin");
        if (merged.exists()) merged.delete();
        if (!part.renameTo(merged)) copyFile(part, merged);
    }

    void downloadChunked(Job j, File dir, long total) throws Exception {
        j.total = total;
        int chunks = 4;
        long chunkSize = (total + chunks - 1) / chunks;
        AtomicLong done = new AtomicLong(0);
        for (int i = 0; i < chunks; i++) {
            File p = new File(dir, "part" + i);
            if (p.exists()) done.addAndGet(p.length());
        }
        List<Future<?>> futures = new ArrayList<>();
        ExecutorService chunkPool = Executors.newFixedThreadPool(chunks);
        final Exception[] failure = new Exception[1];
        for (int i = 0; i < chunks; i++) {
            final int idx = i;
            final long start = idx * chunkSize;
            final long end = Math.min(total - 1, start + chunkSize - 1);
            futures.add(chunkPool.submit(() -> {
                try {
                    File part = new File(dir, "part" + idx);
                    long have = part.exists() ? part.length() : 0;
                    if (have >= end - start + 1) return;
                    HttpURLConnection c = open(j, j.url);
                    c.setRequestProperty("Range", "bytes=" + (start + have) + "-" + end);
                    int code = c.getResponseCode();
                    if (code != 206 && code != 200) throw new Exception("HTTP " + code);
                    copyStream(j, c.getInputStream(), part, have > 0, done);
                    c.disconnect();
                } catch (PausedException e) {
                    // pause/cancel: keep partial chunks for resume
                } catch (Exception e) {
                    failure[0] = e;
                }
            }));
        }
        for (Future<?> f : futures) {
            try { f.get(); } catch (Exception ignored) {}
        }
        chunkPool.shutdown();
        if (j.paused.get() || j.cancelled.get()) throw new PausedException();
        if (failure[0] != null) throw failure[0];
        File merged = new File(dir, "merged.bin");
        try (FileOutputStream out = new FileOutputStream(merged)) {
            byte[] buf = new byte[65536];
            for (int i = 0; i < chunks; i++) {
                File p = new File(dir, "part" + i);
                try (FileInputStream in = new FileInputStream(p)) {
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
            }
        }
    }

    void copyStream(Job j, InputStream in, File dest, boolean append,
                    AtomicLong doneCounter) throws Exception {
        long lastTime = System.currentTimeMillis();
        long lastDone = doneCounter.get();
        try (FileOutputStream out = new FileOutputStream(dest, append)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                checkState(j);
                out.write(buf, 0, n);
                long d = doneCounter.addAndGet(n);
                j.done = d;
                if (j.total > 0) j.progress = (int) Math.min(99, d * 100 / j.total);
                long now = System.currentTimeMillis();
                if (now - lastTime >= 700) {
                    j.speed = (d - lastDone) * 1000 / Math.max(1, now - lastTime);
                    lastTime = now; lastDone = d;
                    LiveUpdates.progress(ctx, notifId(j), j.title, j.progress,
                        j.speed, j.done, j.total);
                    notifyChanged();
                }
            }
        }
    }

    // ------------------------------------------------------------------ HLS

    void downloadHls(Job j) throws Exception {
        String playlist = fetchText(j, j.url);
        if (playlist.contains("#EXT-X-STREAM-INF")) {
            // Master playlist: pick variant closest to requested quality.
            String variant = pickVariant(playlist, j.url, j.quality);
            if (variant == null) throw new Exception("No playable stream in playlist");
            playlist = fetchText(j, variant);
            j.url = variant;
        }
        if (playlist.contains("#EXT-X-KEY")) {
            String keyLine = "";
            for (String line : playlist.split("\n"))
                if (line.startsWith("#EXT-X-KEY")) keyLine = line;
            if (!keyLine.contains("METHOD=NONE"))
                throw new Exception("DRM-protected stream cannot be downloaded");
        }
        List<String> segments = new ArrayList<>();
        for (String line : playlist.split("\n")) {
            line = line.trim();
            if (!line.isEmpty() && !line.startsWith("#"))
                segments.add(resolve(j.url, line));
        }
        if (segments.isEmpty()) throw new Exception("No segments in HLS playlist");
        j.total = segments.size();
        File dir = new File(ctx.getCacheDir(), "sora-dl/" + j.id);
        dir.mkdirs();
        AtomicLong doneSegs = new AtomicLong(0);
        long lastTime = System.currentTimeMillis();
        ExecutorService segPool = Executors.newFixedThreadPool(4);
        List<Future<?>> futures = new ArrayList<>();
        final Exception[] failure = new Exception[1];
        for (int i = 0; i < segments.size(); i++) {
            final int idx = i;
            final String segUrl = segments.get(i);
            futures.add(segPool.submit(() -> {
                try {
                    File seg = new File(dir, "seg" + idx + ".ts");
                    if (seg.exists() && seg.length() > 0) {
                        doneSegs.incrementAndGet();
                        return;
                    }
                    checkState(j);
                    HttpURLConnection c = open(j, segUrl);
                    int code = c.getResponseCode();
                    if (code < 200 || code >= 300) throw new Exception("Segment HTTP " + code);
                    File tmp = new File(dir, "seg" + idx + ".tmp");
                    try (InputStream in = c.getInputStream();
                         FileOutputStream out = new FileOutputStream(tmp)) {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            checkState(j);
                            out.write(buf, 0, n);
                        }
                    }
                    c.disconnect();
                    tmp.renameTo(seg);
                    long d = doneSegs.incrementAndGet();
                    j.done = d;
                    j.progress = (int) Math.min(99, d * 100 / segments.size());
                    LiveUpdates.progress(ctx, notifId(j), j.title, j.progress, 0, d, segments.size());
                    notifyChanged();
                } catch (PausedException e) {
                    // keep finished segments for resume
                } catch (Exception e) {
                    failure[0] = e;
                }
            }));
        }
        for (Future<?> f : futures) {
            try { f.get(); } catch (Exception ignored) {}
        }
        segPool.shutdown();
        if (j.paused.get() || j.cancelled.get()) throw new PausedException();
        if (failure[0] != null) throw failure[0];

        // Merge segments in order, then try a real MP4 remux.
        File mergedTs = new File(dir, "merged.ts");
        try (FileOutputStream out = new FileOutputStream(mergedTs)) {
            byte[] buf = new byte[65536];
            for (int i = 0; i < segments.size(); i++) {
                File seg = new File(dir, "seg" + i + ".ts");
                try (FileInputStream in = new FileInputStream(seg)) {
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
            }
        }
        File merged = new File(dir, "merged.bin");
        boolean remuxed = false;
        try { remuxed = remuxToMp4(mergedTs, merged); } catch (Exception ignored) {}
        if (!remuxed) {
            // TS bytes in an .mp4 name still play in most players/Gallery.
            if (merged.exists()) merged.delete();
            copyFile(mergedTs, merged);
        }
        if (!j.title.toLowerCase(Locale.US).endsWith(".mp4"))
            j.title = stripExt(j.title) + ".mp4";
        publish(j, merged);
    }

    String pickVariant(String master, String baseUrl, String quality) {
        int want = 0;
        if (quality != null) {
            java.util.regex.Matcher m =
                java.util.regex.Pattern.compile("(\\d{3,4})p").matcher(quality);
            if (m.find()) want = Integer.parseInt(m.group(1));
        }
        String best = null;
        int bestHeight = -1, bestDiff = Integer.MAX_VALUE;
        String[] lines = master.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (!line.startsWith("#EXT-X-STREAM-INF")) continue;
            int height = 0;
            java.util.regex.Matcher m =
                java.util.regex.Pattern.compile("RESOLUTION=\\d+x(\\d+)").matcher(line);
            if (m.find()) height = Integer.parseInt(m.group(1));
            for (int k = i + 1; k < lines.length; k++) {
                String uri = lines[k].trim();
                if (uri.isEmpty() || uri.startsWith("#")) continue;
                if (want == 0) {
                    if (height > bestHeight) { bestHeight = height; best = resolve(baseUrl, uri); }
                } else {
                    int diff = Math.abs(height - want);
                    if (diff < bestDiff) { bestDiff = diff; best = resolve(baseUrl, uri); }
                }
                break;
            }
        }
        return best;
    }

    void downloadDash(Job j) throws Exception {
        String mpd = fetchText(j, j.url);
        if (mpd.contains("ContentProtection"))
            throw new Exception("DRM-protected stream cannot be downloaded");
        throw new Exception("DASH (.mpd) streams are not supported yet — "
            + "open the page and use the ↓ Video badge for a direct stream");
    }

    /** Remux TS -> MP4 with MediaExtractor/MediaMuxer. False if unsupported. */
    boolean remuxToMp4(File in, File out) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        ex.setDataSource(in.getAbsolutePath());
        int tracks = ex.getTrackCount();
        if (tracks == 0) { ex.release(); return false; }
        if (out.exists()) out.delete();
        MediaMuxer muxer = new MediaMuxer(out.getAbsolutePath(),
            MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        int[] map = new int[tracks];
        for (int i = 0; i < tracks; i++) {
            MediaFormat f = ex.getTrackFormat(i);
            String mime = f.getString(MediaFormat.KEY_MIME);
            if (mime == null || !(mime.startsWith("video/") || mime.startsWith("audio/"))) {
                map[i] = -1;
                continue;
            }
            ex.selectTrack(i);
            map[i] = muxer.addTrack(f);
        }
        muxer.start();
        ByteBuffer buf = ByteBuffer.allocate(1024 * 1024);
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        long lastPts = -1;
        while (true) {
            int track = ex.getSampleTrackIndex();
            if (track < 0) break;
            info.offset = 0;
            info.size = ex.readSampleData(buf, 0);
            if (info.size < 0) break;
            long pts = ex.getSampleTime();
            if (pts < 0) pts = lastPts < 0 ? 0 : lastPts + 40000;
            if (pts <= lastPts) pts = lastPts + 1000;
            lastPts = pts;
            info.presentationTimeUs = pts;
            info.flags = (ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0
                ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0;
            if (map[track] >= 0) muxer.writeSampleData(map[track], buf, info);
            ex.advance();
        }
        muxer.stop();
        muxer.release();
        ex.release();
        return out.length() > 0;
    }

    // -------------------------------------------------------------- publish

    void publish(Job j, File file) throws Exception {
        String name = sanitize(j.title);
        if (!name.contains(".")) name += extOf(j.url);
        String mime = mimeOf(name);
        if (j.vault) {
            File dir = new File(ctx.getFilesDir(), "sora_vault");
            if (!dir.exists()) dir.mkdirs();
            File nomedia = new File(dir, ".nomedia");
            try { if (!nomedia.exists()) nomedia.createNewFile(); }
            catch (Exception ignored) {}
            File dest = new File(dir, name);
            copyFile(file, dest);
            j.savedPath = "Private Vault/" + name;
            return;
        }
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Downloads.DISPLAY_NAME, name);
            v.put(MediaStore.Downloads.MIME_TYPE, mime);
            v.put(MediaStore.Downloads.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS + "/Sora");
            v.put(MediaStore.Downloads.IS_PENDING, 1);
            Uri uri = ctx.getContentResolver().insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new Exception("Could not create file in Downloads/Sora");
            try (InputStream in = new FileInputStream(file);
                 OutputStream out = ctx.getContentResolver().openOutputStream(uri)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            v.clear();
            v.put(MediaStore.Downloads.IS_PENDING, 0);
            ctx.getContentResolver().update(uri, v, null, null);
            j.savedPath = "Downloads/Sora/" + name;
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), "Sora");
            dir.mkdirs();
            File dest = new File(dir, name);
            copyFile(file, dest);
            j.savedPath = dest.getAbsolutePath();
        }
    }

    static void copyFile(File a, File b) throws Exception {
        try (FileInputStream in = new FileInputStream(a);
             FileOutputStream out = new FileOutputStream(b)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    // -------------------------------------------------------------- helpers

    public static String fileNameOf(String url) {
        try {
            String path = Uri.parse(url).getLastPathSegment();
            if (path != null && !path.isEmpty()) return sanitize(path);
        } catch (Exception ignored) {}
        return "sora-video.mp4";
    }

    static String sanitize(String name) {
        String s = name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        return s.isEmpty() ? "sora-video.mp4" : s;
    }

    static String stripExt(String name) {
        int i = name.lastIndexOf('.');
        return i > 0 ? name.substring(0, i) : name;
    }

    static String extOf(String url) {
        String lower = url.toLowerCase(Locale.US);
        for (String e : new String[]{".mp4", ".webm", ".mkv", ".mp3", ".m4a", ".pdf", ".apk", ".jpg", ".png", ".webp"})
            if (lower.contains(e)) return e;
        return ".mp4";
    }

    static String mimeOf(String name) {
        String l = name.toLowerCase(Locale.US);
        if (l.endsWith(".mp4")) return "video/mp4";
        if (l.endsWith(".webm")) return "video/webm";
        if (l.endsWith(".mkv")) return "video/x-matroska";
        if (l.endsWith(".mp3")) return "audio/mpeg";
        if (l.endsWith(".m4a")) return "audio/mp4";
        if (l.endsWith(".pdf")) return "application/pdf";
        if (l.endsWith(".apk")) return "application/vnd.android.package-archive";
        if (l.endsWith(".jpg") || l.endsWith(".jpeg")) return "image/jpeg";
        if (l.endsWith(".png")) return "image/png";
        if (l.endsWith(".webp")) return "image/webp";
        if (l.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }

    static String resolve(String base, String rel) {
        try { return new URL(new URL(base), rel).toString(); }
        catch (Exception e) { return rel; }
    }

    // ----------------------------------------------------------- persistence

    void persist() {
        try {
            JSONArray arr = new JSONArray();
            synchronized (jobs) {
                for (int i = 0; i < Math.min(jobs.size(), 30); i++) {
                    Job j = jobs.get(i);
                    JSONObject o = new JSONObject();
                    o.put("id", j.id); o.put("url", j.url); o.put("title", j.title);
                    o.put("quality", j.quality); o.put("status", j.status);
                    o.put("progress", j.progress); o.put("error", j.error);
                    o.put("savedPath", j.savedPath);
                    o.put("vault", j.vault);
                    arr.put(o);
                }
            }
            prefs.edit().putString("dlJobs", arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    void restore() {
        try {
            JSONArray arr = new JSONArray(prefs.getString("dlJobs", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Job j = new Job();
                j.id = o.optLong("id", nextId++);
                j.url = o.optString("url"); j.title = o.optString("title", "Download");
                j.quality = o.optString("quality");
                j.status = o.optString("status", "Paused");
                if ("Downloading".equals(j.status) || "Queued".equals(j.status))
                    j.status = "Paused";
                j.progress = o.optInt("progress");
                j.error = o.optString("error");
                j.savedPath = o.optString("savedPath");
                j.vault = o.optBoolean("vault", false);
                jobs.add(j);
            }
        } catch (Exception ignored) {}
    }

    public JSONArray toJson() {
        JSONArray out = new JSONArray();
        synchronized (jobs) {
            for (Job j : jobs) {
                try {
                    JSONObject o = new JSONObject();
                    o.put("id", j.id);
                    o.put("title", j.title);
                    o.put("quality", j.quality);
                    o.put("progress", j.progress);
                    o.put("status", j.status);
                    o.put("error", j.error);
                    o.put("speed", j.speed);
                    o.put("savedPath", j.savedPath);
                    o.put("vault", j.vault);
                    out.put(o);
                } catch (Exception ignored) {}
            }
        }
        return out;
    }
}
