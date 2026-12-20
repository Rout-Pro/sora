package com.gyan.sora;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** 4×1 home-screen widget: search, voice, QR and incognito shortcuts. */
public class SoraWidgetProvider extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager,
            int[] appWidgetIds) {
        for (int id : appWidgetIds) { try {
            RemoteViews views = new RemoteViews(context.getPackageName(),
                R.layout.widget_sora);
            views.setOnClickPendingIntent(R.id.widget_search,
                actionIntent(context, "search", 1));
            views.setOnClickPendingIntent(R.id.widget_voice,
                actionIntent(context, "voice", 2));
            views.setOnClickPendingIntent(R.id.widget_qr,
                actionIntent(context, "qr", 3));
            views.setOnClickPendingIntent(R.id.widget_incognito,
                actionIntent(context, "incognito", 4));
            manager.updateAppWidget(id, views);
            } catch (Throwable ignored) {}
        }
    }

    static PendingIntent actionIntent(Context context, String action, int code) {
        Intent in = new Intent(context, MainActivity.class)
            .setAction(Intent.ACTION_MAIN)
            .putExtra("soraAction", action)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(context, code, in,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
