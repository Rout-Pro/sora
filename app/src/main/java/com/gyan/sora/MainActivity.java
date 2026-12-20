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
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RadialGradient;
import android.graphics.Shader;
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
    static final int GREEN = 0xFF34D399, INK = 0xFFF5F4F0, MUTED = 0xFFA1A1A6, CORAL = 0xFFD97757;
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
    FrameLayout innerShell;
    LinearLayout composerWrap, composerCard, chipsRow, webToolbar, drawer, plusPop;
    ScrollView bookmarksPanel, toolsPanel, settingsPanel, historyOverlay;
    LinearLayout bookmarksCol, toolsCol, settingsCol, drawerHistory, historyList;
    TextView engineLabel, greetingView, shieldPill, centerTitle, dockPill;
    IconView incognitoBtn;
    IconView[] dockBtns = new IconView[4];
    CosmicView cosmic;
    int navTab = 0; boolean settingsOpen = false;
    int accent() { return prefs == null ? CORAL : prefs.getInt("accent", CORAL); }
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
        FrameLayout mic = iconCircle(IconView.MIC, INK, 0); mic.setPadding(dp(8), dp(8), dp(4), dp(8));
        mic.setOnClickListener(v -> voiceSearch());
        row.addView(mic);
        FrameLayout go = iconCircle(IconView.WAVE, GREEN, 0); go.setPadding(dp(8), dp(8), dp(8), dp(8));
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

    TextView glassPill(String text, int sp, int color, boolean bold) {
        TextView t = tv(text, sp, color, bold); t.setGravity(Gravity.CENTER);
        t.setBackground(glass(999, 0x8C1E2A26, 0x33FFFFFF));
        t.setPadding(dp(14), dp(8), dp(14), dp(8));
        return t;
    }
    TextView circleBtn(String text, int sp) {
        TextView t = tv(text, sp, INK, false); t.setGravity(Gravity.CENTER);
        t.setBackground(glass(999, 0x8C1E2A26, 0x33FFFFFF));
        return t;
    }
    IconView icon(int kind, int color) { IconView v = new IconView(this, kind, color); return v; }
    FrameLayout iconCircle(int kind, int color, int bg) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(glass(999, bg, 0x33FFFFFF));
        IconView iv = icon(kind, color);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(20), dp(20));
        lp.gravity = Gravity.CENTER; f.addView(iv, lp);
        return f;
    }
    String greeting() {
        int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        String g = h < 12 ? "Morning" : h < 17 ? "Afternoon" : "Evening";
        return g + ", Gyan";
    }
    LinearLayout glassCard() {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(glass(24, 0x7A14201C, 0x30FFFFFF)); c.setElevation(dp(10));
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        return c;
    }

    void buildUi() {
        root = new FrameLayout(this); root.setBackgroundColor(Color.BLACK);

        // Inner rounded shell (28dp top corners) holding wallpaper + web + panels
        innerShell = new FrameLayout(this);
        GradientDrawable shellBg = new GradientDrawable();
        shellBg.setColor(0xFF07110E);
        shellBg.setCornerRadii(new float[]{dp(28),dp(28),dp(28),dp(28),0,0,0,0});
        shellBg.setStroke(dp(1), 0x1AFFFFFF);
        innerShell.setBackground(shellBg);
        innerShell.setClipToOutline(true);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(-1, -1);
        ip.setMargins(0, dp(64), 0, dp(64));
        root.addView(innerShell, ip);

        cosmic = new CosmicView(this);
        innerShell.addView(cosmic, new FrameLayout.LayoutParams(-1, -1));
        wallpaper = new ImageView(this); wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        innerShell.addView(wallpaper, new FrameLayout.LayoutParams(-1, -1));
        dimView = new View(this); dimView.setBackgroundColor(Color.BLACK);
        innerShell.addView(dimView, new FrameLayout.LayoutParams(-1, -1));
        webBox = new FrameLayout(this); webBox.setBackgroundColor(Color.TRANSPARENT);
        innerShell.addView(webBox, new FrameLayout.LayoutParams(-1, -1));

        // Home: coral starburst, serif greeting, shield pill, speed dial
        homeLayout = new LinearLayout(this);
        homeLayout.setOrientation(LinearLayout.VERTICAL);
        homeLayout.setGravity(Gravity.CENTER_HORIZONTAL);
        homeLayout.setPadding(dp(22), dp(20), dp(22), dp(120));
        View topSpace = new View(this);
        homeLayout.addView(topSpace, new LinearLayout.LayoutParams(-1, 0, 1f));
        IconView star = icon(IconView.STARBURST, CORAL); star.setTag("star");
        LinearLayout.LayoutParams starLp = new LinearLayout.LayoutParams(dp(38), dp(38));
        starLp.gravity = Gravity.CENTER_HORIZONTAL;
        homeLayout.addView(star, starLp);
        greetingView = tv(greeting(), 31, INK, false);
        greetingView.setTypeface(Typeface.SERIF); greetingView.setGravity(Gravity.CENTER);
        greetingView.setPadding(0, dp(6), 0, dp(14));
        homeLayout.addView(greetingView);
        homeModeLabel = tv("Incognito", 22, INK, true); homeModeLabel.setGravity(Gravity.CENTER);
        homeLayout.addView(homeModeLabel);
        shieldPill = glassPill("Sora Shield · Active", 12, INK, false);
        shieldPill.setOnClickListener(v -> switchNav(2));
        homeLayout.addView(shieldPill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        statusPill = tv("", 12, MUTED, false); statusPill.setGravity(Gravity.CENTER);
        statusPill.setPadding(0, dp(10), 0, 0);
        statusPill.setOnClickListener(v -> shieldDialog());
        statusPill.setVisibility(View.GONE);
        shortcutsRow = new LinearLayout(this); shortcutsRow.setOrientation(LinearLayout.HORIZONTAL);
        shortcutsRow.setPadding(dp(6), dp(16), dp(6), dp(6));
        View botSpace = new View(this);
        homeLayout.addView(botSpace, new LinearLayout.LayoutParams(-1, 0, 1.2f));
        innerShell.addView(homeLayout, new FrameLayout.LayoutParams(-1, -1));

        // Webpage action toolbar pills
        webToolbar = new LinearLayout(this); webToolbar.setOrientation(LinearLayout.HORIZONTAL);
        webToolbar.setGravity(Gravity.CENTER_VERTICAL); webToolbar.setPadding(dp(12), dp(10), dp(12), dp(6));
        TextView wtHome = glassPill("Home", 12, INK, false);
        wtHome.setOnClickListener(v -> goHome());
        webToolbar.addView(wtHome);
        TextView wtSpark = glassPill("Spark", 12, CORAL, true);
        wtSpark.setOnClickListener(v -> aiMode());
        LinearLayout.LayoutParams wtp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wtp.setMargins(dp(6), 0, 0, 0); webToolbar.addView(wtSpark, wtp);
        View wtSpace = new View(this);
        webToolbar.addView(wtSpace, new LinearLayout.LayoutParams(0, 1, 1f));
        TextView wtAa = glassPill("Aa", 12, INK, false);
        wtAa.setOnClickListener(v -> readerMode());
        webToolbar.addView(wtAa);
        TextView wtFind = glassPill("Find", 12, INK, false);
        wtFind.setOnClickListener(v -> findInPage());
        LinearLayout.LayoutParams wtp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wtp2.setMargins(dp(6), 0, dp(6), 0); webToolbar.addView(wtFind, wtp2);
        FrameLayout wtStar = iconCircle(IconView.STAR, INK, 0x8C1E2A26);
        wtStar.setOnClickListener(v -> toggleBookmark());
        webToolbar.addView(wtStar, new LinearLayout.LayoutParams(dp(34), dp(34)));
        webToolbar.setVisibility(View.GONE);
        FrameLayout.LayoutParams wtlp = new FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        wtlp.gravity = Gravity.TOP;
        innerShell.addView(webToolbar, wtlp);

        // Panels: Bookmarks / Tools / Settings
        bookmarksPanel = panelScroll(); bookmarksCol = panelCol(bookmarksPanel);
        toolsPanel = panelScroll(); toolsCol = panelCol(toolsPanel);
        settingsPanel = panelScroll(); settingsCol = panelCol(settingsPanel);
        innerShell.addView(bookmarksPanel, new FrameLayout.LayoutParams(-1, -1));
        innerShell.addView(toolsPanel, new FrameLayout.LayoutParams(-1, -1));
        innerShell.addView(settingsPanel, new FrameLayout.LayoutParams(-1, -1));

        tabGridScroll = new ScrollView(this);
        tabGridScroll.setBackgroundColor(Color.TRANSPARENT); tabGridScroll.setVisibility(View.GONE);
        innerShell.addView(tabGridScroll, new FrameLayout.LayoutParams(-1, -1));

        // Top bar: pure black, 2-line menu, center slot, paired search + incognito
        topBar = new LinearLayout(this); topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(16), dp(11), dp(16), dp(11));
        topBar.setBackgroundColor(Color.BLACK);
        FrameLayout menuBtn = iconCircle(IconView.MENU, INK, 0x8C222226);
        menuBtn.setOnClickListener(v -> openDrawer());
        topBar.addView(menuBtn, new LinearLayout.LayoutParams(dp(42), dp(42)));
        centerTitle = tv("", 14, MUTED, false); centerTitle.setGravity(Gravity.CENTER);
        centerTitle.setMaxLines(1);
        topBar.addView(centerTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout pair = new LinearLayout(this); pair.setOrientation(LinearLayout.HORIZONTAL);
        pair.setBackground(glass(999, 0x8C222226, 0x33FFFFFF));
        pair.setPadding(dp(3), dp(3), dp(3), dp(3));
        FrameLayout histBtn = new FrameLayout(this);
        IconView histIcon = icon(IconView.SEARCH, INK);
        FrameLayout.LayoutParams hiLp = new FrameLayout.LayoutParams(dp(20), dp(20));
        hiLp.gravity = Gravity.CENTER; histBtn.addView(histIcon, hiLp);
        histBtn.setOnClickListener(v -> openHistoryOverlay());
        pair.addView(histBtn, new LinearLayout.LayoutParams(dp(40), dp(36)));
        FrameLayout incWrap = new FrameLayout(this);
        incognitoBtn = icon(IconView.GHOST, INK);
        FrameLayout.LayoutParams iiLp = new FrameLayout.LayoutParams(dp(20), dp(20));
        iiLp.gravity = Gravity.CENTER; incWrap.addView(incognitoBtn, iiLp);
        incWrap.setOnClickListener(v -> toggleIncognito());
        pair.addView(incWrap, new LinearLayout.LayoutParams(dp(40), dp(36)));
        topBar.addView(pair);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-1, dp(64));
        tp.gravity = Gravity.TOP;
        root.addView(topBar, tp);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100); progress.setVisibility(View.GONE);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1, dp(3));
        pp.gravity = Gravity.TOP; pp.setMargins(0, dp(64), 0, 0);
        root.addView(progress, pp);

        // Floating liquid-glass composer card
        composerWrap = new LinearLayout(this); composerWrap.setOrientation(LinearLayout.VERTICAL);
        chipsRow = new LinearLayout(this); chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        chipsRow.setPadding(dp(4), 0, dp(4), dp(8));
        String[][] chips = {{"https://", null}, {".com", null}, {"youtube.com", "https://youtube.com"},
            {"github.com", "https://github.com"}, {"google.com", "https://google.com"}};
        for (String[] c : chips) {
            TextView chip = glassPill(c[0], 12, INK, false);
            chip.setOnClickListener(v -> {
                if (c[1] == null) { urlInput.append(c[0]); urlInput.requestFocus(); }
                else loadIn(cur(), c[1]);
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.setMargins(0, 0, dp(6), 0);
            chipsRow.addView(chip, cp);
        }
        chipsRow.setVisibility(View.GONE);
        composerWrap.addView(chipsRow);
        composerCard = new LinearLayout(this); composerCard.setOrientation(LinearLayout.VERTICAL);
        composerCard.setBackground(glass(26, 0xD916211D, 0x38FFFFFF));
        composerCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        composerCard.setElevation(dp(14));
        urlInput = searchField("Search or enter URL");
        homeInput = urlInput;
        shieldTop = new TextView(this); shieldHome = shieldTop;
        composerCard.addView(urlInput, new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout crow = new LinearLayout(this); crow.setOrientation(LinearLayout.HORIZONTAL);
        crow.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout plus = iconCircle(IconView.PLUS, INK, 0x8C222226);
        plus.setOnClickListener(v -> { hideKb(); togglePlus(); });
        crow.addView(plus, new LinearLayout.LayoutParams(dp(36), dp(36)));
        engineLabel = glassPill("Google · Shield", 12, INK, false);
        engineLabel.setOnClickListener(v -> engineSheet());
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ep.setMargins(dp(6), 0, 0, 0);
        crow.addView(engineLabel, ep);
        View cspace = new View(this);
        crow.addView(cspace, new LinearLayout.LayoutParams(0, 1, 1f));
        FrameLayout mic = iconCircle(IconView.MIC, INK, 0x8C222226);
        mic.setOnClickListener(v -> voiceSearch());
        crow.addView(mic, new LinearLayout.LayoutParams(dp(36), dp(36)));
        FrameLayout go = iconCircle(IconView.WAVE, 0xFF0A0A0C, 0xFFF5F4F0);
        go.setOnClickListener(v -> submitComposer());
        go.setOnLongClickListener(v -> { urlInput.setText(""); return true; });
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(36), dp(36));
        gp.setMargins(dp(6), 0, 0, 0);
        crow.addView(go, gp);
        composerCard.addView(crow);
        composerWrap.addView(composerCard);
        attachSwipe(composerCard);
        urlInput.setOnEditorActionListener((v, id, ev) -> { submitComposer(); return true; });
        urlInput.setOnFocusChangeListener((v, f) -> chipsRow.setVisibility(f ? View.VISIBLE : View.GONE));
        FrameLayout.LayoutParams cwp = new FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        cwp.gravity = Gravity.BOTTOM; cwp.setMargins(dp(14), 0, dp(14), dp(76));
        root.addView(composerWrap, cwp);

        // Plus popover
        plusPop = new LinearLayout(this); plusPop.setOrientation(LinearLayout.VERTICAL);
        plusPop.setBackground(glass(26, 0xF216211D, 0x38FFFFFF));
        plusPop.setPadding(dp(8), dp(8), dp(8), dp(8));
        plusPop.setElevation(dp(20));
        String[] plusItems = {"QR & Lens", "BG Video", "Downloads", "Speed Dial", "Shield & Tools", "More"};
        int[] plusIcons = {IconView.QR, IconView.IMAGE, IconView.DOWNLOAD, IconView.GRID, IconView.SHIELD, IconView.MORE};
        for (int i = 0; i < plusItems.length; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this); item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(14), dp(11), dp(14), dp(11));
            item.addView(icon(plusIcons[i], i == 4 ? GREEN : INK), new LinearLayout.LayoutParams(dp(20), dp(20)));
            TextView label = tv(plusItems[i], 14, INK, false); label.setPadding(dp(12), 0, 0, 0);
            item.addView(label);
            item.setOnClickListener(v -> { plusPop.setVisibility(View.GONE); plusAction(idx); });
            plusPop.addView(item);
            if (i == 3) {
                View div = new View(this); div.setBackgroundColor(0x22FFFFFF);
                plusPop.addView(div, new LinearLayout.LayoutParams(-1, dp(1)));
            }
        }
        plusPop.setVisibility(View.GONE);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(228), ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.gravity = Gravity.BOTTOM | Gravity.LEFT; plp.setMargins(dp(14), 0, 0, dp(176));
        root.addView(plusPop, plp);

        // Bottom dock: black, sliding pill, 4 tabs, gesture bar
        bottomNav = new LinearLayout(this); bottomNav.setOrientation(LinearLayout.VERTICAL);
        bottomNav.setBackgroundColor(Color.BLACK);
        bottomNav.setPadding(dp(18), dp(6), dp(18), dp(4));
        FrameLayout dockTrack = new FrameLayout(this);
        dockPill = new TextView(this);
        dockPill.setBackground(glass(999, 0xFF2B2B2D, 0x22FFFFFF));
        FrameLayout.LayoutParams pillLp = new FrameLayout.LayoutParams(dp(72), dp(42));
        pillLp.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
        dockTrack.addView(dockPill, pillLp);
        LinearLayout dockRow = new LinearLayout(this); dockRow.setOrientation(LinearLayout.HORIZONTAL);
        int[] dockIcons = {IconView.COMPASS, IconView.BOOKMARK, IconView.TOOLS, IconView.TABS};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            FrameLayout wrap = new FrameLayout(this);
            IconView btn = icon(dockIcons[i], i == 0 ? INK : 0x8CFFFFFF);
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(dp(23), dp(23));
            blp.gravity = Gravity.CENTER; wrap.addView(btn, blp);
            wrap.setOnClickListener(v -> switchNav(idx));
            dockBtns[i] = btn;
            dockRow.addView(wrap, new LinearLayout.LayoutParams(0, dp(46), 1f));
        }
        tabCountBtn = tv("1", 9, INK, true); tabCountBtn.setGravity(Gravity.CENTER);
        tabCountBtn.setBackground(glass(999, 0xFF2B2B2D, 0x44FFFFFF));
        tabCountBtn.setPadding(dp(5), dp(1), dp(5), dp(1));
        FrameLayout.LayoutParams tcp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tcp.gravity = Gravity.RIGHT | Gravity.TOP; tcp.setMargins(0, dp(4), dp(26), 0);
        dockTrack.addView(dockRow, new FrameLayout.LayoutParams(-1, dp(46)));
        dockTrack.addView(tabCountBtn, tcp);
        bottomNav.addView(dockTrack);
        View gesture = new View(this);
        gesture.setBackground(glass(999, 0x4DFFFFFF, 0));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(124), dp(4));
        glp.gravity = Gravity.CENTER_HORIZONTAL; glp.setMargins(0, dp(5), 0, dp(3));
        bottomNav.addView(gesture, glp);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-1, dp(64));
        bp.gravity = Gravity.BOTTOM;
        root.addView(bottomNav, bp);
        dockTrack.post(() -> moveDockPill(false));

        // Sidebar drawer
        drawer = new LinearLayout(this); drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setBackgroundColor(0xF20A1511);
        drawer.setPadding(dp(20), dp(48), dp(20), dp(24));
        drawer.setElevation(dp(24));
        LinearLayout dhead = new LinearLayout(this); dhead.setOrientation(LinearLayout.HORIZONTAL);
        dhead.setGravity(Gravity.CENTER_VERTICAL);
        TextView dlogo = tv("Sora", 28, INK, false); dlogo.setTypeface(Typeface.SERIF);
        dhead.addView(dlogo, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        FrameLayout dclose = iconCircle(IconView.CLOSE, INK, 0x8C222226);
        dclose.setOnClickListener(v -> drawer.setVisibility(View.GONE));
        dhead.addView(dclose, new LinearLayout.LayoutParams(dp(32), dp(32)));
        drawer.addView(dhead);
        TextView dh = tv("RECENT HISTORY", 11, MUTED, true);
        dh.setPadding(0, dp(22), 0, dp(8));
        drawer.addView(dh);
        ScrollView dscroll = new ScrollView(this);
        drawerHistory = new LinearLayout(this); drawerHistory.setOrientation(LinearLayout.VERTICAL);
        dscroll.addView(drawerHistory);
        drawer.addView(dscroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout dfoot = new LinearLayout(this); dfoot.setOrientation(LinearLayout.HORIZONTAL);
        dfoot.setGravity(Gravity.CENTER_VERTICAL); dfoot.setPadding(0, dp(14), 0, 0);
        FrameLayout dset = iconCircle(IconView.GEAR, INK, 0x8C222226);
        dset.setOnClickListener(v -> { drawer.setVisibility(View.GONE); openSettings(); });
        dfoot.addView(dset, new LinearLayout.LayoutParams(dp(44), dp(44)));
        View dspace = new View(this);
        dfoot.addView(dspace, new LinearLayout.LayoutParams(0, 1, 1f));
        TextView dnew = tv("+ New Tab", 13, 0xFF0C0C0E, true); dnew.setGravity(Gravity.CENTER);
        dnew.setBackground(glass(999, 0xFFF5F4F0, 0));
        dnew.setPadding(dp(18), dp(12), dp(18), dp(12));
        dnew.setOnClickListener(v -> { drawer.setVisibility(View.GONE); switchNav(0); newTab(false); });
        dfoot.addView(dnew);
        drawer.addView(dfoot);
        drawer.setVisibility(View.GONE);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(dp(300), -1);
        dlp.gravity = Gravity.LEFT;
        root.addView(drawer, dlp);

        // History overlay
        historyOverlay = new ScrollView(this);
        historyOverlay.setBackgroundColor(0xF20A1511);
        historyList = new LinearLayout(this); historyList.setOrientation(LinearLayout.VERTICAL);
        historyList.setPadding(dp(16), dp(48), dp(16), dp(24));
        historyOverlay.addView(historyList);
        historyOverlay.setVisibility(View.GONE);
        root.addView(historyOverlay, new FrameLayout.LayoutParams(-1, -1));

        fullBox = new FrameLayout(this); fullBox.setBackgroundColor(Color.BLACK);
        fullBox.setVisibility(View.GONE);
        root.addView(fullBox, new FrameLayout.LayoutParams(-1, -1));

        setContentView(root);
        applyWallpaper(); buildShortcuts(); updateShield();
    }

    ScrollView panelScroll() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.TRANSPARENT); sv.setVisibility(View.GONE);
        return sv;
    }
    LinearLayout panelCol(ScrollView sv) {
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(18), dp(16), dp(90));
        sv.addView(col);
        return col;
    }
    void submitComposer() {
        String q = urlInput.getText().toString().trim();
        if (q.isEmpty()) { voiceSearch(); return; }
        hideKb(); switchNav(0); loadIn(cur(), smartUrl(q));
    }
    void togglePlus() {
        plusPop.setVisibility(plusPop.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
    }
    void plusAction(int i) {
        if (i == 0) qrLens();
        else if (i == 1) wallpaperDialog();
        else if (i == 2) gate(this::downloadsDialog);
        else if (i == 3) addShortcut();
        else if (i == 4) switchNav(2);
        else menuDialog();
    }
    void qrLens() {
        try {
            Intent in = new Intent("com.google.zxing.client.android.SCAN");
            in.putExtra("SCAN_MODE", "QR_CODE_MODE");
            startActivityForResult(in, 45);
        } catch (Exception e) {
            new AlertDialog.Builder(this).setTitle("QR & Lens")
                .setMessage("No QR scanner app found on this phone. Install any scanner, or type the link in the search bar.")
                .setPositiveButton("OK", null).show();
        }
    }
    void engineSheet() {
        String eng = prefs.getString("engine", "google");
        String[] items = {(eng.equals("google") ? "✓ " : "") + "Google",
            (eng.equals("ddg") ? "✓ " : "") + "DuckDuckGo",
            (eng.equals("brave") ? "✓ " : "") + "Brave",
            "Shield settings"};
        new AlertDialog.Builder(this).setTitle("Search engine").setItems(items, (d, w) -> {
            if (w == 0) prefs.edit().putString("engine", "google").apply();
            else if (w == 1) prefs.edit().putString("engine", "ddg").apply();
            else if (w == 2) prefs.edit().putString("engine", "brave").apply();
            else shieldDialog();
            updateShield();
        }).show();
    }
    void toggleIncognito() {
        if (cur().incognito) {
            for (int i = 0; i < tabs.size(); i++)
                if (!tabs.get(i).incognito) { active = i; switchNav(0); refresh(); return; }
            switchNav(0); newTab(false);
        } else gate(() -> { switchNav(0); newTab(true); toast("Incognito — no history saved"); });
    }
    void openDrawer() {
        drawerHistory.removeAllViews();
        JSONArray arr = jsonArr("history");
        if (arr.length() == 0) drawerHistory.addView(tv("No history yet", 13, MUTED, false));
        for (int i = 0; i < Math.min(arr.length(), 30); i++) {
            JSONObject o = arr.optJSONObject(i); if (o == null) continue;
            TextView row = tv(o.optString("title") + "\n" + hostOf(o.optString("url")), 13, INK, false);
            row.setPadding(dp(10), dp(10), dp(10), dp(10));
            row.setBackground(glass(16, 0x661A1A1E, 0x1AFFFFFF));
            final String url = o.optString("url");
            row.setOnClickListener(v -> { drawer.setVisibility(View.GONE); switchNav(0); loadIn(cur(), url); });
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.setMargins(0, 0, 0, dp(6));
            drawerHistory.addView(row, rp);
        }
        drawer.setVisibility(View.VISIBLE);
        drawer.setTranslationX(-dp(300));
        drawer.animate().translationX(0).setDuration(280).start();
    }
    void openHistoryOverlay() {
        historyList.removeAllViews();
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout back = iconCircle(IconView.BACK, INK, 0x8C222226);
        back.setOnClickListener(v -> historyOverlay.setVisibility(View.GONE));
        head.addView(back, new LinearLayout.LayoutParams(dp(40), dp(40)));
        EditText search = searchField("Search history...");
        search.setBackground(glass(999, 0x9E222226, 0x26FFFFFF));
        search.setPadding(dp(16), dp(8), dp(16), dp(8));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sp.setMargins(dp(10), 0, 0, 0);
        head.addView(search, sp);
        historyList.addView(head);
        LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, dp(16), 0, 0);
        historyList.addView(list);
        Runnable render = () -> {
            list.removeAllViews();
            String q = search.getText().toString().toLowerCase(Locale.US);
            JSONArray arr = jsonArr("history");
            int shown = 0;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i); if (o == null) continue;
                String label = o.optString("title") + "\n" + o.optString("url");
                if (!q.isEmpty() && !label.toLowerCase(Locale.US).contains(q)) continue;
                TextView row = tv(label, 13, INK, false);
                row.setPadding(dp(12), dp(11), dp(12), dp(11));
                row.setBackground(glass(16, 0x661A1A1E, 0x1AFFFFFF));
                final String url = o.optString("url");
                row.setOnClickListener(v -> { historyOverlay.setVisibility(View.GONE); switchNav(0); loadIn(cur(), url); });
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
                rp.setMargins(0, 0, 0, dp(6));
                list.addView(row, rp); shown++;
            }
            if (shown == 0) list.addView(tv("No matching history", 13, MUTED, false));
        };
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { render.run(); }
            public void afterTextChanged(android.text.Editable s) {}
        });
        render.run();
        historyOverlay.setVisibility(View.VISIBLE);
    }
    void moveDockPill(boolean animate) {
        if (dockPill == null || dockPill.getParent() == null) return;
        View track = (View) dockPill.getParent();
        int w = track.getWidth();
        if (w == 0) { track.post(() -> moveDockPill(animate)); return; }
        float target = w / 4f * navTab + (w / 4f - dp(72)) / 2f;
        if (animate) dockPill.animate().translationX(target).setDuration(320)
            .setInterpolator(new android.view.animation.OvershootInterpolator(0.8f)).start();
        else dockPill.setTranslationX(target);
        for (int i = 0; i < 4; i++) dockBtns[i].setColor(i == navTab ? INK : 0x8CFFFFFF);
    }
    void switchNav(int i) {
        navTab = i; settingsOpen = false;
        bookmarksPanel.setVisibility(i == 1 ? View.VISIBLE : View.GONE);
        toolsPanel.setVisibility(i == 2 ? View.VISIBLE : View.GONE);
        settingsPanel.setVisibility(View.GONE);
        if (i == 1) buildBookmarksPanel();
        if (i == 2) buildToolsPanel();
        if (i == 3) showTabs(); else tabGridScroll.setVisibility(View.GONE);
        moveDockPill(true);
        refresh();
    }
    void openSettings() {
        settingsOpen = true;
        bookmarksPanel.setVisibility(View.GONE); toolsPanel.setVisibility(View.GONE);
        tabGridScroll.setVisibility(View.GONE);
        buildSettingsPanel();
        settingsPanel.setVisibility(View.VISIBLE);
        refresh();
    }
    void buildBookmarksPanel() {
        bookmarksCol.removeAllViews();
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(tv("Bookmarks", 23, INK, true),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView add = tv("+ New folder", 12, 0xFF0C0C0E, true); add.setGravity(Gravity.CENTER);
        add.setBackground(glass(999, 0xFFF5F4F0, 0)); add.setPadding(dp(14), dp(8), dp(14), dp(8));
        add.setOnClickListener(v -> addShortcut());
        head.addView(add);
        bookmarksCol.addView(head);
        JSONArray arr = jsonArr("bookmarks");
        LinearLayout card = glassCard();
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.setMargins(0, dp(14), 0, dp(12));
        TextView fh = tv("Saved sites", 15, INK, true);
        card.addView(fh);
        card.addView(tv(arr.length() + " sites", 11, MUTED, false));
        if (arr.length() == 0) card.addView(tv("No bookmarks yet — open a site and tap the star", 12, MUTED, false));
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i); if (o == null) continue;
            TextView chip = glassPill(hostOf(o.optString("url")), 12, INK, false);
            final String url = o.optString("url");
            chip.setOnClickListener(v -> { switchNav(0); loadIn(cur(), url); });
            LinearLayout.LayoutParams chp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chp.setMargins(0, dp(8), dp(6), 0);
            card.addView(chip, chp);
        }
        bookmarksCol.addView(card, cp);
        bookmarksCol.addView(tv("Speed Dial", 15, INK, true));
        HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(row);
        bookmarksCol.addView(hs);
        // reuse shortcut tiles by temporarily pointing shortcutsRow
        LinearLayout keep = shortcutsRow; shortcutsRow = row; buildShortcuts(); shortcutsRow = keep; buildShortcuts();
    }
    void buildToolsPanel() {
        toolsCol.removeAllViews();
        toolsCol.addView(tv("Web Tools", 23, INK, true));
        LinearLayout shield = glassCard();
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.setMargins(0, dp(14), 0, dp(14));
        LinearLayout sh = new LinearLayout(this); sh.setOrientation(LinearLayout.HORIZONTAL);
        sh.setGravity(Gravity.CENTER_VERTICAL);
        sh.addView(tv("Sora Shield", 14, INK, true),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView prot = tv(adblockOn() ? "Protected" : "Off", 11, GREEN, true);
        prot.setBackground(glass(999, 0x2634D399, 0)); prot.setPadding(dp(10), dp(3), dp(10), dp(3));
        sh.addView(prot);
        shield.addView(sh);
        LinearLayout stats = new LinearLayout(this); stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setPadding(0, dp(12), 0, dp(6));
        String[][] st = {{String.valueOf(blockedTotal), "Ads"},
            {String.format(Locale.US, "%.1f", savedBytes / 1048576.0), "MB saved"},
            {String.valueOf(tabs.size()), "Tabs"}};
        for (String[] x : st) {
            LinearLayout cell = new LinearLayout(this); cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setBackground(glass(16, 0x59000000, 0));
            cell.setPadding(0, dp(10), 0, dp(10));
            TextView n = tv(x[0], 17, INK, true); n.setGravity(Gravity.CENTER);
            TextView l = tv(x[1], 10, MUTED, false); l.setGravity(Gravity.CENTER);
            cell.addView(n); cell.addView(l);
            LinearLayout.LayoutParams cellp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cellp.setMargins(dp(3), 0, dp(3), 0);
            stats.addView(cell, cellp);
        }
        shield.addView(stats);
        shield.addView(toggleView("AdBlock Engine", adblockOn(), () -> {
            prefs.edit().putBoolean("adblock", !adblockOn()).apply(); updateShield(); buildToolsPanel();
            if (!cur().home) cur().web.reload();
        }));
        shield.addView(toggleView("Tracker Blocker", prefs.getBoolean("tracker", true), () -> {
            prefs.edit().putBoolean("tracker", !prefs.getBoolean("tracker", true)).apply(); buildToolsPanel();
        }));
        shield.addView(toggleView("Cookie Popup Auto-Block", prefs.getBoolean("cookieblock", true), () -> {
            prefs.edit().putBoolean("cookieblock", !prefs.getBoolean("cookieblock", true)).apply(); buildToolsPanel();
            if (!cur().home) cur().web.reload();
        }));
        toolsCol.addView(shield, cp);
        LinearLayout dl = glassCard();
        dl.addView(tv("Media Downloader", 14, INK, true));
        EditText dlUrl = searchField("Paste file / video URL");
        dlUrl.setBackground(glass(14, 0x66000000, 0x26FFFFFF));
        dlUrl.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.setMargins(0, dp(10), 0, dp(10));
        dl.addView(dlUrl, dlp);
        TextView dlBtn = glassPill("Download", 13, CORAL, true);
        dlBtn.setOnClickListener(v -> {
            String u = dlUrl.getText().toString().trim();
            if (u.isEmpty()) toast("Paste a URL first");
            else download(smartUrl(u), null, null, null, cur());
        });
        dl.addView(dlBtn);
        TextView dlList = glassPill("Downloads list", 13, INK, false);
        dlList.setOnClickListener(v -> gate(this::downloadsDialog));
        LinearLayout.LayoutParams dlp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp2.setMargins(0, dp(8), 0, 0);
        dl.addView(dlList, dlp2);
        toolsCol.addView(dl);
        TextView ai = glassPill("AI Mode", 13, CORAL, true);
        ai.setOnClickListener(v -> aiMode());
        LinearLayout.LayoutParams aip = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aip.setMargins(0, dp(14), 0, 0);
        toolsCol.addView(ai, aip);
    }
    LinearLayout toggleView(String label, boolean on, Runnable action) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(0, dp(11), 0, dp(11));
        row.addView(tv(label, 13, INK, false),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView sw = tv(on ? "●   " : "   ●", 10, Color.WHITE, true); sw.setGravity(Gravity.CENTER);
        sw.setBackground(glass(999, on ? accent() : 0x33FFFFFF, 0));
        row.addView(sw, new LinearLayout.LayoutParams(dp(42), dp(23)));
        row.setOnClickListener(v -> action.run());
        return row;
    }
    void buildSettingsPanel() {
        settingsCol.removeAllViews();
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout back = iconCircle(IconView.BACK, INK, 0x8C222226);
        back.setOnClickListener(v -> switchNav(0));
        head.addView(back, new LinearLayout.LayoutParams(dp(36), dp(36)));
        TextView title = tv("Settings", 22, INK, true); title.setPadding(dp(12), 0, 0, 0);
        head.addView(title);
        settingsCol.addView(head);
        LinearLayout profile = glassCard();
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.setMargins(0, dp(14), 0, dp(12));
        LinearLayout prow = new LinearLayout(this); prow.setOrientation(LinearLayout.HORIZONTAL);
        prow.setGravity(Gravity.CENTER_VERTICAL);
        TextView avatar = tv("G", 16, INK, true); avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(glass(999, 0x26FFFFFF, 0));
        prow.addView(avatar, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout ptext = new LinearLayout(this); ptext.setOrientation(LinearLayout.VERTICAL);
        ptext.setPadding(dp(14), 0, 0, 0);
        ptext.addView(tv("Gyan", 15, INK, true));
        ptext.addView(tv("Sora Browser · Flagship Build", 12, MUTED, false));
        prow.addView(ptext);
        profile.addView(prow);
        settingsCol.addView(profile, cp);
        LinearLayout appear = glassCard();
        appear.addView(tv("APPEARANCE & LIQUID GLASS", 11, MUTED, true));
        appear.addView(tv("Accent Color", 13, INK, false));
        LinearLayout swatches = new LinearLayout(this); swatches.setOrientation(LinearLayout.HORIZONTAL);
        swatches.setPadding(0, dp(10), 0, dp(6));
        int[] accents = {0xFFD97757, 0xFF34D399, 0xFF60A5FA, 0xFFA78BFA, 0xFFF5F4F0};
        for (int a : accents) {
            TextView sw = tv(accent() == a ? "✓" : "", 13, Color.BLACK, true); sw.setGravity(Gravity.CENTER);
            sw.setBackground(glass(999, a, accent() == a ? 0xFFFFFFFF : 0));
            sw.setOnClickListener(v -> { prefs.edit().putInt("accent", a).apply(); buildSettingsPanel(); refresh(); });
            LinearLayout.LayoutParams swp = new LinearLayout.LayoutParams(dp(32), dp(32));
            swp.setMargins(0, 0, dp(10), 0);
            swatches.addView(sw, swp);
        }
        appear.addView(swatches);
        TextView bgBtn = glassPill("Home Background · Choose image", 12, CORAL, true);
        bgBtn.setOnClickListener(v -> wallpaperDialog());
        appear.addView(bgBtn);
        appear.addView(tv("Blur and dim sliders are in the wallpaper picker.", 11, MUTED, false));
        settingsCol.addView(appear);
        LinearLayout privacy = glassCard();
        LinearLayout.LayoutParams pp2 = new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT);
        pp2.setMargins(0, dp(12), 0, dp(12));
        privacy.addView(tv("PRIVACY", 11, MUTED, true));
        privacy.addView(toggleView("Biometric lock (incognito & downloads)", prefs.getBoolean("biolock", false), () -> {
            prefs.edit().putBoolean("biolock", !prefs.getBoolean("biolock", false)).apply(); buildSettingsPanel();
        }));
        privacy.addView(toggleView("Ad blocker", adblockOn(), () -> {
            prefs.edit().putBoolean("adblock", !adblockOn()).apply(); updateShield(); buildSettingsPanel();
        }));
        settingsCol.addView(privacy, pp2);
        TextView more = glassPill("Search engine, history, cache & more", 13, INK, false);
        more.setOnClickListener(v -> settingsDialog());
        settingsCol.addView(more);
    }

    void navAction(int i) { switchNav(i); }
    void goHome() { cur().home = true; if (navTab != 0) switchNav(0); else refresh(); }

    void refresh() {
        Tab t = cur();
        t.lastActive = System.currentTimeMillis();
        if (t.hibernated) wakeTab(t);
        boolean browse = navTab == 0 && !settingsOpen;
        for (Tab x : tabs) if (x.web != null)
            x.web.setVisibility(browse && x == t && !t.home ? View.VISIBLE : View.GONE);
        homeLayout.setVisibility(browse && t.home ? View.VISIBLE : View.GONE);
        webToolbar.setVisibility(browse && !t.home ? View.VISIBLE : View.GONE);
        wallpaper.setVisibility(browse && t.home ? View.VISIBLE : View.GONE);
        dimView.setVisibility(browse && t.home ? View.VISIBLE : View.GONE);
        greetingView.setVisibility(t.incognito ? View.GONE : View.VISIBLE);
        homeModeLabel.setText(t.incognito ? "Incognito" : "");
        homeModeLabel.setVisibility(t.incognito ? View.VISIBLE : View.GONE);
        shieldPill.setText(adblockOn() ? "Sora Shield · Active" : "Sora Shield · Off");
        shieldPill.setTextColor(adblockOn() ? 0xFFB9F5D8 : MUTED);
        centerTitle.setText(browse && !t.home && t.url != null ? hostOf(t.url) : "");
        incognitoBtn.setColor(t.incognito ? CORAL : INK);
        if (!t.home && t.url != null && !urlInput.hasFocus()) urlInput.setText(t.url);
        if (t.home && !urlInput.hasFocus() && navTab == 0) urlInput.setText("");
        tabCountBtn.setText(String.valueOf(tabs.size()));
        composerCard.setBackground(glass(26, t.incognito ? 0xE6101412 : 0xD916211D,
            t.incognito ? 0x47FFFFFF : 0x26FFFFFF));
        composerWrap.setVisibility(browse ? View.VISIBLE : View.GONE);
        if (!browse) plusPop.setVisibility(View.GONE);
        updateShield();
    }
    void updateShield() {
        String eng = prefs.getString("engine", "google");
        String name = eng.equals("ddg") ? "DuckDuckGo" : eng.equals("brave") ? "Brave" : "Google";
        if (engineLabel != null) engineLabel.setText(name + " · Shield");
        if (statusPill != null) statusPill.setText(blockedTotal + " blocked • ~"
            + String.format(Locale.US, "%.1f", savedBytes / 1048576.0) + " MB saved");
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
                + "{display:none!important;height:0!important;min-height:0!important}"
                + (prefs.getBoolean("cookieblock", true)
                    ? "[class*=\"cookie\"],[id*=\"cookie\"],[class*=\"consent\"],[id*=\"consent\"]{display:none!important}" : "")
                + "';"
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
        new AlertDialog.Builder(this).setTitle("Ad-Block Shield")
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
        new AlertDialog.Builder(this).setTitle("AI Mode")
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
        LinearLayout add = tileBase("", "Add");
        add.setOnClickListener(v -> addShortcut());
        shortcutsRow.addView(add);
    }
    LinearLayout tileBase(String letter, String name) { return tileBase(letter, name, null); }
    LinearLayout tileBase(String letter, String name, String url) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL); col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(8), dp(4), dp(8), dp(4));
        FrameLayout c = new FrameLayout(this);
        int[] palette = {0xFFFF4E45, 0xFF1877F2, 0xFF00A651, 0xFFD4D4D8, 0xFF60A5FA, 0xFFA78BFA};
        int bg = palette[Math.abs(name.hashCode()) % palette.length];
        c.setBackground(glass(999, 0xB31A2A24, 0x38FFFFFF));
        if (url == null) {
            IconView plusIcon = icon(IconView.PLUS, INK);
            FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(dp(22), dp(22));
            pl.gravity = Gravity.CENTER; c.addView(plusIcon, pl);
        } else {
            TextView fb = tv(letter, 18, bg, true); fb.setGravity(Gravity.CENTER);
            c.addView(fb, new FrameLayout.LayoutParams(-1, -1));
            ImageView fav = new ImageView(this);
            fav.setScaleType(ImageView.ScaleType.FIT_CENTER);
            FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(dp(30), dp(30));
            fl.gravity = Gravity.CENTER; c.addView(fav, fl);
            loadFavicon(fav, url);
        }
        col.addView(c, new LinearLayout.LayoutParams(dp(54), dp(54)));
        TextView n = tv(name, 12, INK, false); n.setGravity(Gravity.CENTER); n.setMaxLines(1);
        n.setPadding(0, dp(6), 0, 0);
        col.addView(n, new LinearLayout.LayoutParams(dp(70), ViewGroup.LayoutParams.WRAP_CONTENT));
        return col;
    }
    void loadFavicon(ImageView iv, String url) {
        String host = hostOf(url);
        if (host.isEmpty()) return;
        new Thread(() -> {
            try {
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(
                    "https://www.google.com/s2/favicons?domain=" + host + "&sz=128").openConnection();
                conn.setConnectTimeout(6000); conn.setReadTimeout(6000);
                Bitmap bmp = BitmapFactory.decodeStream(conn.getInputStream());
                if (bmp != null) handler.post(() -> iv.setImageBitmap(bmp));
            } catch (Exception ignored) {}
        }).start();
    }
    LinearLayout shortcutTile(String name, String url, boolean custom) {
        String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.US);
        LinearLayout col = tileBase(letter, name, url);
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
        col.setPadding(dp(16), dp(18), dp(16), dp(90));
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(tv("Tabs", 24, INK, true),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView closeAll = glassPill("Close all", 12, 0xFFFF6B6B, true);
        closeAll.setOnClickListener(v -> {
            while (tabs.size() > 1) closeTab(tabs.size() - 1);
            closeTab(0); tabGridScroll.setVisibility(View.GONE); refresh();
        });
        head.addView(closeAll);
        col.addView(head);
        LinearLayout actions = new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(14), 0, dp(8));
        TextView nt = glassPill("+ New Tab", 12, 0xFF0C0C0E, true); nt.setBackground(glass(999, 0xFFF5F4F0, 0));
        nt.setOnClickListener(v -> { tabGridScroll.setVisibility(View.GONE); newTab(false); });
        TextView ni = glassPill("Incognito", 12, INK, true);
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
            card.setBackground(glass(22, 0x8F1A1A1E, i == active ? accent() : 0x26FFFFFF));
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout top = new LinearLayout(this); top.setOrientation(LinearLayout.HORIZONTAL);
            top.addView(tv(t.incognito ? "Private" : "Tab", 11, GREEN, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView x = tv("×", 18, MUTED, true); x.setPadding(dp(10), 0, dp(2), 0);
            x.setOnClickListener(v -> { closeTab(idx); showTabs(); });
            top.addView(x);
            card.addView(top);
            if (t.thumb != null) {
                ImageView iv = new ImageView(this); iv.setImageBitmap(t.thumb);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                card.addView(iv, new LinearLayout.LayoutParams(-1, dp(90)));
            }
            if (t.hibernated) card.addView(tv("Hibernated — tap to wake", 12, MUTED, false));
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
            toast(exists ? "Bookmark removed" : "Bookmarked");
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
        String[] items = {"New tab", "New incognito tab", "AI Mode",
            (t.url != null && isBookmarked(t.url) ? "Remove bookmark" : "Bookmark this page"),
            "Bookmarks", "History", "Downloads", "Find in page",
            (prefs.getBoolean("desktop", false) ? "✓ " : "") + "Desktop site",
            (prefs.getBoolean("forcedark", false) ? "✓ " : "") + "Force dark mode",
            "Wallpaper & blur", "Settings", "Share page", "Reload",
            "Reader mode (OLED)",
            (bgAudio ? "✓ " : "") + "Background audio"};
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
                case 11: openSettings(); break;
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
                .setMessage("Fast, lightweight browser by Gyan.\n\nReal network ad-blocker, multi-tab, incognito, downloads, AI Mode (web AI chat), bookmarks and history.\n\nVersion 2.0.0")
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
            // No custom wallpaper: cosmic-eye glow background shows through
            wallpaper.setImageBitmap(null);
        }
        int blur = prefs.getInt("blur", 0);
        if (Build.VERSION.SDK_INT >= 31 && blur > 0)
            wallpaper.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(blur, blur, android.graphics.Shader.TileMode.CLAMP));
        else if (Build.VERSION.SDK_INT >= 31) wallpaper.setRenderEffect(null);
        dimView.setAlpha(prefs.getInt("dim", 35) / 100f);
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
        if (plusPop.getVisibility() == View.VISIBLE) { plusPop.setVisibility(View.GONE); return; }
        if (drawer.getVisibility() == View.VISIBLE) { drawer.setVisibility(View.GONE); return; }
        if (historyOverlay.getVisibility() == View.VISIBLE) { historyOverlay.setVisibility(View.GONE); return; }
        if (settingsOpen || navTab != 0) { switchNav(0); return; }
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
                TextView close = pillBtn("Close reader", 0xFF141B24, INK);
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

    // Premium stroke vector icons, drawn natively (no glyphs/emoji)
    static class IconView extends View {
        static final int MENU=1, SEARCH=2, GHOST=3, PLUS=4, MIC=5, WAVE=6, COMPASS=7,
            BOOKMARK=8, TOOLS=9, TABS=10, SHIELD=11, STARBURST=12, QR=13, IMAGE=14,
            DOWNLOAD=15, GRID=16, MORE=17, GEAR=18, CLOSE=19, BACK=20, STAR=21, SPARK=22;
        int kind, color; final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        IconView(Context c, int kind, int color) {
            super(c); this.kind = kind; this.color = color;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND); paint.setStrokeJoin(Paint.Join.ROUND);
        }
        void setColor(int c) { color = c; invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), u = Math.min(w, h) / 24f;
            paint.setColor(color); paint.setStrokeWidth(1.9f * u);
            Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            fill.setColor(color); fill.setStyle(Paint.Style.FILL);
            Path p = new Path();
            switch (kind) {
                case MENU:
                    cv.drawLine(4*u, 9*u, 20*u, 9*u, paint);
                    cv.drawLine(4*u, 15*u, 15*u, 15*u, paint); break;
                case SEARCH:
                    cv.drawCircle(10.5f*u, 10.5f*u, 6.5f*u, paint);
                    cv.drawLine(15.5f*u, 15.5f*u, 20.5f*u, 20.5f*u, paint); break;
                case GHOST:
                    p.moveTo(6*u, 20*u); p.lineTo(6*u, 11*u);
                    p.cubicTo(6*u, 6*u, 9*u, 3.5f*u, 12*u, 3.5f*u);
                    p.cubicTo(15*u, 3.5f*u, 18*u, 6*u, 18*u, 11*u);
                    p.lineTo(18*u, 20*u); p.lineTo(15*u, 17.5f*u); p.lineTo(12*u, 20*u);
                    p.lineTo(9*u, 17.5f*u); p.close();
                    cv.drawPath(p, paint);
                    cv.drawCircle(9.8f*u, 11*u, 1.1f*u, fill);
                    cv.drawCircle(14.2f*u, 11*u, 1.1f*u, fill); break;
                case PLUS:
                    cv.drawLine(12*u, 5*u, 12*u, 19*u, paint);
                    cv.drawLine(5*u, 12*u, 19*u, 12*u, paint); break;
                case MIC:
                    cv.drawRoundRect(new RectF(9*u, 3*u, 15*u, 14*u), 3*u, 3*u, paint);
                    p.moveTo(5.5f*u, 11*u); p.cubicTo(5.5f*u, 16*u, 8.5f*u, 18*u, 12*u, 18*u);
                    p.cubicTo(15.5f*u, 18*u, 18.5f*u, 16*u, 18.5f*u, 11*u);
                    cv.drawPath(p, paint);
                    cv.drawLine(12*u, 18*u, 12*u, 21*u, paint); break;
                case WAVE: {
                    float[] hs = {6, 11, 16, 11, 6};
                    for (int i = 0; i < 5; i++) {
                        float x = (5 + i * 3.5f) * u;
                        cv.drawLine(x, (12 - hs[i]/2f)*u, x, (12 + hs[i]/2f)*u, paint);
                    } break; }
                case COMPASS:
                    cv.drawCircle(12*u, 12*u, 9*u, paint);
                    p.moveTo(15.5f*u, 8.5f*u); p.lineTo(13.2f*u, 13.2f*u);
                    p.lineTo(8.5f*u, 15.5f*u); p.lineTo(10.8f*u, 10.8f*u); p.close();
                    cv.drawPath(p, fill); break;
                case BOOKMARK:
                    p.moveTo(7*u, 4*u); p.lineTo(17*u, 4*u); p.lineTo(17*u, 20*u);
                    p.lineTo(12*u, 16*u); p.lineTo(7*u, 20*u); p.close();
                    cv.drawPath(p, paint); break;
                case TOOLS:
                    cv.drawRoundRect(new RectF(4*u, 4*u, 20*u, 20*u), 5*u, 5*u, paint);
                    cv.drawLine(9*u, 9*u, 15*u, 15*u, paint);
                    cv.drawLine(15*u, 9*u, 9*u, 15*u, paint);
                    cv.drawCircle(12*u, 12*u, 1.2f*u, fill); break;
                case TABS:
                    cv.drawRoundRect(new RectF(8*u, 8*u, 20*u, 20*u), 3*u, 3*u, paint);
                    p.moveTo(16*u, 8*u); p.lineTo(16*u, 6.5f*u);
                    p.cubicTo(16*u, 5*u, 15*u, 4*u, 13.5f*u, 4*u);
                    p.lineTo(6.5f*u, 4*u); p.cubicTo(5*u, 4*u, 4*u, 5*u, 4*u, 6.5f*u);
                    p.lineTo(4*u, 13.5f*u); p.cubicTo(4*u, 15*u, 5*u, 16*u, 6.5f*u, 16*u);
                    p.lineTo(8*u, 16*u);
                    cv.drawPath(p, paint); break;
                case SHIELD:
                    p.moveTo(12*u, 3*u); p.lineTo(19*u, 5.5f*u); p.lineTo(19*u, 11*u);
                    p.cubicTo(19*u, 16.5f*u, 16*u, 19.5f*u, 12*u, 21*u);
                    p.cubicTo(8*u, 19.5f*u, 5*u, 16.5f*u, 5*u, 11*u);
                    p.lineTo(5*u, 5.5f*u); p.close();
                    cv.drawPath(p, paint);
                    p.reset(); p.moveTo(9*u, 11.5f*u); p.lineTo(11.2f*u, 13.7f*u); p.lineTo(15.2f*u, 9.3f*u);
                    cv.drawPath(p, paint); break;
                case STARBURST: {
                    paint.setStrokeWidth(2.6f * u);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        cv.drawLine(12*u, 12*u,
                            (float)(12 + 9 * Math.cos(a))*u, (float)(12 + 9 * Math.sin(a))*u, paint);
                    } break; }
                case QR:
                    cv.drawRoundRect(new RectF(4*u, 4*u, 10*u, 10*u), 1.5f*u, 1.5f*u, paint);
                    cv.drawRoundRect(new RectF(14*u, 4*u, 20*u, 10*u), 1.5f*u, 1.5f*u, paint);
                    cv.drawRoundRect(new RectF(4*u, 14*u, 10*u, 20*u), 1.5f*u, 1.5f*u, paint);
                    cv.drawCircle(7*u, 7*u, 1.3f*u, fill);
                    cv.drawCircle(17*u, 7*u, 1.3f*u, fill);
                    cv.drawCircle(7*u, 17*u, 1.3f*u, fill);
                    cv.drawLine(14*u, 14*u, 20*u, 14*u, paint);
                    cv.drawLine(17*u, 14*u, 17*u, 20*u, paint);
                    cv.drawLine(14*u, 20*u, 20*u, 20*u, paint); break;
                case IMAGE:
                    cv.drawRoundRect(new RectF(3.5f*u, 5*u, 20.5f*u, 19*u), 3*u, 3*u, paint);
                    cv.drawCircle(8.5f*u, 10*u, 1.6f*u, fill);
                    p.moveTo(4*u, 17*u); p.lineTo(10*u, 12*u); p.lineTo(14*u, 15.5f*u);
                    p.lineTo(17*u, 13*u); p.lineTo(20*u, 16*u);
                    cv.drawPath(p, paint); break;
                case DOWNLOAD:
                    cv.drawLine(12*u, 4*u, 12*u, 15*u, paint);
                    p.moveTo(7*u, 11*u); p.lineTo(12*u, 16*u); p.lineTo(17*u, 11*u);
                    cv.drawPath(p, paint);
                    cv.drawLine(5*u, 20*u, 19*u, 20*u, paint); break;
                case GRID:
                    cv.drawRoundRect(new RectF(4*u, 4*u, 10.5f*u, 10.5f*u), 2*u, 2*u, paint);
                    cv.drawRoundRect(new RectF(13.5f*u, 4*u, 20*u, 10.5f*u), 2*u, 2*u, paint);
                    cv.drawRoundRect(new RectF(4*u, 13.5f*u, 10.5f*u, 20*u), 2*u, 2*u, paint);
                    cv.drawRoundRect(new RectF(13.5f*u, 13.5f*u, 20*u, 20*u), 2*u, 2*u, paint); break;
                case MORE:
                    cv.drawCircle(5*u, 12*u, 1.6f*u, fill);
                    cv.drawCircle(12*u, 12*u, 1.6f*u, fill);
                    cv.drawCircle(19*u, 12*u, 1.6f*u, fill); break;
                case GEAR: {
                    cv.drawCircle(12*u, 12*u, 3.2f*u, paint);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        cv.drawLine((float)(12 + 5.6*Math.cos(a))*u, (float)(12 + 5.6*Math.sin(a))*u,
                            (float)(12 + 8.4*Math.cos(a))*u, (float)(12 + 8.4*Math.sin(a))*u, paint);
                    } break; }
                case CLOSE:
                    cv.drawLine(6*u, 6*u, 18*u, 18*u, paint);
                    cv.drawLine(18*u, 6*u, 6*u, 18*u, paint); break;
                case BACK:
                    p.moveTo(15*u, 5*u); p.lineTo(8*u, 12*u); p.lineTo(15*u, 19*u);
                    cv.drawPath(p, paint); break;
                case STAR: {
                    for (int i = 0; i < 10; i++) {
                        double a = -Math.PI/2 + i * Math.PI/5;
                        float r = (i % 2 == 0 ? 9f : 3.8f) * u;
                        float x = 12*u + (float)(r * Math.cos(a));
                        float y = 12*u + (float)(r * Math.sin(a));
                        if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
                    }
                    p.close(); cv.drawPath(p, paint); break; }
                case SPARK:
                    p.moveTo(12*u, 3*u); p.cubicTo(13*u, 8*u, 16*u, 11*u, 21*u, 12*u);
                    p.cubicTo(16*u, 13*u, 13*u, 16*u, 12*u, 21*u);
                    p.cubicTo(11*u, 16*u, 8*u, 13*u, 3*u, 12*u);
                    p.cubicTo(8*u, 11*u, 11*u, 8*u, 12*u, 3*u);
                    cv.drawPath(p, fill); break;
            }
        }
    }

    // Default vibrant cosmic-eye background from the preview (emerald glow + iris + stars)
    static class CosmicView extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        CosmicView(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) return;
            paint.setShader(new RadialGradient(w*0.5f, h*0.44f, h*0.68f,
                new int[]{0xFF14402F, 0xFF0B2420, 0xFF081014, 0xFF040507},
                new float[]{0f, 0.35f, 0.75f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h, paint);
            float cx = w*0.5f, cy = h*0.40f, irisR = Math.min(w, h)*0.34f;
            paint.setShader(new RadialGradient(cx, cy, irisR,
                new int[]{0xE6DCFFE1, 0xC74ADE80, 0x7A10B981, 0x40064E3B, 0x00000000},
                new float[]{0f, 0.25f, 0.55f, 0.82f, 1f}, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, irisR, paint);
            paint.setShader(new RadialGradient(cx-irisR*0.25f, cy-irisR*0.1f, irisR*0.78f,
                new int[]{0x85D9F99D, 0x2E34D399, 0x00000000},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, irisR*0.78f, paint);
            paint.setShader(null);
            // sparkles (fixed pseudo-random positions)
            java.util.Random rnd = new java.util.Random(42);
            for (int i = 0; i < 46; i++) {
                float x = rnd.nextFloat()*w, y = rnd.nextFloat()*h;
                float r = 0.8f + rnd.nextFloat()*2.0f;
                paint.setColor(Color.argb(70 + rnd.nextInt(150), 210, 255, 230));
                cv.drawCircle(x, y, r, paint);
            }
        }
    }

}
