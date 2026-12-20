package com.gyan.sora;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.util.Locale;

/**
 * Floating link bubble: external links open in an 82%-height Liquid Glass
 * bottom sheet over the previous app. Drag the handle down to dismiss,
 * or Expand to move the live URL into a full Sora tab.
 */
public class MiniBrowserActivity extends Activity {
    WebView web;
    String currentUrl = "";
    TextView domainLabel;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        String url = getIntent() == null ? null
            : getIntent().getStringExtra("url");
        if (url == null && getIntent() != null && getIntent().getData() != null)
            url = getIntent().getData().toString();
        if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) {
            finish();
            return;
        }
        currentUrl = url;
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.argb(140, 0, 0, 0));
        root.setOnClickListener(v -> finish());

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(18, 18, 20));
        bg.setCornerRadii(new float[]{dp(28), dp(28), dp(28), dp(28), 0, 0, 0, 0});
        bg.setStroke(1, Color.argb(40, 255, 255, 255));
        sheet.setBackground(bg);
        sheet.setOnClickListener(v -> {});

        // Drag handle
        FrameLayout handleBox = new FrameLayout(this);
        View handle = new View(this);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setColor(Color.argb(90, 255, 255, 255));
        handleBg.setCornerRadius(dp(3));
        handle.setBackground(handleBg);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(dp(44), dp(5));
        hlp.gravity = Gravity.CENTER;
        hlp.topMargin = dp(10);
        hlp.bottomMargin = dp(6);
        handleBox.addView(handle, hlp);
        final float[] dragStart = {0f};
        handleBox.setOnTouchListener((v, ev) -> {
            if (ev.getActionMasked() == MotionEvent.ACTION_DOWN)
                dragStart[0] = ev.getRawY();
            else if (ev.getActionMasked() == MotionEvent.ACTION_MOVE) {
                float dy = Math.max(0, ev.getRawY() - dragStart[0]);
                sheet.setTranslationY(dy);
            } else if (ev.getActionMasked() == MotionEvent.ACTION_UP
                    || ev.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                if (sheet.getTranslationY() > dp(110)) finish();
                else sheet.animate().translationY(0).setDuration(220).start();
            }
            return true;
        });
        sheet.addView(handleBox, new LinearLayout.LayoutParams(-1, -2));

        // Top bar: domain + shield, share, expand
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), dp(4), dp(12), dp(10));
        domainLabel = new TextView(this);
        domainLabel.setTextColor(Color.WHITE);
        domainLabel.setTextSize(13.5f);
        domainLabel.setSingleLine(true);
        domainLabel.setText(hostOf(url) + "  ·  🛡 Shield on");
        bar.addView(domainLabel,
            new LinearLayout.LayoutParams(0, -2, 1f));
        bar.addView(pillButton("Share", v -> {
            Intent share = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, currentUrl);
            startActivity(Intent.createChooser(share, "Share link"));
        }));
        TextView expand = pillButton("Expand in Sora ↗", v -> {
            Intent in = new Intent(this, MainActivity.class)
                .setAction(Intent.ACTION_VIEW)
                .setData(Uri.parse(currentUrl))
                .putExtra("forceFull", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(in);
            finish();
        });
        expand.setTextColor(Color.BLACK);
        GradientDrawable white = new GradientDrawable();
        white.setColor(Color.WHITE);
        white.setCornerRadius(dp(99));
        expand.setBackground(white);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-2, -2);
        elp.leftMargin = dp(8);
        bar.addView(expand, elp);
        sheet.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        web = new WebView(this);
        web.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        web.setBackgroundColor(Color.BLACK);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setUserAgentString(MainActivity.cleanMobileUa(s));
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(
                    WebView v, WebResourceRequest req) {
                if (req.isForMainFrame() || req.getUrl() == null) return null;
                String host = req.getUrl().getHost();
                if (host != null && MainActivity.isAdHost(host.toLowerCase(Locale.US)))
                    return new WebResourceResponse("text/plain", "utf-8",
                        new ByteArrayInputStream(new byte[0]));
                return null;
            }
            @Override public void onPageStarted(WebView v, String u,
                    android.graphics.Bitmap fav) {
                currentUrl = u;
                domainLabel.setText(hostOf(u) + "  ·  🛡 Shield on");
            }
            @Override public boolean shouldOverrideUrlLoading(
                    WebView v, WebResourceRequest req) {
                String u = req.getUrl() == null ? "" : req.getUrl().toString();
                if (u.startsWith("http://") || u.startsWith("https://")) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (Exception e) {
                    Toast.makeText(MiniBrowserActivity.this,
                        "No app found to open that link", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
        });
        sheet.addView(web, new LinearLayout.LayoutParams(-1, 0, 1f));

        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, 0);
        slp.gravity = Gravity.BOTTOM;
        root.addView(sheet, slp);
        sheet.post(() -> {
            FrameLayout.LayoutParams lp =
                (FrameLayout.LayoutParams) sheet.getLayoutParams();
            lp.height = (int) (root.getHeight() * 0.82f);
            sheet.setLayoutParams(lp);
            sheet.setTranslationY(lp.height);
            sheet.animate().translationY(0).setDuration(320)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
        });
        setContentView(root);
        web.loadUrl(url);
    }

    TextView pillButton(String text, View.OnClickListener click) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(12.5f);
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(28, 255, 255, 255));
        bg.setCornerRadius(dp(99));
        bg.setStroke(1, Color.argb(36, 255, 255, 255));
        b.setBackground(bg);
        b.setOnClickListener(click);
        return b;
    }

    int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    static String hostOf(String url) {
        try {
            String h = Uri.parse(url == null ? "" : url).getHost();
            return h == null ? "" : h;
        } catch (Exception e) { return ""; }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else finish();
    }

    @Override protected void onDestroy() {
        if (web != null) {
            web.stopLoading();
            web.setWebViewClient(null);
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
