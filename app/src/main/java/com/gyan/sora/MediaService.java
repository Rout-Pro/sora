package com.gyan.sora;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/** Foreground service keeping web media playing with screen locked. */
public class MediaService extends Service {
    PowerManager.WakeLock lock;
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if ("pause".equals(action) || "play".equals(action)) {
            if (MainActivity.instance != null) MainActivity.instance.mediaControl(action);
        }
        if ("stop".equals(action)) { stopSelf(); return START_NOT_STICKY; }
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel("sora_media", "Sora background audio", NotificationManager.IMPORTANCE_LOW));
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, "sora_media") : new Notification.Builder(this);
        Notification n = b.setContentTitle("Sora background audio")
            .setContentText("Media keeps playing with screen locked")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(openPi).setOngoing(true)
            .addAction(actionBtn("▶ Play", "play", 1))
            .addAction(actionBtn("⏸ Pause", "pause", 2))
            .addAction(actionBtn("⏹ Stop", "stop", 3))
            .build();
        startForeground(77, n);
        if (lock == null) {
            PowerManager pm = getSystemService(PowerManager.class);
            lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sora:audio");
            lock.setReferenceCounted(false);
        }
        if (!lock.isHeld()) lock.acquire(4 * 60 * 60 * 1000L);
        return START_STICKY;
    }
    Notification.Action actionBtn(String label, String action, int code) {
        Intent i = new Intent(this, MediaService.class).setAction(action);
        PendingIntent pi = PendingIntent.getService(this, code, i, PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(null, label, pi).build();
    }
    @Override public void onDestroy() {
        if (lock != null && lock.isHeld()) lock.release();
        super.onDestroy();
    }
}
