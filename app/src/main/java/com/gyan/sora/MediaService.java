package com.gyan.sora;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/**
 * Foreground service keeping web media playing with screen locked.
 * Publishes a MediaSession + MediaStyle notification so Origin Island
 * shows Sora's live media capsule with Play/Pause/Close.
 */
public class MediaService extends Service {
    PowerManager.WakeLock lock;
    MediaSession session;
    boolean playing = true;
    String mediaTitle = "Sora background audio";
    String mode = "media";

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (intent != null && intent.hasExtra("title"))
            mediaTitle = intent.getStringExtra("title");
        if (intent != null && intent.hasExtra("mode"))
            mode = intent.getStringExtra("mode");
        if (intent != null && intent.hasExtra("playing"))
            playing = intent.getBooleanExtra("playing", playing);
        if ("pause".equals(action) || "play".equals(action)
                || "next".equals(action) || "prev".equals(action)) {
            if ("pause".equals(action)) playing = false;
            if ("play".equals(action)) playing = true;
            if (MainActivity.instance != null) {
                if ("readaloud".equals(mode))
                    MainActivity.instance.readAloudControl(action);
                else if ("play".equals(action) || "pause".equals(action))
                    MainActivity.instance.mediaControl(action);
            }
        }
        if ("stop".equals(action)) {
            if ("readaloud".equals(mode) && MainActivity.instance != null)
                MainActivity.instance.readAloudControl("stop");
            stopSelf(); return START_NOT_STICKY;
        }

        ensureSession();
        updateSessionState();

        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel("sora_media",
                "Sora background audio", NotificationManager.IMPORTANCE_LOW));
        Intent open = new Intent(this, MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPi = PendingIntent.getActivity(this, 0, open,
            PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, "sora_media") : new Notification.Builder(this);
        b.setContentTitle(mediaTitle)
            .setContentText(playing ? "Playing — screen can lock" : "Paused")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(openPi).setOngoing(true)
            .addAction(actionBtn("▶ Play", "play", 1))
            .addAction(actionBtn("⏸ Pause", "pause", 2));
        if ("readaloud".equals(mode))
            b.addAction(actionBtn("⏭ Next", "next", 4));
        b.addAction(actionBtn("⏹ Stop", "stop", 3));
        try {
            Notification.MediaStyle style = new Notification.MediaStyle()
                .setShowActionsInCompactView(0, 1, 2);
            if (session != null) style.setMediaSession(session.getSessionToken());
            b.setStyle(style);
        } catch (Exception ignored) {}
        LiveUpdates.applyPromoted(b, playing ? 100 : 0);
        startForeground(77, b.build());

        if (lock == null) {
            PowerManager pm = getSystemService(PowerManager.class);
            lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sora:audio");
            lock.setReferenceCounted(false);
        }
        if (!lock.isHeld()) lock.acquire(4 * 60 * 60 * 1000L);
        return START_STICKY;
    }

    void ensureSession() {
        if (session != null) return;
        try {
            session = new MediaSession(this, "SoraMedia");
            session.setCallback(new MediaSession.Callback() {
                @Override public void onPlay() { control("play"); }
                @Override public void onPause() { control("pause"); }
                @Override public void onStop() { control("stop"); }
                @Override public void onSkipToNext() { control("next"); }
                @Override public void onSkipToPrevious() { control("prev"); }
            });
            session.setActive(true);
        } catch (Exception ignored) {}
    }

    void control(String action) {
        Intent i = new Intent(this, MediaService.class).setAction(action);
        i.putExtra("mode", mode);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
    }

    void updateSessionState() {
        if (session == null) return;
        try {
            session.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, mediaTitle)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "Sora Browser")
                .build());
            session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                    | PlaybackState.ACTION_STOP
                    | PlaybackState.ACTION_PLAY_PAUSE
                    | PlaybackState.ACTION_SKIP_TO_NEXT
                    | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .setState(playing ? PlaybackState.STATE_PLAYING
                        : PlaybackState.STATE_PAUSED,
                    PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
                .build());
        } catch (Exception ignored) {}
    }

    Notification.Action actionBtn(String label, String action, int code) {
        Intent i = new Intent(this, MediaService.class).setAction(action);
        PendingIntent pi = PendingIntent.getService(this, code, i,
            PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(null, label, pi).build();
    }

    @Override public void onDestroy() {
        if (session != null) {
            try { session.setActive(false); session.release(); } catch (Exception ignored) {}
            session = null;
        }
        if (lock != null && lock.isHeld()) lock.release();
        super.onDestroy();
    }
}
