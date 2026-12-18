package com.gyan.sora;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.database.Cursor;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    static final int GREEN = 0xFF2EE66B, INK = 0xFFF4F7FA, MUTED = 0xFFB8C2CC;
    static final String DESKTOP_UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36";
    static final HashSet<String> AD_HOSTS = new HashSet<>(Arrays.asList(
        "doubleclick.net","googlesyndication.com","googleadservices.com","adservice.google.com","ads.google.com",
        "pagead2.googlesyndication.com","tpc.googlesyndication.com","ad.doubleclick.net","static.doubleclick.net",
        "popads.net","popcash.net","taboola.com","outbrain.com","criteo.com","criteo.net","adnxs.com","adsrvr.org",
        "amazon-adsystem.com","moatads.com","scorecardresearch.com","quantserve.com","zedo.com","exoclick.com",
        "propellerads.com","adsterra.com","hilltopads.net","trafficjunky.net","juicyads.com","ero-advertising.com",
        "mgid.com","revcontent.com","content.ad","adblade.com","bidvertiser.com","clickadu.com","pushwoosh.com",
        "onesignal.com","smartadserver.com","rubiconproject.com","pubmatic.com","openx.net","indexww.com",
        "casalemedia.com","yieldmo.com","sharethrough.com","teads.tv","smaato.net","inmobi.com","applovin.com",
        "unityads.unity3d.com","vungle.com","chartboost.com","adcolony.com","tapjoy.com","ironsrc.com",
        "facebook.com/tr","connect.facebook.net","analytics.twitter.com","ads.twitter.com","ads.linkedin.com",
        "bat.bing.com","ads.yahoo.com","advertising.yahoo.com","gemini.yahoo.com","adroll.com","perfectaudience.com",
        "hotjar.com","fullstory.com","mixpanel.com","segment.io","segment.com","amplitude.com","heap.io",
        "google-analytics.com","googletagmanager.com","googletagservices.com","analytics.google.com",
        "adform.net","adition.com","adtech.de","adtechus.com","advertising.com","aolcloud.net","atdmt.com",
        "bluekai.com","demdex.net","everesttech.net","exelator.com","eyeota.net","krxd.net","lotame.com",
        "mathtag.com","media.net","ml314.com","mookie1.com","netmng.com","nexac.com","omtrdc.net","rlcdn.com",
        "serving-sys.com","simpli.fi","sitescout.com","spotxchange.com","springserve.com","stickyadstv.com",
        "tremorhub.com","tribalfusion.com","turn.com","undertone.com","unrulymedia.com","valueclick.com",
        "visualdna.com","w55c.net","weborama.fr","xaxis.com","yieldlab.net","zemanta.com","zergnet.com",
        "adsco.re","adshost2.com","adtng.com","adversal.com","affiliatly.com","bidswitch.net","bounceexchange.com",
        "brightroll.com","buysellads.com","carbonads.com","conversantmedia.com","districtm.io","emxdgt.com",
        "gumgum.com","improvedigital.com","intentiq.com","lijit.com","liveintent.com","medianet.com","nativo.com",
        "onemobile.yahoo.com","outbrain.org","playwire.com","powerlinks.com","prebid.org","richrelevance.com",
        "rtbhouse.com","seedtag.com","sovrn.com","taboola.org","triplelift.com","vidazoo.com","yandexadexchange.net",
        "adfox.ru","adriver.ru","begun.ru","directadvert.ru","hybrid.ai","kavanga.ru","relap.io","sape.ru",
        "admicro.vn","adn.vn","ambientdigital.com","blogads.com","casale.com","chitika.com","contextweb.com",
        "converget.com","coxmt.com","defymedia.com","digitalthrottle.com","dynamiclogic.com","engagebdr.com",
        "epom.com","fastclick.net","fimserve.com","glam.com","gorillanation.com","imrworldwide.com","interclick.com",
        "jivox.com","kargo.com","komli.com","luminate.com","madisonlogic.com","maxpointinteractive.com","nexage.com",
        "optmd.com","pointroll.com","q1media.com","quantcast.com","reachjunction.com","realmedia.com","ringier.com",
        "rockyou.com","rhythmone.com","sharethis.com","skimresources.com","smaato.com","socialtwist.com","specificmedia.com",
        "spotx.tv","steelhousemedia.com","streamrail.com","tacoda.net","tellapart.com","thebrighttag.com","tidaltv.com",
        "tremorvideo.com","truoptik.com","tubemogul.com","ubm.com","unitedvirtualities.com","vibrantmedia.com",
        "videologygroup.com","visiblemeasures.com","vizury.com","widespace.com","xgraph.net","yumenetworks.com"));

    static class Tab {
        WebView web; String title = "Home", url = null; boolean incognito, home = true;
        long lastActive = System.currentTimeMillis(); boolean hibernated; Bundle state; Bitmap thumb;
        Tab(boolean inc) { incognito = inc; }
    }

    SharedPreferences prefs;
    FrameLayout root, webBox, fullBox;
    ImageView wallpaper;
    View dimView;
    LinearLayout homeLayout, topBar, bottomNav, shortcutsRow;
    EditText homeInput, urlInput;
    TextView shieldHome, shieldTop, statusPill, tabCountBtn, homeModeLabel;
    ProgressBar progress;
    ScrollView tabGridScroll;
    final List<Tab> tabs = new ArrayList<>();
    int active = 0;
    long blockedTotal = 0, savedBytes = 0;
    static MainActivity instance;
    final Handler handler = new Handler(Looper.getMainLooper());
    boolean bgAudio = false;
    PermissionRequest pendingPerm;
    ScrollView readerScroll;
    View customView; WebChromeClient.CustomViewCallback customCb;
    ValueCallback<Uri[]> fileCb;

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    Tab cur() { return tabs.get(active); }
    boolean adblockOn() { return prefs.getBoolean("adblock", true); }
    HashSet<String> whitelist() {
        HashSet<String> s = new HashSet<>();
        for (String x : prefs.getString("whitelist", "").split(",")) if (!x.isEmpty()) s.add(x);
        return s;
    }
    String hostOf(String url) {
        try { String h = Uri.parse(url).getHost(); return h == null ? "" : h.toLowerCase(Locale.US); }
        catch (Exception e) { return ""; }
    }
    static boolean isAdHost(String host) {
        if (host == null || host.isEmpty()) return false;
        String h = host.toLowerCase(Locale.US);
        while (true) {
            if (AD_HOSTS.contains(h)) return true;
            int i = h.indexOf('.'); if (i < 0) return false; h = h.substring(i + 1);
        }
    }
    GradientDrawable glass(int radius, int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(radius)); g.setColor(fill);
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }
    TextView tv(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    TextView pillBtn(String s, int fill, int color) {
        TextView t = tv(s, 15, color, true); t.setGravity(Gravity.CENTER);
        t.setBackground(glass(28, fill, 0x33FFFFFF));
        t.setPadding(dp(18), dp(12), dp(18), dp(12));
        return t;
    }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    void hideKb() {
        InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (getCurrentFocus() != null) im.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("sora", MODE_PRIVATE);
        blockedTotal = prefs.getLong("blocked", 0); savedBytes = prefs.getLong("savedBytes", 0); instance = this; scheduleHibernation();
        buildUi();
        Tab t = new Tab(false); tabs.add(t); attachTab(t);
        Intent in = getIntent();
        if (in != null && Intent.ACTION_VIEW.equals(in.getAction()) && in.getData() != null)
            loadIn(cur(), in.getData().toString());
        refresh();
    }
    @Override protected void onNewIntent(Intent in) {
        super.onNewIntent(in);
        if (in != null && Intent.ACTION_VIEW.equals(in.getAction()) && in.getData() != null) {
            Tab t = newTab(false); loadIn(t, in.getData().toString());
        }
    }

    EditText searchField(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setHintTextColor(0xFF9AA7B2); e.setTextColor(INK); e.setTextSize(16);
        e.setSingleLine(true); e.setBackground(null); e.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        e.setImeOptions(EditorInfo.IME_ACTION_GO);
        e.setPadding(dp(6), dp(10), dp(6), dp(10));
        return e;
    }
    LinearLayout searchPill(EditText input, TextView shield) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(glass(32, 0xB31A222C, 0x40FFFFFF));
        row.setPadding(dp(14), dp(4), dp(10), dp(4));
        shield.setTextColor(GREEN); shield.setTextSize(15); shield.setTypeface(Typeface.DEFAULT_BOLD);
        shield.setPadding(dp(4), dp(8), dp(8), dp(8));
        shield.setOnClickListener(v -> shieldDialog());
        row.addView(shield);
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView mic = tv("🎤", 18, INK, false); mic.setPadding(dp(8), dp(8), dp(4), dp(8));
        mic.setOnClickListener(v -> voiceSearch());
        row.addView(mic);
        TextView go = tv("➜", 20, GREEN, true); go.setPadding(dp(8), dp(8), dp(8), dp(8));
        go.setOnClickListener(v -> { String q = input.getText().toString().trim(); if (!q.isEmpty()) loadIn(cur(), smartUrl(q)); });
        go.setOnLongClickListener(v -> { input.setText(""); return true; });
        row.addView(go);
        attachSwipe(row);
        input.setOnEditorActionListener((v, id, ev) -> {
            String q = input.getText().toString().trim();
            if (!q.isEmpty()) loadIn(cur(), smartUrl(q));
            return true;
        });
        return row;
    }

    void buildUi() {
        root = new FrameLayout(this); root.setBackgroundColor(0xFF0A0A0F);
        wallpaper = new ImageView(this); wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(wallpaper, new FrameLayout.LayoutParams(-1, -1));
        dimView = new View(this); dimView.setBackgroundColor(Color.BLACK);
        root.addView(dimView, new FrameLayout.LayoutParams(-1, -1));
        webBox = new FrameLayout(this); webBox.setBackgroundColor(0xFF0A0A0F);
        root.addView(webBox, new FrameLayout.LayoutParams(-1, -1));

        // Home
        homeLayout = new LinearLayout(this);
        homeLayout.setOrientation(LinearLayout.VERTICAL);
        homeLayout.setGravity(Gravity.CENTER_HORIZONTAL);
        homeLayout.setPadding(dp(22), dp(64), dp(22), dp(110));
        TextView logo = tv("Sora", 52, INK, true); logo.setGravity(Gravity.CENTER);
        logo.setLetterSpacing(0.04f);
        homeLayout.addView(logo);
        TextView sub = tv("Fast • Private • Ad-free", 14, MUTED, false); sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(2), 0, dp(26));
        homeLayout.addView(sub);
        homeModeLabel = tv("", 14, GREEN, true); homeModeLabel.setGravity(Gravity.CENTER);
        homeLayout.addView(homeModeLabel);
        homeInput = searchField("Search or type URL");
        shieldHome = new TextView(this);
        LinearLayout hp = searchPill(homeInput, shieldHome);
// search pill added lower (one-handed lower third)
        LinearLayout modes = new LinearLayout(this);
        modes.setOrientation(LinearLayout.HORIZONTAL); modes.setGravity(Gravity.CENTER);
        modes.setPadding(0, dp(18), 0, dp(22));
        TextView ai = pillBtn("✦  AI Mode", 0xCC12351F, GREEN);
        ai.setOnClickListener(v -> aiMode());
        TextView inc = pillBtn("◐  Incognito", 0xB31A222C, INK);
        inc.setOnClickListener(v -> gate(() -> { newTab(true); toast("Incognito tab — no history saved"); }));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mp.setMargins(dp(6), 0, dp(6), 0);
        modes.addView(ai, mp); modes.addView(inc, mp);
// modes added lower
        HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false);
        shortcutsRow = new LinearLayout(this); shortcutsRow.setOrientation(LinearLayout.HORIZONTAL);
        shortcutsRow.setBackground(glass(28, 0x99141B24, 0x33FFFFFF));
        shortcutsRow.setPadding(dp(10), dp(10), dp(10), dp(10));
        hs.addView(shortcutsRow);
homeLayout.addView(hs, new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
        View spacer = new View(this);
        homeLayout.addView(spacer, new LinearLayout.LayoutParams(-1, 0, 1f));
        // One-handed lower third: AI/Incognito then search pill near thumb
        homeLayout.addView(modes, new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
        homeLayout.addView(hp, new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
        statusPill = tv("", 13, GREEN, true); statusPill.setGravity(Gravity.CENTER);
        statusPill.setBackground(glass(24, 0xCC0E2417, 0x552EE66B));
        statusPill.setPadding(dp(16), dp(9), dp(16), dp(9));
        statusPill.setOnClickListener(v -> shieldDialog());
        homeLayout.addView(statusPill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(homeLayout, new FrameLayout.LayoutParams(-1, -1));

        // Top address bar (browsing)
        topBar = new LinearLayout(this); topBar.setOrientation(LinearLayout.VERTICAL);
        topBar.setPadding(dp(12), dp(36), dp(12), dp(6));
        topBar.setBackgroundColor(0xF20A0A0F);
        urlInput = searchField("Search or type URL");
        shieldTop = new TextView(this);
        topBar.addView(searchPill(urlInput, shieldTop),
            new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.gravity = Gravity.TOP;
        root.addView(topBar, tp);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100); progress.setVisibility(View.GONE);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1, dp(3)); pp.gravity = Gravity.TOP;
        root.addView(progress, pp);

        // Floating bottom nav
        bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL); bottomNav.setGravity(Gravity.CENTER_VERTICAL);
        bottomNav.setBackground(glass(34, 0xE6121822, 0x40FFFFFF));
        bottomNav.setPadding(dp(10), dp(8), dp(10), dp(8));
        bottomNav.setElevation(dp(12));
        String[] icons = {"‹", "›", "⌂", "", "⋮"};
        for (int i = 0; i < icons.length; i++) {
            TextView btn = tv(icons[i], 24, INK, true); btn.setGravity(Gravity.CENTER);
            btn.setPadding(dp(6), dp(6), dp(6), dp(6));
            final int idx = i;
            if (i == 3) {
                tabCountBtn = btn; btn.setTextSize(16);
                btn.setBackground(glass(10, 0x00000000, 0x88FFFFFF));
            }
            btn.setOnClickListener(v -> navAction(idx));
            bottomNav.addView(btn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.gravity = Gravity.BOTTOM; bp.setMargins(dp(18), 0, dp(18), dp(18));
        root.addView(bottomNav, bp);

        tabGridScroll = new ScrollView(this);
        tabGridScroll.setBackgroundColor(0xFA0A0A0F); tabGridScroll.setVisibility(View.GONE);
        root.addView(tabGridScroll, new FrameLayout.LayoutParams(-1, -1));

        fullBox = new FrameLayout(this); fullBox.setBackgroundColor(Color.BLACK);
        fullBox.setVisibility(View.GONE);
        root.addView(fullBox, new FrameLayout.LayoutParams(-1, -1));

        setContentView(root);
        applyWallpaper(); buildShortcuts(); updateShield();
    }

    void navAction(int i) {
        Tab t = cur();
        if (i == 0) { if (!t.home && t.web.canGoBack()) t.web.goBack(); else goHome(); }
        else if (i == 1) { if (!t.home && t.web.canGoForward()) { t.home = false; t.web.goForward(); refresh(); } }
        else if (i == 2) goHome();
        else if (i == 3) showTabs();
        else menuDialog();
    }
    void goHome() { cur().home = true; refresh(); }

    void refresh() {
        Tab t = cur();
        t.lastActive = System.currentTimeMillis();
        if (t.hibernated) wakeTab(t);
        for (Tab x : tabs) if (x.web != null) x.web.setVisibility(x == t && !t.home ? View.VISIBLE : View.GONE);
        homeLayout.setVisibility(t.home ? View.VISIBLE : View.GONE);
        topBar.setVisibility(t.home ? View.GONE : View.VISIBLE);
        wallpaper.setVisibility(t.home ? View.VISIBLE : View.GONE);
        dimView.setVisibility(t.home ? View.VISIBLE : View.GONE);
        homeModeLabel.setText(t.incognito ? "◐ Incognito — history, cookies and cache are not saved" : "");
        homeModeLabel.setVisibility(t.incognito ? View.VISIBLE : View.GONE);
        if (!t.home && t.url != null && !urlInput.hasFocus()) urlInput.setText(t.url);
        tabCountBtn.setText(String.valueOf(tabs.size()));
        updateShield();
    }
    void updateShield() {
        String s = "🛡 " + blockedTotal;
        if (shieldHome != null) shieldHome.setText(s);
        if (shieldTop != null) shieldTop.setText(s);
        if (statusPill != null) statusPill.setText((adblockOn() ? "Ad Blocker Active" : "Ad Blocker Off")
            + " • " + blockedTotal + " blocked • ~" + String.format(Locale.US, "%.1f", savedBytes / 1048576.0) + " MB saved");
    }

    Tab newTab(boolean incognito) {
        Tab t = new Tab(incognito); tabs.add(t); attachTab(t);
        active = tabs.size() - 1; refresh();
        return t;
    }
    void closeTab(int i) {
        Tab t = tabs.get(i);
        if (t.web != null) {
            webBox.removeView(t.web);
            if (t.incognito) { t.web.clearCache(true); t.web.clearHistory(); t.web.clearFormData(); }
            t.web.stopLoading(); t.web.setWebViewClient(null); t.web.setWebChromeClient(null);
            t.web.removeAllViews(); t.web.destroy(); t.web = null;
        }
        tabs.remove(i);
        if (tabs.isEmpty()) { Tab n = new Tab(false); tabs.add(n); attachTab(n); active = 0; }
        else active = Math.min(active, tabs.size() - 1);
        refresh();
    }
    void attachTab(Tab t) {
        WebView w = new WebView(this);
        t.web = w;
        w.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(!t.incognito);
        s.setCacheMode(t.incognito ? WebSettings.LOAD_NO_CACHE : WebSettings.LOAD_DEFAULT);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setSaveFormData(!t.incognito);
        s.setGeolocationEnabled(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        if (prefs.getBoolean("desktop", false)) s.setUserAgentString(DESKTOP_UA);
        applyForceDark(w);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(w, !t.incognito);
        w.setWebViewClient(new SoraClient(t));
        w.setWebChromeClient(new SoraChrome(t));
        w.setDownloadListener((url, ua, cd, mime, len) -> download(url, ua, cd, mime, t));
        final float[] pullY = {0};
        w.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) pullY[0] = ev.getY();
            else if (ev.getAction() == MotionEvent.ACTION_UP && w.getScrollY() == 0
                    && ev.getY() - pullY[0] > dp(110) && !t.home) {
                toast("Refreshing"); w.reload();
            }
            return false;
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -1);
        lp.setMargins(0, dp(96), 0, dp(86));
        webBox.addView(w, lp);
        w.setVisibility(View.GONE);
    }
    void applyForceDark(WebView w) {
        boolean on = prefs.getBoolean("forcedark", false);
        try {
            Method m = WebSettings.class.getMethod("setForceDark", int.class);
            m.invoke(w.getSettings(), on ? 2 : 0); // FORCE_DARK_ON / OFF
        } catch (Exception ignored) {}
        if (on) w.evaluateJavascript(
            "(function(){var bg=getComputedStyle(document.body||document.documentElement).backgroundColor;"
            + "var m=bg.match(/\\d+/g);var lum=m?(0.2126*m[0]+0.7152*m[1]+0.0722*m[2]):255;"
            + "if(lum<70)return;var s=document.getElementById('sora-dark');if(!s){s=document.createElement('style');s.id='sora-dark';"
            + "s.textContent='html{filter:invert(0.92) hue-rotate(180deg);background:#0A0A0F}img,video,canvas{filter:invert(1) hue-rotate(180deg)}';"
            + "document.documentElement.appendChild(s)}})()", null);
    }
    String smartUrl(String q) {
        q = q.trim();
        if (q.startsWith("http://") || q.startsWith("https://")) return q;
        boolean looksUrl = !q.contains(" ") && q.contains(".") && !q.endsWith(".")
            && q.matches("[A-Za-z0-9\\-._~:/?#\\[\\]@!$&'()*+,;=%]+");
        if (looksUrl) return "https://" + q;
        String eng = prefs.getString("engine", "google");
        try {
            String e = URLEncoder.encode(q, "UTF-8");
            if ("ddg".equals(eng)) return "https://duckduckgo.com/?q=" + e;
            if ("brave".equals(eng)) return "https://search.brave.com/search?q=" + e;
            return "https://www.google.com/search?q=" + e;
        } catch (Exception ex) { return "https://www.google.com/search?q=" + q; }
    }
    void loadIn(Tab t, String url) {
        hideKb();
        if (t.hibernated || t.web == null) wakeTab(t);
        t.home = false; t.url = url; t.title = hostOf(url);
        active = tabs.indexOf(t);
        t.web.loadUrl(url);
        refresh();
    }

    class SoraClient extends WebViewClient {
        final Tab tab; SoraClient(Tab t) { tab = t; }
        @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
            if (req.isForMainFrame() || !adblockOn()) return null;
            String host = req.getUrl() == null ? "" : req.getUrl().getHost();
            String pageHost = hostOf(tab.url == null ? "" : tab.url);
            if (whitelist().contains(pageHost)) return null;
            if (isAdHost(host)) {
                blockedTotal++; savedBytes += 45000;
                prefs.edit().putLong("blocked", blockedTotal).putLong("savedBytes", savedBytes).apply();
                runOnUiThread(() -> updateShield());
                return new WebResourceResponse("text/plain", "utf-8",
                    new ByteArrayInputStream(new byte[0]));
            }
            return null;
        }
        @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
            String url = req.getUrl() == null ? "" : req.getUrl().toString();
            String host = req.getUrl() == null ? "" : req.getUrl().getHost();
            if (adblockOn() && isAdHost(host) && !whitelist().contains(hostOf(tab.url == null ? "" : tab.url))) {
                blockedTotal++; savedBytes += 45000; prefs.edit().putLong("blocked", blockedTotal).putLong("savedBytes", savedBytes).apply(); updateShield();
                return true; // popup / redirect ad blocked
            }
            if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("about:")) return false;
            try {
                Intent in;
                if (url.startsWith("intent://")) in = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                else in = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                startActivity(in);
            } catch (Exception ignored) {}
            return true;
        }
        @Override public void onPageStarted(WebView v, String url, Bitmap fav) {
            tab.url = url; tab.home = false;
            if (tab == cur()) refresh();
        }
        @Override public void onPageFinished(WebView v, String url) {
            tab.url = url;
            String title = v.getTitle();
            if (title != null && !title.isEmpty()) tab.title = title;
            // Cosmetic filtering: hide leftover empty ad containers
            v.evaluateJavascript(
                "var s=document.getElementById('sora-css');if(!s){s=document.createElement('style');s.id='sora-css';"
                + "s.textContent='ins.adsbygoogle,[id^=\"google_ads\"],[class*=\"ad-banner\"],[class*=\"advert\"],"
                + ".taboola,.outbrain,[data-ad],[data-ad-slot],iframe[src*=\"doubleclick\"],iframe[src*=\"googlesyndication\"]"
                + "{display:none!important;height:0!important;min-height:0!important}';"
                + "document.documentElement.appendChild(s)}", null);
            if (prefs.getBoolean("forcedark", false)) applyForceDark(v);
            if (!tab.incognito && url.startsWith("http")) addHistory(tab.title, url);
            if (tab == cur()) refresh();
        }
    }
    class SoraChrome extends WebChromeClient {
        final Tab tab; SoraChrome(Tab t) { tab = t; }
        @Override public void onProgressChanged(WebView v, int p) {
            if (tab != cur()) return;
            progress.setVisibility(p >= 100 ? View.GONE : View.VISIBLE);
            progress.setProgress(p);
        }
        @Override public void onReceivedTitle(WebView v, String title) {
            if (title != null && !title.isEmpty()) tab.title = title;
        }
        @Override public boolean onCreateWindow(WebView v, boolean dialog, boolean userGesture, android.os.Message msg) {
            return false; // popups blocked
        }
        @Override public void onShowCustomView(View view, CustomViewCallback cb) {
            customView = view; customCb = cb;
            fullBox.removeAllViews(); fullBox.addView(view, new FrameLayout.LayoutParams(-1, -1));
            fullBox.setVisibility(View.VISIBLE);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
        @Override public void onHideCustomView() {
            fullBox.removeAllViews(); fullBox.setVisibility(View.GONE);
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            if (customCb != null) customCb.onCustomViewHidden();
            customView = null; customCb = null;
        }
        @Override public void onPermissionRequest(PermissionRequest req) {
            // WebRTC: grant mic/camera only with Android runtime permission
            java.util.List<String> need = new java.util.ArrayList<>();
            for (String r : req.getResources()) {
                if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)
                    && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    need.add(android.Manifest.permission.RECORD_AUDIO);
                if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)
                    && checkSelfPermission(android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    need.add(android.Manifest.permission.CAMERA);
            }
            if (need.isEmpty()) req.grant(req.getResources());
            else { pendingPerm = req; requestPermissions(need.toArray(new String[0]), 45); }
        }
        @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback cb) {
            cb.invoke(origin, false, false);
        }
        @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
            fileCb = cb;
            try { startActivityForResult(params.createIntent(), 44); return true; }
            catch (Exception e) { fileCb = null; return false; }
        }
    }

    void download(String url, String ua, String cd, String mime, Tab tab) {
        try {
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            String name = URLUtil.guessFileName(url, cd, mime);
            r.setTitle(name); r.setDescription("Downloading with Sora");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
            if (ua != null) r.addRequestHeader("User-Agent", ua);
            String cookie = CookieManager.getInstance().getCookie(url);
            if (cookie != null && !tab.incognito) r.addRequestHeader("Cookie", cookie);
            if (mime != null) r.setMimeType(mime);
            r.allowScanningByMediaScanner();
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            long id = dm.enqueue(r);
            String ids = prefs.getString("dlIds", "");
            prefs.edit().putString("dlIds", id + "," + ids).apply();
            toast("Downloading " + name);
        } catch (Exception e) { toast("Download failed: " + e.getMessage()); }
    }

    void shieldDialog() {
        String host = hostOf(cur().url == null ? "" : cur().url);
        boolean white = whitelist().contains(host);
        String[] items = {
            (adblockOn() ? "✓ " : "") + "Ad blocker " + (adblockOn() ? "ON" : "OFF") + " — tap to toggle",
            host.isEmpty() ? "Per-site toggle (open a site first)"
                : (white ? "✓ Ads allowed on " + host + " — tap to block" : "Block ads on " + host + " — tap to allow"),
            "Total blocked: " + blockedTotal + " • ~" + String.format(Locale.US, "%.1f", savedBytes / 1048576.0) + " MB saved (est.)",
            "Reset counter"};
        new AlertDialog.Builder(this).setTitle("🛡 Ad-Block Shield")
            .setItems(items, (d, w) -> {
                if (w == 0) { prefs.edit().putBoolean("adblock", !adblockOn()).apply(); updateShield(); toast("Ad blocker " + (adblockOn() ? "on" : "off")); cur().web.reload(); }
                else if (w == 1 && !host.isEmpty()) {
                    HashSet<String> s = whitelist();
                    if (white) s.remove(host); else s.add(host);
                    StringBuilder sb = new StringBuilder();
                    for (String x : s) sb.append(x).append(",");
                    prefs.edit().putString("whitelist", sb.toString()).apply();
                    toast(white ? "Blocking ads on " + host : "Ads allowed on " + host);
                    cur().web.reload();
                } else if (w == 3) { blockedTotal = 0; savedBytes = 0; prefs.edit().putLong("blocked", 0).putLong("savedBytes", 0).apply(); updateShield(); }
            }).show();
    }

    void aiMode() {
        EditText input = new EditText(this);
        input.setHint("Ask AI anything…"); input.setTextColor(INK); input.setHintTextColor(MUTED);
        new AlertDialog.Builder(this).setTitle("✦ AI Mode")
            .setMessage("Opens DuckDuckGo AI Chat on the web — fast AI answers, no account needed.")
            .setView(input)
            .setPositiveButton("Ask", (d, w) -> {
                String q = input.getText().toString().trim();
                Tab t = newTab(false);
                try {
                    loadIn(t, q.isEmpty() ? "https://duck.ai/"
                        : "https://duck.ai/?q=" + URLEncoder.encode(q, "UTF-8"));
                } catch (Exception e) { loadIn(t, "https://duck.ai/"); }
            })
            .setNegativeButton("Cancel", null).show();
    }

    void voiceSearch() {
        try {
            Intent in = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            in.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH);
            in.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search");
            startActivityForResult(in, 42);
        } catch (Exception e) { toast("Voice search not available on this phone"); }
    }

    void buildShortcuts() {
        shortcutsRow.removeAllViews();
        String[][] defs = {{"YouTube", "https://m.youtube.com"}, {"Facebook", "https://m.facebook.com"},
            {"Cricbuzz", "https://www.cricbuzz.com"}, {"Wikipedia", "https://en.m.wikipedia.org"}};
        for (String[] d : defs) shortcutsRow.addView(shortcutTile(d[0], d[1], false));
        try {
            JSONArray arr = new JSONArray(prefs.getString("shortcuts", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                shortcutsRow.addView(shortcutTile(o.optString("name"), o.optString("url"), true));
            }
        } catch (Exception ignored) {}
        LinearLayout add = tileBase("+", "Add");
        add.setOnClickListener(v -> addShortcut());
        shortcutsRow.addView(add);
    }
    LinearLayout tileBase(String letter, String name) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL); col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(10), dp(4), dp(10), dp(4));
        TextView c = tv(letter, 20, INK, true); c.setGravity(Gravity.CENTER);
        c.setBackground(glass(26, 0xFF1D2836, 0x33FFFFFF));
        col.addView(c, new LinearLayout.LayoutParams(dp(52), dp(52)));
        TextView n = tv(name, 12, INK, false); n.setGravity(Gravity.CENTER); n.setMaxLines(1);
        n.setPadding(0, dp(6), 0, 0);
        col.addView(n, new LinearLayout.LayoutParams(dp(68), ViewGroup.LayoutParams.WRAP_CONTENT));
        return col;
    }
    LinearLayout shortcutTile(String name, String url, boolean custom) {
        String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.US);
        LinearLayout col = tileBase(letter, name);
        col.setOnClickListener(v -> loadIn(cur(), url));
        if (custom) col.setOnLongClickListener(v -> {
            new AlertDialog.Builder(this).setTitle(name)
                .setMessage("Remove this shortcut?")
                .setPositiveButton("Remove", (d, w) -> {
                    try {
                        JSONArray arr = new JSONArray(prefs.getString("shortcuts", "[]"));
                        JSONArray out = new JSONArray();
                        for (int i = 0; i < arr.length(); i++)
                            if (!arr.getJSONObject(i).optString("url").equals(url)) out.put(arr.get(i));
                        prefs.edit().putString("shortcuts", out.toString()).apply();
                    } catch (Exception ignored) {}
                    buildShortcuts();
                }).setNegativeButton("Cancel", null).show();
            return true;
        });
        return col;
    }
    void addShortcut() {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        EditText name = new EditText(this); name.setHint("Name"); name.setTextColor(INK);
        EditText url = new EditText(this); url.setHint("Website (example.com)"); url.setTextColor(INK);
        box.addView(name); box.addView(url);
        new AlertDialog.Builder(this).setTitle("Add shortcut").setView(box)
            .setPositiveButton("Add", (d, w) -> {
                String n = name.getText().toString().trim(), u = url.getText().toString().trim();
                if (n.isEmpty() || u.isEmpty()) { toast("Name and website needed"); return; }
                try {
                    JSONArray arr = new JSONArray(prefs.getString("shortcuts", "[]"));
                    JSONObject o = new JSONObject(); o.put("name", n); o.put("url", smartUrl(u));
                    arr.put(o);
                    prefs.edit().putString("shortcuts", arr.toString()).apply();
                } catch (Exception ignored) {}
                buildShortcuts();
            }).setNegativeButton("Cancel", null).show();
    }

    void showTabs() {
        tabGridScroll.removeAllViews();
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(48), dp(18), dp(24));
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(tv("Tabs (" + tabs.size() + ")", 22, INK, true),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView closeAll = pillBtn("Close all", 0xFF2A1418, 0xFFFF6B6B);
        closeAll.setOnClickListener(v -> {
            while (tabs.size() > 1) closeTab(tabs.size() - 1);
            closeTab(0); tabGridScroll.setVisibility(View.GONE); refresh();
        });
        head.addView(closeAll);
        col.addView(head);
        LinearLayout actions = new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(14), 0, dp(8));
        TextView nt = pillBtn("+ New tab", 0xCC12351F, GREEN);
        nt.setOnClickListener(v -> { tabGridScroll.setVisibility(View.GONE); newTab(false); });
        TextView ni = pillBtn("◐ Incognito", 0xB31A222C, INK);
        ni.setOnClickListener(v -> gate(() -> { tabGridScroll.setVisibility(View.GONE); newTab(true); }));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ap.setMargins(dp(5), 0, dp(5), 0);
        actions.addView(nt, ap); actions.addView(ni, ap);
        col.addView(actions);
        addTabSection(col, "Normal tabs", false);
        addTabSection(col, "Incognito tabs", true);
        TextView back = pillBtn("Back", 0xB31A222C, INK);
        back.setOnClickListener(v -> tabGridScroll.setVisibility(View.GONE));
        col.addView(back);
        tabGridScroll.addView(col);
        tabGridScroll.setVisibility(View.VISIBLE);
    }
    void addTabSection(LinearLayout col, String label, boolean incognito) {
        boolean any = false;
        for (Tab t : tabs) if (t.incognito == incognito) any = true;
        if (!any) return;
        TextView h = tv(label, 15, MUTED, true); h.setPadding(0, dp(16), 0, dp(8));
        col.addView(h);
        GridLayout grid = new GridLayout(this); grid.setColumnCount(2);
        for (int i = 0; i < tabs.size(); i++) {
            Tab t = tabs.get(i);
            if (t.incognito != incognito) continue;
            final int idx = i;
            LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(glass(20, i == active ? 0xFF17301F : 0xFF141B24,
                i == active ? GREEN : 0x33FFFFFF));
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout top = new LinearLayout(this); top.setOrientation(LinearLayout.HORIZONTAL);
            top.addView(tv(t.incognito ? "◐" : "◍", 16, GREEN, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView x = tv("✕", 16, MUTED, true); x.setPadding(dp(10), 0, dp(2), 0);
            x.setOnClickListener(v -> { closeTab(idx); showTabs(); });
            top.addView(x);
            card.addView(top);
            if (t.thumb != null) {
                ImageView iv = new ImageView(this); iv.setImageBitmap(t.thumb);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                card.addView(iv, new LinearLayout.LayoutParams(-1, dp(90)));
            }
            if (t.hibernated) card.addView(tv("💤 Hibernated — tap to wake", 12, MUTED, false));
            TextView title = tv(t.home ? "Home" : t.title, 16, INK, true);
            title.setMaxLines(2); title.setPadding(0, dp(8), 0, dp(4));
            card.addView(title);
            TextView u = tv(t.home ? (t.incognito ? "Incognito home" : "Sora home") : hostOf(t.url == null ? "" : t.url), 13, MUTED, false);
            u.setMaxLines(1);
            card.addView(u);
            card.setOnClickListener(v -> {
                active = idx; tabGridScroll.setVisibility(View.GONE); refresh();
            });
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0; gp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            gp.setMargins(dp(5), dp(5), dp(5), dp(5));
            grid.addView(card, gp);
        }
        col.addView(grid);
    }

    JSONArray jsonArr(String key) {
        try { return new JSONArray(prefs.getString(key, "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    void addHistory(String title, String url) {
        try {
            JSONArray arr = jsonArr("history"), out = new JSONArray();
            JSONObject o = new JSONObject(); o.put("title", title == null ? url : title); o.put("url", url);
            out.put(o);
            for (int i = 0; i < arr.length() && out.length() < 200; i++)
                if (!arr.getJSONObject(i).optString("url").equals(url)) out.put(arr.get(i));
            prefs.edit().putString("history", out.toString()).apply();
        } catch (Exception ignored) {}
    }
    boolean isBookmarked(String url) {
        JSONArray arr = jsonArr("bookmarks");
        for (int i = 0; i < arr.length(); i++)
            if (arr.optJSONObject(i) != null && arr.optJSONObject(i).optString("url").equals(url)) return true;
        return false;
    }
    void toggleBookmark() {
        Tab t = cur();
        if (t.home || t.url == null) { toast("Open a site first"); return; }
        try {
            JSONArray arr = jsonArr("bookmarks"), out = new JSONArray();
            boolean exists = isBookmarked(t.url);
            if (!exists) { JSONObject o = new JSONObject(); o.put("title", t.title); o.put("url", t.url); out.put(o); }
            for (int i = 0; i < arr.length(); i++)
                if (!arr.getJSONObject(i).optString("url").equals(t.url)) out.put(arr.get(i));
            prefs.edit().putString("bookmarks", out.toString()).apply();
            toast(exists ? "Bookmark removed" : "Bookmarked ★");
        } catch (Exception ignored) {}
    }
    void listDialog(String title, String key, boolean clearable) {
        JSONArray arr = jsonArr(key);
        if (arr.length() == 0) { toast("Nothing here yet"); return; }
        String[] labels = new String[arr.length()];
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            labels[i] = (o == null ? "" : o.optString("title")) + "\n" + (o == null ? "" : o.optString("url"));
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle(title)
            .setItems(labels, (d, w) -> {
                JSONObject o = arr.optJSONObject(w);
                if (o != null) loadIn(cur(), o.optString("url"));
            });
        if (clearable) b.setNeutralButton("Clear all", (d, w) -> {
            prefs.edit().remove(key).apply(); toast("Cleared");
        });
        b.setNegativeButton("Close", null).show();
    }
    void findInPage() {
        if (cur().home) { toast("Open a site first"); return; }
        EditText input = new EditText(this); input.setHint("Find on page"); input.setTextColor(INK);
        new AlertDialog.Builder(this).setTitle("Find in page").setView(input)
            .setPositiveButton("Find", (d, w) -> {
                String q = input.getText().toString();
                if (!q.isEmpty()) {
                    cur().web.findAllAsync(q);
                    toast("Tap Next in menu to jump");
                }
            })
            .setNeutralButton("Next ›", (d, w) -> cur().web.findNext(true))
            .setNegativeButton("Close", (d, w) -> cur().web.clearMatches()).show();
    }
    void menuDialog() {
        Tab t = cur();
        String[] items = {
            "＋  New tab", "◐  New incognito tab", "✦  AI Mode",
            (t.url != null && isBookmarked(t.url) ? "★  Remove bookmark" : "☆  Bookmark this page"),
            "★  Bookmarks", "◷  History", "⬇  Downloads",
            "🔎  Find in page",
            (prefs.getBoolean("desktop", false) ? "✓ " : "") + "🖥  Desktop site",
            (prefs.getBoolean("forcedark", false) ? "✓ " : "") + "🌙  Force dark mode",
            "🖼  Wallpaper & blur", "⚙  Settings", "↗  Share page", "↻  Reload",
            "📖  Reader mode (OLED)",
            (bgAudio ? "✓ " : "") + "🎧  Background audio"};
        new AlertDialog.Builder(this).setTitle("Sora").setItems(items, (d, w) -> {
            switch (w) {
                case 0: newTab(false); break;
                case 1: gate(() -> newTab(true)); break;
                case 2: aiMode(); break;
                case 3: toggleBookmark(); break;
                case 4: listDialog("Bookmarks", "bookmarks", true); break;
                case 5: listDialog("History", "history", true); break;
                case 6: gate(this::downloadsDialog); break;
                case 7: findInPage(); break;
                case 8: {
                    boolean on = !prefs.getBoolean("desktop", false);
                    prefs.edit().putBoolean("desktop", on).apply();
                    for (Tab x : tabs) if (x.web != null) x.web.getSettings().setUserAgentString(on ? DESKTOP_UA : null);
                    if (!cur().home) cur().web.reload();
                    toast("Desktop site " + (on ? "on" : "off"));
                    break;
                }
                case 9: {
                    boolean on = !prefs.getBoolean("forcedark", false);
                    prefs.edit().putBoolean("forcedark", on).apply();
                    for (Tab x : tabs) if (x.web != null) applyForceDark(x.web);
                    if (!cur().home) cur().web.reload();
                    toast("Force dark " + (on ? "on" : "off"));
                    break;
                }
                case 10: wallpaperDialog(); break;
                case 11: settingsDialog(); break;
                case 12:
                    if (cur().url != null) {
                        Intent sh = new Intent(Intent.ACTION_SEND);
                        sh.setType("text/plain"); sh.putExtra(Intent.EXTRA_TEXT, cur().url);
                        startActivity(Intent.createChooser(sh, "Share"));
                    } else toast("Open a site first");
                    break;
                case 13: if (!cur().home && cur().web != null) cur().web.reload(); break;
                case 14: readerMode(); break;
                case 15: toggleBgAudio(); break;
            }
        }).show();
    }
    void settingsDialog() {
        String eng = prefs.getString("engine", "google");
        String[] items = {
            (eng.equals("google") ? "✓ " : "") + "Search: Google",
            (eng.equals("ddg") ? "✓ " : "") + "Search: DuckDuckGo",
            (eng.equals("brave") ? "✓ " : "") + "Search: Brave",
            (adblockOn() ? "✓ " : "") + "Ad blocker",
            "Clear history", "Clear cache & cookies",
            (prefs.getBoolean("biolock", false) ? "✓ " : "") + "Biometric lock (incognito & downloads)",
            "About Sora"};
        new AlertDialog.Builder(this).setTitle("Settings").setItems(items, (d, w) -> {
            if (w == 0) prefs.edit().putString("engine", "google").apply();
            else if (w == 1) prefs.edit().putString("engine", "ddg").apply();
            else if (w == 2) prefs.edit().putString("engine", "brave").apply();
            else if (w == 3) { prefs.edit().putBoolean("adblock", !adblockOn()).apply(); updateShield(); }
            else if (w == 4) { prefs.edit().remove("history").apply(); toast("History cleared"); }
            else if (w == 5) {
                for (Tab x : tabs) if (x.web != null) { x.web.clearCache(true); x.web.clearHistory(); x.web.clearFormData(); }
                CookieManager.getInstance().removeAllCookies(null);
                toast("Cache & cookies cleared");
            } else if (w == 6) {
                prefs.edit().putBoolean("biolock", !prefs.getBoolean("biolock", false)).apply();
                toast("Biometric lock " + (prefs.getBoolean("biolock", false) ? "on" : "off"));
            } else new AlertDialog.Builder(this).setTitle("Sora Browser")
                .setMessage("Fast, lightweight browser by Gyan.\n\nReal network ad-blocker, multi-tab, incognito, downloads, AI Mode (web AI chat), bookmarks and history.\n\nVersion 1.0.0")
                .setPositiveButton("OK", null).show();
            if (w < 4) toast("Saved");
        }).show();
    }
    void wallpaperDialog() {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(10), dp(22), 0);
        box.addView(tv("Blur", 15, INK, true));
        SeekBar blur = new SeekBar(this); blur.setMax(25);
        blur.setProgress(prefs.getInt("blur", 0));
        box.addView(blur);
        box.addView(tv("Dim", 15, INK, true));
        SeekBar dim = new SeekBar(this); dim.setMax(90);
        dim.setProgress(prefs.getInt("dim", 45));
        box.addView(dim);
        SeekBar.OnSeekBarChangeListener l = new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                prefs.edit().putInt("blur", blur.getProgress()).putInt("dim", dim.getProgress()).apply();
                applyWallpaper();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        };
        blur.setOnSeekBarChangeListener(l); dim.setOnSeekBarChangeListener(l);
        new AlertDialog.Builder(this).setTitle("Wallpaper").setView(box)
            .setPositiveButton("Pick from gallery", (d, w) -> {
                Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                in.setType("image/*"); in.addCategory(Intent.CATEGORY_OPENABLE);
                try { startActivityForResult(in, 43); } catch (Exception e) { toast("Gallery not found"); }
            })
            .setNeutralButton("Default", (d, w) -> {
                new File(getFilesDir(), "wallpaper.jpg").delete();
                applyWallpaper();
            })
            .setNegativeButton("Done", null).show();
    }
    void applyWallpaper() {
        File f = new File(getFilesDir(), "wallpaper.jpg");
        if (f.exists()) {
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inSampleSize = 2;
            Bitmap bm = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            if (bm != null) wallpaper.setImageBitmap(bm);
        } else {
            // Default deep gradient wallpaper drawn in code
            Bitmap bm = Bitmap.createBitmap(64, 128, Bitmap.Config.ARGB_8888);
            for (int y = 0; y < 128; y++) {
                int c = Color.rgb(5 + y / 8, 18 + y / 6, 28 + y / 4);
                for (int x = 0; x < 64; x++) bm.setPixel(x, y, c);
            }
            wallpaper.setImageBitmap(bm);
        }
        int blur = prefs.getInt("blur", 0);
        if (Build.VERSION.SDK_INT >= 31 && blur > 0)
            wallpaper.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(blur, blur, android.graphics.Shader.TileMode.CLAMP));
        else if (Build.VERSION.SDK_INT >= 31) wallpaper.setRenderEffect(null);
        dimView.setAlpha(prefs.getInt("dim", 45) / 100f);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 42 && res == RESULT_OK && data != null) {
            ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) loadIn(cur(), smartUrl(r.get(0)));
        } else if (req == 43 && res == RESULT_OK && data != null && data.getData() != null) {
            try (InputStream in = getContentResolver().openInputStream(data.getData());
                 FileOutputStream out = new FileOutputStream(new File(getFilesDir(), "wallpaper.jpg"))) {
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                applyWallpaper(); toast("Wallpaper set");
            } catch (Exception e) { toast("Could not set wallpaper"); }
        } else if (req == 44) {
            if (fileCb != null) {
                Uri[] uris = null;
                if (res == RESULT_OK && data != null && data.getData() != null) uris = new Uri[]{data.getData()};
                fileCb.onReceiveValue(uris); fileCb = null;
            }
        }
    }
    @Override public void onBackPressed() {
        if (customView != null) {
            fullBox.removeAllViews(); fullBox.setVisibility(View.GONE);
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            if (customCb != null) customCb.onCustomViewHidden();
            customView = null; customCb = null; return;
        }
        if (tabGridScroll.getVisibility() == View.VISIBLE) { tabGridScroll.setVisibility(View.GONE); return; }
        Tab t = cur();
        if (!t.home && t.web.canGoBack()) t.web.goBack();
        else if (!t.home) goHome();
        else super.onBackPressed();
    }
    @Override public boolean onKeyDown(int code, KeyEvent ev) {
        if (code == KeyEvent.KEYCODE_BACK) { onBackPressed(); return true; }
        return super.onKeyDown(code, ev);
    }
    @Override protected void onPause() {
        if (!bgAudio) for (Tab t : tabs) if (t.web != null) t.web.onPause();
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        for (Tab t : tabs) if (t.web != null) t.web.onResume();
    }
    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == 45 && pendingPerm != null) {
            boolean ok = res.length > 0;
            for (int r : res) if (r != android.content.pm.PackageManager.PERMISSION_GRANTED) ok = false;
            if (ok) pendingPerm.grant(pendingPerm.getResources()); else pendingPerm.deny();
            pendingPerm = null;
        }
    }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (bgAudio) stopService(new Intent(this, MediaService.class));
        for (Tab t : tabs) {
            if (t.web == null) continue;
            if (t.incognito) { t.web.clearCache(true); t.web.clearHistory(); t.web.clearFormData(); }
            t.web.stopLoading(); t.web.setWebViewClient(null); t.web.setWebChromeClient(null);
            webBox.removeView(t.web); t.web.removeAllViews(); t.web.destroy(); t.web = null;
        }
        if (instance == this) instance = null;
        super.onDestroy();
    }

    void attachSwipe(View v) {
        final float[] d = new float[2];
        v.setOnTouchListener((view, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) { d[0] = ev.getX(); d[1] = ev.getY(); }
            else if (ev.getAction() == MotionEvent.ACTION_UP) {
                float dx = ev.getX() - d[0], dy = ev.getY() - d[1];
                if (dy < -dp(60) && Math.abs(dy) > Math.abs(dx)) { showTabs(); return true; }
                if (Math.abs(dx) > dp(70) && tabs.size() > 1) {
                    active = (active + (dx < 0 ? 1 : tabs.size() - 1)) % tabs.size();
                    refresh(); toast("Tab " + (active + 1) + "/" + tabs.size());
                    return true;
                }
            }
            return false;
        });
    }
    void scheduleHibernation() {
        handler.postDelayed(new Runnable() {
            public void run() {
                long now = System.currentTimeMillis();
                for (int i = 0; i < tabs.size(); i++) {
                    Tab t = tabs.get(i);
                    if (i != active && !t.hibernated && t.web != null && !t.home
                            && now - t.lastActive > 10 * 60 * 1000L) hibernate(t);
                }
                handler.postDelayed(this, 60 * 1000L);
            }
        }, 60 * 1000L);
    }
    void hibernate(Tab t) {
        try {
            Bitmap bm = Bitmap.createBitmap(360, 640, Bitmap.Config.ARGB_8888);
            android.graphics.Canvas c = new android.graphics.Canvas(bm);
            c.scale(360f / Math.max(1, t.web.getWidth()), 640f / Math.max(1, t.web.getHeight()));
            t.web.draw(c);
            t.thumb = Bitmap.createScaledBitmap(bm, 180, 320, true);
        } catch (Exception ignored) {}
        t.state = new Bundle();
        try { t.web.saveState(t.state); } catch (Exception ignored) {}
        webBox.removeView(t.web);
        t.web.stopLoading(); t.web.setWebViewClient(null); t.web.setWebChromeClient(null);
        t.web.removeAllViews(); t.web.destroy(); t.web = null;
        t.hibernated = true;
    }
    void wakeTab(Tab t) {
        t.hibernated = false;
        if (t.web == null) attachTab(t);
        if (t.state != null) {
            try { t.web.restoreState(t.state); } catch (Exception ignored) {}
            t.state = null;
        } else if (!t.home && t.url != null) t.web.loadUrl(t.url);
    }
    void gate(Runnable action) {
        if (!prefs.getBoolean("biolock", false) || Build.VERSION.SDK_INT < 28) { action.run(); return; }
        try {
            BiometricPrompt.Builder b = new BiometricPrompt.Builder(this)
                .setTitle("Sora lock").setSubtitle("Confirm to continue");
            if (Build.VERSION.SDK_INT >= 30) b.setAllowedAuthenticators(
                android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
                | android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL);
            else b.setNegativeButton("Cancel", getMainExecutor(), (d, w) -> {});
            b.build().authenticate(new CancellationSignal(), getMainExecutor(),
                new BiometricPrompt.AuthenticationCallback() {
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) { action.run(); }
                    public void onAuthenticationError(int code, CharSequence msg) { toast("Locked: " + msg); }
                });
        } catch (Exception e) { action.run(); }
    }
    void downloadsDialog() {
        DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        java.util.List<Long> ids = new java.util.ArrayList<>();
        java.util.List<String> labels = new java.util.ArrayList<>();
        for (String x : prefs.getString("dlIds", "").split(",")) {
            if (x.isEmpty()) continue;
            long id; try { id = Long.parseLong(x); } catch (Exception e) { continue; }
            Cursor c = dm.query(new DownloadManager.Query().setFilterById(id));
            if (c != null && c.moveToFirst()) {
                String title = c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE));
                int st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                long done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                long total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                String stTxt = st == DownloadManager.STATUS_SUCCESSFUL ? "Done"
                    : st == DownloadManager.STATUS_RUNNING ? "Downloading"
                    : st == DownloadManager.STATUS_PAUSED ? "Paused"
                    : st == DownloadManager.STATUS_FAILED ? "Failed" : "Pending";
                ids.add(id);
                labels.add(title + "\n" + stTxt + (total > 0 ? " • " + (done * 100 / total) + "%" : ""));
            }
            if (c != null) c.close();
        }
        if (ids.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("Downloads").setMessage("No downloads yet.")
                .setPositiveButton("Open system downloads", (d, w) -> {
                    try { startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)); } catch (Exception ignored) {}
                }).setNegativeButton("Close", null).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle("Downloads")
            .setItems(labels.toArray(new String[0]), (d, w) -> downloadActions(ids.get(w)))
            .setNegativeButton("Close", null).show();
    }
    void downloadActions(long id) {
        DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        String[] items = {"Open", "Share", "Pause", "Resume", "Remove"};
        new AlertDialog.Builder(this).setTitle("Download").setItems(items, (d, w) -> {
            Uri uri = dm.getUriForDownloadedFile(id);
            try {
                if (w == 0 && uri != null) {
                    Intent in = new Intent(Intent.ACTION_VIEW);
                    in.setDataAndType(uri, dm.getMimeTypeForDownloadedFile(id));
                    in.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(in);
                } else if (w == 1 && uri != null) {
                    Intent sh = new Intent(Intent.ACTION_SEND);
                    sh.setType(dm.getMimeTypeForDownloadedFile(id));
                    sh.putExtra(Intent.EXTRA_STREAM, uri);
                    sh.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(sh, "Share file"));
                } else if (w == 2 || w == 3) {
                    try {
                        java.lang.reflect.Method m = DownloadManager.class.getMethod(
                            w == 2 ? "pauseDownload" : "resumeDownload", long[].class);
                        m.invoke(dm, (Object) new long[]{id});
                        toast(w == 2 ? "Paused" : "Resumed");
                    } catch (Exception e) { toast("Pause/resume not supported by this phone"); }
                } else if (w == 4) { dm.remove(id); toast("Removed"); }
            } catch (Exception e) { toast("Could not open file"); }
        }).show();
    }
    void readerMode() {
        if (cur().home || cur().web == null) { toast("Open an article first"); return; }
        cur().web.evaluateJavascript(
            "(function(){var a=document.querySelector('article')||document.querySelector('main')||document.body;"
            + "var t=a?a.innerText:'';return t.substring(0,60000)})()",
            v -> {
                String text = v == null ? "" : v;
                try { text = new org.json.JSONTokener(text).nextValue().toString(); } catch (Exception ignored) {}
                if (readerScroll != null) root.removeView(readerScroll);
                readerScroll = new ScrollView(this);
                readerScroll.setBackgroundColor(Color.BLACK);
                LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(dp(24), dp(48), dp(24), dp(60));
                TextView close = pillBtn("✕ Close reader", 0xFF141B24, INK);
                close.setOnClickListener(x -> { root.removeView(readerScroll); readerScroll = null; });
                col.addView(close);
                TextView title = tv(cur().title, 26, Color.WHITE, true);
                title.setPadding(0, dp(20), 0, dp(16));
                col.addView(title);
                TextView body = tv(text.isEmpty() ? "No readable text found on this page." : text, 18, 0xFFE8E8E8, false);
                body.setLineSpacing(dp(6), 1.15f);
                body.setTypeface(Typeface.SERIF);
                col.addView(body);
                readerScroll.addView(col);
                root.addView(readerScroll, new FrameLayout.LayoutParams(-1, -1));
            });
    }
    void toggleBgAudio() {
        bgAudio = !bgAudio;
        Intent in = new Intent(this, MediaService.class);
        if (bgAudio) {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(in); else startService(in);
            toast("Background audio on — media plays with screen locked");
        } else { stopService(in); toast("Background audio off"); }
    }
    public void mediaControl(String action) {
        runOnUiThread(() -> {
            if (cur().web == null) return;
            String js = "play".equals(action)
                ? "document.querySelectorAll('video,audio').forEach(m=>m.play())"
                : "document.querySelectorAll('video,audio').forEach(m=>m.pause())";
            cur().web.evaluateJavascript(js, null);
        });
    }
}
