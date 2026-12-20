package com.gyan.sora;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Origin Island / Live Updates notifications.
 * On Android 16 (API 36+) uses Notification.ProgressStyle +
 * setRequestPromotedOngoing(true) via reflection so the pill shows in
 * Origin Island / status bar chip. Older versions get a high-priority
 * ongoing progress notification. Whether the island picks it up also
 * depends on the phone's OriginOS version.
 */
public class LiveUpdates {
    static final String CHANNEL = "sora_live";

    static NotificationManager nm(Context ctx) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL,
                "Sora downloads & media", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Live download and media progress");
            nm.createNotificationChannel(ch);
        }
        return nm;
    }

    static PendingIntent openApp(Context ctx) {
        Intent open = new Intent(ctx, MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(ctx, 900, open,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    public static void progress(Context ctx, int id, String title, int percent,
                                long speedBps, long done, long total) {
        try {
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CHANNEL)
                : new Notification.Builder(ctx);
            String text = percent + "%";
            if (speedBps > 0) text += " · " + human(speedBps) + "/s";
            if (total > 0 && total > 1000)
                text += " · " + human(done) + " / " + human(total);
            b.setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentIntent(openApp(ctx))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setProgress(100, Math.max(0, Math.min(100, percent)), percent <= 0);
            applyPromoted(b, percent);
            nm(ctx).notify(id, b.build());
        } catch (Exception ignored) {}
    }

    public static void complete(Context ctx, int id, String title, String text) {
        try {
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CHANNEL)
                : new Notification.Builder(ctx);
            b.setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentIntent(openApp(ctx))
                .setOngoing(false)
                .setAutoCancel(true);
            nm(ctx).notify(id, b.build());
        } catch (Exception ignored) {}
    }

    public static void cancel(Context ctx, int id) {
        try { nm(ctx).cancel(id); } catch (Exception ignored) {}
    }

    /** Android 16 Live Updates: ProgressStyle + promoted ongoing. */
    static void applyPromoted(Notification.Builder b, int percent) {
        if (Build.VERSION.SDK_INT < 36) return;
        try {
            Method setPromoted = Notification.Builder.class
                .getMethod("setRequestPromotedOngoing", boolean.class);
            setPromoted.invoke(b, true);
            Class<?> progressStyle = Class.forName("android.app.Notification$ProgressStyle");
            Constructor<?> ctor = progressStyle.getDeclaredConstructor();
            Object style = ctor.newInstance();
            try {
                Method setProgress = progressStyle.getMethod("setProgress", int.class);
                setProgress.invoke(style, Math.max(0, Math.min(100, percent)));
            } catch (Exception ignored) {}
            Method setStyle = Notification.Builder.class
                .getMethod("setStyle", Notification.Style.class);
            setStyle.invoke(b, style);
            // Short critical text shown inside the island pill.
            try {
                Method setShort = Notification.Builder.class
                    .getMethod("setShortCriticalText", String.class);
                setShort.invoke(b, percent + "%");
            } catch (Exception ignored) {}
        } catch (Exception ignored) {}
    }

    static String human(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024)
            return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024)
            return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
        return String.format(Locale.US, "%.2f GB", bytes / 1073741824.0);
    }
}
