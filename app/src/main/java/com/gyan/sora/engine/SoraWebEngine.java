package com.gyan.sora.engine;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import java.io.File;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Turbo web pipeline helpers: speculative DNS + TCP pre-connect for
 * speed-dial / typed domains, offline detection for cache fallback,
 * and cache-size diagnostics. All network work runs off the UI thread.
 * (WebView owns its own TLS stack, so pre-connect warms DNS + route;
 * the TLS handshake itself still happens inside WebView.)
 */
public class SoraWebEngine {
    private final ExecutorService pool = Executors.newFixedThreadPool(3);
    private final Map<String, Long> warmed = new ConcurrentHashMap<>();
    private static final long WARM_TTL_MS = 5 * 60 * 1000L;

    public void preconnect(String host) {
        if (host == null) return;
        String h = host.trim().toLowerCase(java.util.Locale.US);
        if (h.isEmpty() || !h.contains(".")) return;
        long now = System.currentTimeMillis();
        Long last = warmed.get(h);
        if (last != null && now - last < WARM_TTL_MS) return;
        warmed.put(h, now);
        pool.execute(() -> {
            try {
                InetAddress[] addrs = InetAddress.getAllByName(h);
                if (addrs.length == 0) return;
                try (Socket socket = new Socket()) {
                    socket.connect(new InetSocketAddress(addrs[0], 443), 2500);
                }
            } catch (Exception ignored) {}
        });
    }

    public void preconnectAll(List<String> hosts) {
        if (hosts == null) return;
        for (String h : hosts) preconnect(h);
    }

    public static boolean isOnline(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            Network net = cm.getActiveNetwork();
            if (net == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(net);
            return caps != null && caps.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Exception e) {
            return true;
        }
    }

    public static long dirSize(File dir) {
        if (dir == null || !dir.exists()) return 0;
        long total = 0;
        File[] files = dir.listFiles();
        if (files == null) return dir.isFile() ? dir.length() : 0;
        for (File f : files) total += f.isDirectory() ? dirSize(f) : f.length();
        return total;
    }

    /** WebView cache lives under cacheDir; report its real size. */
    public static long cacheSizeBytes(Context ctx) {
        long total = dirSize(ctx.getCacheDir());
        File codeCache = ctx.getCodeCacheDir();
        if (codeCache != null) total += dirSize(codeCache);
        return total;
    }

    public static String humanBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(java.util.Locale.US, "%.0f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(java.util.Locale.US, "%.1f MB", mb);
        return String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0);
    }
}
