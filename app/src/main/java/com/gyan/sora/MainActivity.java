package com.gyan.sora;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.app.PictureInPictureParams;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.speech.RecognizerIntent;
import android.util.Base64;
import android.util.Rational;
import android.view.ActionMode;
import android.view.HapticFeedbackConstants;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Sora Browser hybrid activity.
 *
 * Native multi-tab WebViews live in {@link #pageBox} underneath a transparent
 * full-screen UI WebView (assets/ui/index.html). The HTML UI talks to native
 * through window.SoraAndroid.postMessage(action, json) and native talks back
 * through nativeSync / nativeToast / nativeProgress / nativeKeyboard /
 * nativeAi / nativeReader. Touches in the page area are routed around the UI
 * WebView straight to the active page WebView (see dispatchTouchEvent).
 */
public class MainActivity extends Activity {
    static MainActivity instance;

    static final String DESKTOP_UA =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36";
    static final String AI_KEY_ALIAS = "sora_ai_key";
    static final int REQ_VOICE = 42, REQ_FILE = 44, REQ_PERM = 45, REQ_QR = 46, REQ_BG_VIDEO = 47;

    /** Ad hosts, reused from the previous native build. Suffix-matched. */
    static final HashSet<String> AD_HOSTS = new HashSet<>(Arrays.asList("doubleclick.net","googlesyndication.com","googleadservices.com","adservice.google.com","ads.google.com",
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

    /** Tracker/analytics hosts blocked when the tracker toggle is on. */
    static final HashSet<String> TRACKER_HOSTS = new HashSet<>(Arrays.asList(
        "google-analytics.com", "googletagmanager.com", "analytics.google.com",
        "connect.facebook.net", "analytics.twitter.com", "bat.bing.com",
        "hotjar.com", "fullstory.com", "mixpanel.com", "segment.io", "segment.com",
        "amplitude.com", "heap.io", "scorecardresearch.com", "quantserve.com",
        "bluekai.com", "demdex.net", "krxd.net", "lotame.com", "moatads.com",
        "chartbeat.com", "parsely.com", "newrelic.com", "nr-data.net",
        "sentry.io", "bugsnag.com", "logrocket.com", "clarity.ms",
        "mouseflow.com", "crazyegg.com", "inspectlet.com", "onesignal.com",
        "pushwoosh.com", "branch.io", "appsflyer.com", "adjust.com",
        "kochava.com", "singular.net", "tenjin.io"));

    static class Tab {
        final long id;
        WebView web;
        String title = "Sora Start";
        String url = null;
        String sniffed = "";
        boolean incognito;
        boolean home = true;
        boolean hibernated = false;
        long lastActive = System.currentTimeMillis();
        Bundle state;
        Tab(long id, boolean incognito) { this.id = id; this.incognito = incognito; }
    }

    /** Page WebView with Sora actions added to the text-selection menu. */
    class PageWebView extends WebView {
        PageWebView() { super(MainActivity.this); }
        @Override public ActionMode startActionMode(ActionMode.Callback cb) {
            return super.startActionMode(wrapActionMode(cb));
        }
        @Override public ActionMode startActionMode(ActionMode.Callback cb, int type) {
            return super.startActionMode(wrapActionMode(cb), type);
        }
        ActionMode.Callback wrapActionMode(final ActionMode.Callback cb) {
            return new ActionMode.Callback() {
                @Override public boolean onCreateActionMode(ActionMode mode, Menu menu) {
                    boolean r = cb.onCreateActionMode(mode, menu);
                    menu.add(0, 0x5101, 0, "Ask Sora");
                    menu.add(0, 0x5102, 1, "Translate");
                    return r;
                }
                @Override public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
                    return cb.onPrepareActionMode(mode, menu);
                }
                @Override public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                    if (item.getItemId() == 0x5101 || item.getItemId() == 0x5102) {
                        final boolean translate = item.getItemId() == 0x5102;
                        mode.finish();
                        selectionAsk(translate);
                        return true;
                    }
                    return cb.onActionItemClicked(mode, item);
                }
                @Override public void onDestroyActionMode(ActionMode mode) {
                    cb.onDestroyActionMode(mode);
                }
            };
        }
    }

    SharedPreferences prefs;
    final Handler handler = new Handler(Looper.getMainLooper());
    FrameLayout root, pageBox, fullBox;
    WebView uiWeb;
    View customView;
    WebChromeClient.CustomViewCallback customCb;
    ValueCallback<Uri[]> fileCb;
    PermissionRequest pendingPerm;

    final List<Tab> tabs = new ArrayList<>();
    int active = 0;
    long nextTabId = 1;
    long blockedTotal = 0;

    boolean uiReady = false;
    boolean uiOverlay = false;
    boolean uiPage = false;
    int navTab = 0;
    String screen = "home";
    int statusInset = 0, navInset = 0, imePx = 0, lastKbDp = -1;
    boolean routingToPage = false;
    boolean syncQueued = false;

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    Tab cur() { return tabs.get(active); }
    boolean adblockOn() { return prefs.getBoolean("adblock", true); }
    boolean trackerOn() { return prefs.getBoolean("tracker", true); }
    boolean cookieBlockOn() { return prefs.getBoolean("cookieBlock", true); }
    boolean forceDarkOn() { return prefs.getBoolean("forceDark", true); }
    boolean desktopOn() { return prefs.getBoolean("desktop", false); }
    boolean bgAudioOn() { return prefs.getBoolean("bgAudio", false); }
    String engineLabel() { return prefs.getString("engineLabel", "Sora AI ✦"); }

    void haptic() {
        if (root != null) root.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
    }

    String hostOf(String url) {
        try {
            String h = Uri.parse(url == null ? "" : url).getHost();
            return h == null ? "" : h.toLowerCase(Locale.US);
        } catch (Exception e) { return ""; }
    }

    static boolean hostMatches(HashSet<String> set, String host) {
        if (host == null || host.isEmpty()) return false;
        String h = host.toLowerCase(Locale.US);
        while (true) {
            if (set.contains(h)) return true;
            int i = h.indexOf('.');
            if (i < 0) return false;
            h = h.substring(i + 1);
        }
    }
    static boolean isAdHost(String host) { return hostMatches(AD_HOSTS, host); }
    static boolean isTrackerHost(String host) { return hostMatches(TRACKER_HOSTS, host); }

    HashSet<String> whitelist() {
        HashSet<String> s = new HashSet<>();
        for (String x : prefs.getString("whitelist", "").split(","))
            if (!x.isEmpty()) s.add(x);
        return s;
    }

    String spaceOf(Tab t) {
        String h = hostOf(t.url);
        if (h.contains("youtube") || h.contains("youtu.be")) return "Entertainment";
        if (h.contains("github") || h.contains("developer")) return "Dev";
        return "Dev";
    }

    // ------------------------------------------------------------------ setup

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        instance = this;
        prefs = getSharedPreferences("sora", MODE_PRIVATE);
        blockedTotal = prefs.getLong("blocked", 0);
        seedDefaults();

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        pageBox = new FrameLayout(this);
        pageBox.setBackgroundColor(Color.BLACK);
        root.addView(pageBox, new FrameLayout.LayoutParams(-1, -1));

        uiWeb = new WebView(this);
        uiWeb.setBackgroundColor(Color.TRANSPARENT);
        uiWeb.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        uiWeb.setOverScrollMode(View.OVER_SCROLL_NEVER);
        uiWeb.setVerticalScrollBarEnabled(false);
        uiWeb.setHorizontalScrollBarEnabled(false);
        WebSettings us = uiWeb.getSettings();
        us.setJavaScriptEnabled(true);
        us.setDomStorageEnabled(true);
        us.setMediaPlaybackRequiresUserGesture(false);
        us.setAllowFileAccess(true);
        us.setAllowContentAccess(true);
        us.setAllowFileAccessFromFileURLs(true);
        us.setAllowUniversalAccessFromFileURLs(true);
        us.setCacheMode(WebSettings.LOAD_DEFAULT);
        us.setSupportZoom(false);
        us.setBuiltInZoomControls(false);
        us.setLoadWithOverviewMode(true);
        us.setUseWideViewPort(true);
        uiWeb.addJavascriptInterface(new Bridge(), "SoraAndroid");
        uiWeb.setWebViewClient(new WebViewClient());
        uiWeb.setWebChromeClient(new WebChromeClient());
        root.addView(uiWeb, new FrameLayout.LayoutParams(-1, -1));

        fullBox = new FrameLayout(this);
        fullBox.setBackgroundColor(Color.BLACK);
        fullBox.setVisibility(View.GONE);
        root.addView(fullBox, new FrameLayout.LayoutParams(-1, -1));

        setContentView(root);
        if (Build.VERSION.SDK_INT < 30) {
            root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom, ime;
            if (Build.VERSION.SDK_INT >= 30) {
                top = insets.getInsets(WindowInsets.Type.systemBars()).top;
                bottom = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
                ime = insets.getInsets(WindowInsets.Type.ime()).bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                android.graphics.Rect frame = new android.graphics.Rect();
                root.getWindowVisibleDisplayFrame(frame);
                ime = Math.max(0, root.getHeight() - frame.bottom - bottom);
            }
            statusInset = top;
            navInset = bottom;
            imePx = ime;
            layoutPageBox();
            int kbDp = Math.round(ime / getResources().getDisplayMetrics().density);
            if (kbDp != lastKbDp) {
                lastKbDp = kbDp;
                if (uiReady) evalUi("window.nativeKeyboard && nativeKeyboard(" + kbDp + ")");
            }
            return insets;
        });
        layoutPageBox();

        Tab first = createTab(false);
        active = tabs.indexOf(first);
        refreshTabVisibility();

        uiWeb.loadUrl("file:///android_asset/ui/index.html");

        if (bgAudioOn()) startMediaService();
        scheduleHibernation();
        scheduleDownloadPoll();

        String intentUrl = intentUrl(getIntent());
        if (intentUrl != null) loadIn(cur(), intentUrl);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String url = intentUrl(intent);
        if (url != null && !tabs.isEmpty()) {
            Tab t = createTab(false);
            active = tabs.indexOf(t);
            navTab = 0; screen = "webpage";
            loadIn(t, url);
        }
    }

    String intentUrl(Intent intent) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())) return null;
        Uri d = intent.getData();
        if (d == null) return null;
        String s = d.toString();
        return (s.startsWith("http://") || s.startsWith("https://")) ? s : null;
    }

    void seedDefaults() {
        SharedPreferences.Editor e = prefs.edit();
        boolean changed = false;
        if (!prefs.contains("bookmarkFolders")) {
            e.putString("bookmarkFolders",
                "[{\"id\":1,\"name\":\"Daily Dev\",\"items\":[\"github.com\",\"developer.mozilla.org\"]},"
                + "{\"id\":2,\"name\":\"Watch Later\",\"items\":[\"youtube.com\",\"google.com\"]}]");
            changed = true;
        }
        if (!prefs.contains("speedDial")) {
            e.putString("speedDial",
                "[{\"name\":\"YouTube\",\"url\":\"https://youtube.com\",\"icon\":\"▶\",\"color\":\"#F87171\"},"
                + "{\"name\":\"GitHub\",\"url\":\"https://github.com\",\"icon\":\"⌘\",\"color\":\"#F5F4F0\"},"
                + "{\"name\":\"Google\",\"url\":\"https://google.com\",\"icon\":\"G\",\"color\":\"#60A5FA\"},"
                + "{\"name\":\"Wikipedia\",\"url\":\"https://wikipedia.org\",\"icon\":\"W\",\"color\":\"#D4D4D8\"}]");
            changed = true;
        }
        if (changed) e.apply();
    }

    /** Page area sits between the UI top bar and the dock zone. */
    void layoutPageBox() {
        if (pageBox == null) return;
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -1);
        lp.setMargins(0, statusInset + dp(60), 0, navInset + dp(68));
        pageBox.setLayoutParams(lp);
    }

    boolean pageVisible() {
        return !tabs.isEmpty() && !cur().home && navTab == 0
            && !"settings".equals(screen) && customView == null;
    }

    void refreshTabVisibility() {
        for (int i = 0; i < tabs.size(); i++) {
            Tab t = tabs.get(i);
            if (t.web != null)
                t.web.setVisibility(i == active ? View.VISIBLE : View.GONE);
        }
        if (pageBox != null)
            pageBox.setVisibility(pageVisible() ? View.VISIBLE : View.GONE);
    }

    /**
     * Route touches in the page area directly to the active page WebView,
     * bypassing the transparent UI WebView on top. The toolbar / composer /
     * dock zone at the bottom (232dp + nav inset) and any open UI overlay
     * keep their touches. A gesture that starts on the page stays routed to
     * the page until it ends, so scrolling never drops mid-swipe.
     */
    @Override public boolean dispatchTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            routingToPage = false;
            if (pageVisible() && !uiOverlay && cur().web != null) {
                float y = ev.getY();
                int top = statusInset + dp(60);
                int bottom = root.getHeight() - navInset - dp(232);
                if (imePx > 0) bottom = Math.min(bottom, root.getHeight() - imePx - dp(140));
                if (y > top && y < bottom) routingToPage = true;
            }
        }
        if (routingToPage && !tabs.isEmpty() && cur().web != null) {
            MotionEvent copy = MotionEvent.obtain(ev);
            copy.offsetLocation(-pageBox.getLeft(), -pageBox.getTop());
            boolean handled = cur().web.dispatchTouchEvent(copy);
            copy.recycle();
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)
                routingToPage = false;
            return handled;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)
            routingToPage = false;
        return super.dispatchTouchEvent(ev);
    }

    // ------------------------------------------------------------ UI bridge

    class Bridge {
        @JavascriptInterface
        public void postMessage(String action, String json) {
            final JSONObject payload;
            JSONObject parsed;
            try { parsed = new JSONObject(json == null ? "{}" : json); }
            catch (Exception e) { parsed = new JSONObject(); }
            payload = parsed;
            runOnUiThread(() -> handleAction(action, payload));
        }
    }

    void evalUi(String js) {
        if (uiWeb != null) uiWeb.evaluateJavascript(js, null);
    }

    void uiToast(String msg) {
        if (uiReady) evalUi("window.nativeToast && nativeToast(" + JSONObject.quote(msg) + ")");
        else Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    void uiProgress(int p) {
        if (uiReady) evalUi("window.nativeProgress && nativeProgress(" + p + ")");
    }

    void uiAi(String title, String text) {
        if (uiReady) evalUi("window.nativeAi && nativeAi("
            + JSONObject.quote(title) + "," + JSONObject.quote(text) + ")");
        else new AlertDialog.Builder(this).setTitle(title).setMessage(text)
            .setPositiveButton("OK", null).show();
    }

    void uiReader(String title, String text) {
        if (uiReady) evalUi("window.nativeReader && nativeReader("
            + JSONObject.quote(title) + "," + JSONObject.quote(text) + ")");
    }

    static boolean boolVal(JSONObject p, String key, boolean def) {
        Object v = p.opt(key);
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof String) return Boolean.parseBoolean((String) v);
        return def;
    }

    void handleAction(String action, JSONObject p) {
        if (action == null || tabs.isEmpty()) return;
        switch (action) {
            case "ready":
                uiReady = true;
                if (lastKbDp > 0)
                    evalUi("window.nativeKeyboard && nativeKeyboard(" + lastKbDp + ")");
                sync();
                break;
            case "uiState": {
                boolean overlay = boolVal(p, "overlay", false);
                int newNav = p.optInt("navTab", navTab);
                if (overlay && !uiOverlay) haptic();
                if (newNav != navTab) haptic();
                uiOverlay = overlay;
                uiPage = boolVal(p, "page", false);
                navTab = newNav;
                screen = p.optString("screen", screen);
                refreshTabVisibility();
                break;
            }
            case "loadUrl": loadUrlAction(p); break;
            case "newTab": {
                haptic();
                boolean inc = boolVal(p, "incognito", false);
                if (inc && !cur().incognito) gateIncognito(() -> openNewTab(true));
                else openNewTab(inc);
                break;
            }
            case "switchTab": {
                haptic();
                Tab t = tabById(p.optLong("id", -1));
                if (t != null) switchTo(t);
                break;
            }
            case "closeTab": {
                haptic();
                Tab t = tabById(p.optLong("id", -1));
                if (t != null) closeTab(t);
                break;
            }
            case "toggleIncognito":
                haptic();
                toggleIncognito();
                break;
            case "qr": qrScan(); break;
            case "voice": voiceSearch(); break;
            case "spark": spark(); break;
            case "askPage": askPage(); break;
            case "reader": reader(); break;
            case "find": {
                String q = p.optString("q", "");
                if (cur().web != null && !q.isEmpty()) cur().web.findAllAsync(q);
                break;
            }
            case "findNext": if (cur().web != null) cur().web.findNext(true); break;
            case "findPrev": if (cur().web != null) cur().web.findNext(false); break;
            case "findClear": if (cur().web != null) cur().web.clearMatches(); break;
            case "bookmark": haptic(); toggleBookmark(); break;
            case "reload":
                if (!cur().home && cur().web != null) cur().web.reload();
                break;
            case "goHome":
                haptic();
                cur().home = true;
                navTab = 0; screen = "home";
                refreshTabVisibility();
                sync();
                break;
            case "downloadSniffed":
                if (cur().sniffed == null || cur().sniffed.isEmpty())
                    uiToast("No video found on this page yet — play the video first");
                else enqueueDownload(cur().sniffed, "Video", null, null, null, cur());
                break;
            case "download": {
                String url = p.optString("url", "").trim();
                if (!url.startsWith("http://") && !url.startsWith("https://"))
                    uiToast("Paste a direct media URL first");
                else enqueueDownload(url, p.optString("quality", ""), null, null, null, cur());
                break;
            }
            case "pip": enterPip(); break;
            case "pipClose": mediaControl("pause"); break;
            case "mediaControl": mediaControl(p.optString("action", "pause")); break;
            case "swipeTab": {
                haptic();
                int dir = p.optInt("dir", 1) < 0 ? -1 : 1;
                if (tabs.size() > 1) {
                    active = (active + dir + tabs.size()) % tabs.size();
                    Tab t = cur();
                    t.lastActive = System.currentTimeMillis();
                    if (t.hibernated || t.web == null) wakeTab(t);
                    navTab = 0; screen = t.home ? "home" : "webpage";
                    refreshTabVisibility();
                    uiToast("Tab " + (active + 1) + "/" + tabs.size());
                    sync();
                }
                break;
            }
            case "setting": applySetting(p); break;
            case "bgAudio": setBgAudio(boolVal(p, "value", false)); break;
            case "addSpeedDial": addSpeedDial(p.optString("name", ""), p.optString("url", "")); break;
            case "addFolder": addFolder(p.optString("name", "")); break;
            case "pickBgVideo": pickBgVideo(); break;
            case "saveAiKey": saveAiKey(p.optString("key", "")); break;
            case "clearAiKey":
                prefs.edit().remove("aiKeyEnc").remove("aiKeyIv").apply();
                uiToast("AI key removed");
                sync();
                break;
            case "clearData": clearData(); break;
            default: break;
        }
    }

    void loadUrlAction(JSONObject p) {
        String input = p.optString("input", "").trim();
        String url = p.optString("url", "").trim();
        String query = p.optString("query", "").trim();
        String engine = p.optString("engine", engineLabel());
        boolean inc = boolVal(p, "incognito", cur().incognito);
        Runnable go = () -> {
            navTab = 0; screen = "webpage";
            if (!query.isEmpty()) {
                loadIn(cur(), searchUrl(query, engine));
                if (engine != null && engine.startsWith("Sora AI")) aiAnswer(query);
            } else if (!url.isEmpty() && !url.contains("sora.search")) {
                loadIn(cur(), url.startsWith("http") ? url : "https://" + url);
            } else if (!input.isEmpty()) {
                submitInput(input, engine);
            }
        };
        if (inc && !cur().incognito) {
            gateIncognito(() -> { openNewTab(true); go.run(); });
        } else {
            go.run();
        }
    }

    void submitInput(String input, String engine) {
        String q = input.trim();
        if (q.isEmpty()) return;
        navTab = 0; screen = "webpage";
        if (looksLikeUrl(q)) {
            loadIn(cur(), q.startsWith("http") ? q : "https://" + q);
        } else {
            loadIn(cur(), searchUrl(q, engine));
            if (engine != null && engine.startsWith("Sora AI")) aiAnswer(q);
        }
    }

    boolean looksLikeUrl(String q) {
        return !q.contains(" ") && q.contains(".") && !q.endsWith(".")
            && q.matches("[A-Za-z0-9\\-._~:/?#\\[\\]@!$&'()*+,;=%]+");
    }

    String searchUrl(String query, String engine) {
        String e;
        try { e = URLEncoder.encode(query, "UTF-8"); }
        catch (Exception ex) { e = query; }
        if (engine != null && engine.contains("DuckDuckGo"))
            return "https://duckduckgo.com/?q=" + e;
        if (engine != null && engine.contains("Brave"))
            return "https://search.brave.com/search?q=" + e;
        return "https://www.google.com/search?q=" + e;
    }

    String smartUrl(String q) {
        q = q.trim();
        if (q.startsWith("http://") || q.startsWith("https://")) return q;
        if (looksLikeUrl(q)) return "https://" + q;
        return searchUrl(q, engineLabel());
    }

    void applySetting(JSONObject p) {
        String key = p.optString("key", "");
        SharedPreferences.Editor e = prefs.edit();
        boolean syncAfter = true;
        switch (key) {
            case "adblock": e.putBoolean("adblock", boolVal(p, "value", true)); break;
            case "tracker": e.putBoolean("tracker", boolVal(p, "value", true)); break;
            case "cookieBlock": e.putBoolean("cookieBlock", boolVal(p, "value", true)); break;
            case "nano": e.putBoolean("nano", boolVal(p, "value", true)); break;
            case "incognitoLock":
                e.putBoolean("incognitoLock", boolVal(p, "value", false));
                break;
            case "forceDark": {
                boolean on = boolVal(p, "value", true);
                e.putBoolean("forceDark", on);
                e.apply();
                for (Tab t : tabs) if (t.web != null) applyForceDark(t.web);
                if (!cur().home && cur().web != null) cur().web.reload();
                sync();
                return;
            }
            case "desktop": {
                boolean on = boolVal(p, "value", false);
                e.putBoolean("desktop", on);
                e.apply();
                for (Tab t : tabs)
                    if (t.web != null)
                        t.web.getSettings().setUserAgentString(on ? DESKTOP_UA : null);
                if (!cur().home && cur().web != null) cur().web.reload();
                uiToast("Desktop site " + (on ? "on" : "off"));
                sync();
                return;
            }
            case "engine": {
                String label = p.optString("value", "Sora AI ✦");
                e.putString("engineLabel", label);
                break;
            }
            case "accent":
                e.putString("accentHex", p.optString("value", "#E07A5F"));
                if (p.has("glow")) e.putString("accentGlow", p.optString("glow", ""));
                syncAfter = false; // JS already applied it; avoid slider/render churn
                break;
            case "videoBlur":
                e.putFloat("videoBlur", (float) p.optDouble("value", 10));
                syncAfter = false;
                break;
            case "videoDim":
                e.putFloat("videoDim", (float) p.optDouble("value", 0.42));
                syncAfter = false;
                break;
            case "glassIntensity":
                e.putFloat("glassIntensity", (float) p.optDouble("value", 26));
                syncAfter = false;
                break;
            default: return;
        }
        e.apply();
        if (syncAfter) sync();
    }

    // ------------------------------------------------------------------ sync

    JSONArray jsonArr(String key) {
        try { return new JSONArray(prefs.getString(key, "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    void syncSoon() {
        if (syncQueued) return;
        syncQueued = true;
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                // Re-rendering under an open overlay / focused composer
                // would churn its DOM; wait until it closes.
                if (uiOverlay) { handler.postDelayed(this, 700); return; }
                syncQueued = false;
                sync();
            }
        }, 700);
    }

    void sync() {
        if (!uiReady || tabs.isEmpty()) return;
        try {
            JSONObject d = new JSONObject();
            JSONArray tabArr = new JSONArray();
            for (Tab t : tabs) {
                JSONObject o = new JSONObject();
                o.put("id", t.id);
                o.put("title", t.home ? "Sora Start" : t.title);
                o.put("url", t.home || t.url == null ? "" : t.url);
                o.put("space", spaceOf(t));
                o.put("incognito", t.incognito);
                tabArr.put(o);
            }
            d.put("tabs", tabArr);
            d.put("activeTabId", cur().id);
            d.put("history", jsonArr("history"));
            d.put("bookmarks", jsonArr("bookmarkFolders"));
            d.put("speedDial", jsonArr("speedDial"));
            d.put("downloads", downloadsJson());
            d.put("adsBlocked", blockedTotal);
            d.put("trackersBlocked", 0);
            double savedMb = Math.round(blockedTotal * 0.045 * 10) / 10.0;
            d.put("dataSavedMb", savedMb);

            JSONObject s = new JSONObject();
            s.put("adBlock", adblockOn());
            s.put("trackerBlock", trackerOn());
            s.put("cookieAutoBlock", cookieBlockOn());
            s.put("forceDarkMode", forceDarkOn());
            s.put("desktop", desktopOn());
            s.put("nanoBananaEnabled", prefs.getBoolean("nano", true));
            s.put("incognitoPinEnabled", prefs.getBoolean("incognitoLock", false));
            s.put("searchEngine", engineLabel());
            s.put("accent", prefs.getString("accentHex", "#E07A5F"));
            s.put("videoBlur", prefs.getFloat("videoBlur", 10f));
            s.put("videoDim", prefs.getFloat("videoDim", 0.42f));
            s.put("glassIntensity", prefs.getFloat("glassIntensity", 26f));
            s.put("bgAudio", bgAudioOn());
            s.put("aiConfigured", aiConfigured());
            s.put("bgVideoName", prefs.getString("bgVideoName", "Cosmic Eye video"));
            File bg = new File(getFilesDir(), "bg_custom.mp4");
            if (bg.exists()) s.put("bgVideoUri", "file://" + bg.getAbsolutePath());
            d.put("settings", s);

            // nativeSync forces navTab=0 whenever page.url is set, so only
            // send page while the browse tab is showing; otherwise a shield
            // counter / download update would yank the user out of panels.
            if (navTab == 0) {
                JSONObject page = new JSONObject();
                page.put("url", cur().home || cur().url == null ? "" : cur().url);
                page.put("incognito", cur().incognito);
                page.put("sniffed", cur().sniffed != null && !cur().sniffed.isEmpty());
                d.put("page", page);
            }
            evalUi("window.nativeSync && nativeSync(" + d.toString() + ")");
        } catch (Exception ignored) {}
    }

    // ------------------------------------------------------------------ tabs

    Tab tabById(long id) {
        for (Tab t : tabs) if (t.id == id) return t;
        return null;
    }

    Tab createTab(boolean incognito) {
        Tab t = new Tab(nextTabId++, incognito);
        tabs.add(t);
        attachTab(t);
        return t;
    }

    void openNewTab(boolean incognito) {
        Tab t = createTab(incognito);
        active = tabs.indexOf(t);
        navTab = 0; screen = "home";
        refreshTabVisibility();
        sync();
    }

    void switchTo(Tab t) {
        active = tabs.indexOf(t);
        t.lastActive = System.currentTimeMillis();
        if (t.hibernated || t.web == null) wakeTab(t);
        navTab = 0;
        screen = t.home ? "home" : "webpage";
        refreshTabVisibility();
        sync();
    }

    void closeTab(Tab t) {
        int idx = tabs.indexOf(t);
        destroyTabWeb(t);
        tabs.remove(idx);
        if (tabs.isEmpty()) {
            Tab n = createTab(false);
            active = 0;
            navTab = 0; screen = "home";
            refreshTabVisibility();
        } else {
            if (idx < active) active--;
            if (active >= tabs.size()) active = tabs.size() - 1;
            Tab c = cur();
            if (c.hibernated || c.web == null) wakeTab(c);
            refreshTabVisibility();
        }
        sync();
    }

    void destroyTabWeb(Tab t) {
        if (t.web == null) return;
        pageBox.removeView(t.web);
        if (t.incognito) {
            t.web.clearCache(true);
            t.web.clearHistory();
            t.web.clearFormData();
            CookieManager.getInstance().flush();
        }
        t.web.stopLoading();
        t.web.setWebViewClient(null);
        t.web.setWebChromeClient(null);
        t.web.removeAllViews();
        t.web.destroy();
        t.web = null;
    }

    void toggleIncognito() {
        if (cur().incognito) {
            for (int i = 0; i < tabs.size(); i++) {
                if (!tabs.get(i).incognito) { switchTo(tabs.get(i)); return; }
            }
            openNewTab(false);
        } else {
            gateIncognito(() -> {
                openNewTab(true);
                uiToast("Incognito — no history saved");
            });
        }
    }

    /** Biometric / device-credential gate for incognito when the lock is on. */
    void gateIncognito(Runnable action) {
        if (!prefs.getBoolean("incognitoLock", false)) { action.run(); return; }
        if (Build.VERSION.SDK_INT < 28) {
            uiToast("Incognito lock needs Android 9+ on this phone");
            action.run();
            return;
        }
        try {
            BiometricPrompt.Builder b = new BiometricPrompt.Builder(this)
                .setTitle("Sora incognito lock")
                .setSubtitle("Confirm to open incognito");
            if (Build.VERSION.SDK_INT >= 30) {
                b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK
                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
            } else {
                b.setNegativeButton("Cancel", getMainExecutor(), (d, w) -> {});
            }
            b.build().authenticate(new CancellationSignal(), getMainExecutor(),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override public void onAuthenticationSucceeded(
                            BiometricPrompt.AuthenticationResult r) { action.run(); }
                    @Override public void onAuthenticationError(int code, CharSequence msg) {
                        uiToast("Locked: " + msg);
                    }
                });
        } catch (Exception e) {
            uiToast("Incognito lock unavailable on this phone");
            action.run();
        }
    }

    void attachTab(Tab t) {
        PageWebView w = new PageWebView();
        t.web = w;
        w.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        w.setBackgroundColor(Color.BLACK);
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
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setSaveFormData(!t.incognito);
        s.setGeolocationEnabled(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        if (Build.VERSION.SDK_INT >= 26) s.setSafeBrowsingEnabled(true);
        if (desktopOn()) s.setUserAgentString(DESKTOP_UA);
        applyForceDark(w);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(w, !t.incognito);
        w.setWebViewClient(new SoraClient(t));
        w.setWebChromeClient(new SoraChrome(t));
        w.setDownloadListener((url, ua, cd, mime, len) ->
            enqueueDownload(url, "", ua, cd, mime, t));
        pageBox.addView(w, new FrameLayout.LayoutParams(-1, -1));
        w.setVisibility(View.GONE);
    }

    void applyForceDark(WebView w) {
        boolean on = forceDarkOn();
        try {
            Method m = WebSettings.class.getMethod("setForceDark", int.class);
            m.invoke(w.getSettings(), on ? 2 : 0); // FORCE_DARK_ON / OFF
        } catch (Exception ignored) {}
        if (on) injectForceDarkCss(w);
    }

    void injectForceDarkCss(WebView w) {
        w.evaluateJavascript(
            "(function(){if(!document.body)return;"
            + "var bg=getComputedStyle(document.body).backgroundColor;"
            + "var m=bg.match(/\\d+/g);"
            + "var lum=m?(0.2126*m[0]+0.7152*m[1]+0.0722*m[2]):255;"
            + "if(lum<70)return;"
            + "var s=document.getElementById('sora-dark');"
            + "if(!s){s=document.createElement('style');s.id='sora-dark';"
            + "s.textContent='html{filter:invert(0.92) hue-rotate(180deg);background:#0A0A0F}"
            + "img,video,canvas{filter:invert(1) hue-rotate(180deg)}';"
            + "document.documentElement.appendChild(s)}})()", null);
    }

    void loadIn(Tab t, String url) {
        if (t.hibernated || t.web == null) wakeTab(t);
        t.home = false;
        t.url = url;
        t.title = hostOf(url);
        t.sniffed = "";
        t.lastActive = System.currentTimeMillis();
        active = tabs.indexOf(t);
        navTab = 0; screen = "webpage";
        refreshTabVisibility();
        t.web.loadUrl(url);
        sync();
    }

    void scheduleHibernation() {
        handler.postDelayed(new Runnable() {
            @Override public void run() {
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
        t.state = new Bundle();
        try { t.web.saveState(t.state); } catch (Exception ignored) {}
        destroyTabWeb(t);
        t.hibernated = true;
    }

    void wakeTab(Tab t) {
        t.hibernated = false;
        t.lastActive = System.currentTimeMillis();
        if (t.web == null) attachTab(t);
        if (t.state != null) {
            try { t.web.restoreState(t.state); } catch (Exception ignored) {}
            t.state = null;
        } else if (!t.home && t.url != null) {
            t.web.loadUrl(t.url);
        }
        refreshTabVisibility();
    }

    // --------------------------------------------------------- page clients

    class SoraClient extends WebViewClient {
        final Tab tab;
        SoraClient(Tab t) { tab = t; }

        @Override public WebResourceResponse shouldInterceptRequest(
                WebView v, WebResourceRequest req) {
            if (req.getUrl() == null) return null;
            String url = req.getUrl().toString();
            String host = req.getUrl().getHost();

            // Video sniffer: remember direct media URLs for ↓ Video.
            String lower = url.toLowerCase(Locale.US);
            int q = lower.indexOf('?');
            String path = q >= 0 ? lower.substring(0, q) : lower;
            if ((path.endsWith(".mp4") || path.endsWith(".m3u8") || path.endsWith(".webm"))
                    && !isAdHost(host)) {
                if (!url.equals(tab.sniffed)) {
                    tab.sniffed = url;
                    if (tab == cur()) runOnUiThread(MainActivity.this::syncSoon);
                }
            }

            if (req.isForMainFrame()) return null;
            boolean block = (adblockOn() && isAdHost(host))
                || (trackerOn() && isTrackerHost(host));
            if (!block) return null;
            if (whitelist().contains(hostOf(tab.url))) return null;
            blockedTotal++;
            prefs.edit().putLong("blocked", blockedTotal).apply();
            runOnUiThread(MainActivity.this::syncSoon);
            return new WebResourceResponse("text/plain", "utf-8",
                new ByteArrayInputStream(new byte[0]));
        }

        @Override public boolean shouldOverrideUrlLoading(
                WebView v, WebResourceRequest req) {
            String url = req.getUrl() == null ? "" : req.getUrl().toString();
            String host = req.getUrl() == null ? "" : req.getUrl().getHost();
            if (adblockOn() && isAdHost(host)
                    && !whitelist().contains(hostOf(tab.url))) {
                blockedTotal++;
                prefs.edit().putLong("blocked", blockedTotal).apply();
                syncSoon();
                return true; // popup / redirect ad blocked
            }
            if (url.startsWith("http://") || url.startsWith("https://")
                    || url.startsWith("about:") || url.startsWith("data:")
                    || url.startsWith("blob:")) return false;
            try {
                Intent in = url.startsWith("intent://")
                    ? Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                    : new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                startActivity(in);
            } catch (Exception ignored) {}
            return true;
        }

        @Override public void onPageStarted(WebView v, String url, Bitmap fav) {
            if (!url.equals(tab.url)) tab.sniffed = "";
            tab.url = url;
            tab.home = false;
            tab.lastActive = System.currentTimeMillis();
            if (tab == cur()) {
                refreshTabVisibility();
                syncSoon();
            }
        }

        @Override public void doUpdateVisitedHistory(WebView v, String url, boolean reload) {
            if (url != null && !url.equals(tab.url)) {
                tab.url = url;
                if (tab == cur() && !tab.home) syncSoon();
            }
        }

        @Override public void onPageFinished(WebView v, String url) {
            tab.url = url;
            String title = v.getTitle();
            if (title != null && !title.isEmpty()) tab.title = title;
            String css = "";
            if (adblockOn()) {
                css += "ins.adsbygoogle,[id^=\"google_ads\"],[class*=\"ad-banner\"],"
                    + "[class*=\"advert\"],.taboola,.outbrain,[data-ad],[data-ad-slot],"
                    + "iframe[src*=\"doubleclick\"],iframe[src*=\"googlesyndication\"]"
                    + "{display:none!important;height:0!important;min-height:0!important}";
            }
            if (cookieBlockOn()) {
                css += "[class*=\"cookie\"],[id*=\"cookie\"],[class*=\"consent\"],"
                    + "[id*=\"consent\"],[class*=\"gdpr\"],[id*=\"gdpr\"]"
                    + "{display:none!important}";
            }
            if (!css.isEmpty()) {
                v.evaluateJavascript(
                    "(function(){var s=document.getElementById('sora-css');"
                    + "if(!s){s=document.createElement('style');s.id='sora-css';"
                    + "document.documentElement.appendChild(s)}"
                    + "s.textContent=" + JSONObject.quote(css) + "})()", null);
            }
            if (forceDarkOn()) injectForceDarkCss(v);
            if (!tab.incognito && url != null && url.startsWith("http"))
                addHistory(tab.title, url);
            if (tab == cur()) syncSoon();
        }

        @Override public void onReceivedError(WebView v, WebResourceRequest req,
                android.webkit.WebResourceError err) {
            if (req.isForMainFrame() && tab == cur())
                uiToast("Page failed to load — check connection");
        }

        @Override public void onReceivedSslError(WebView v,
                android.webkit.SslErrorHandler handler, android.net.http.SslError err) {
            handler.cancel();
            if (tab == cur()) uiToast("Blocked: site certificate is not trusted");
        }
    }

    class SoraChrome extends WebChromeClient {
        final Tab tab;
        SoraChrome(Tab t) { tab = t; }

        @Override public void onProgressChanged(WebView v, int p) {
            if (tab == cur()) uiProgress(p);
        }

        @Override public void onReceivedTitle(WebView v, String title) {
            if (title != null && !title.isEmpty()) {
                tab.title = title;
                if (tab == cur()) syncSoon();
            }
        }

        @Override public boolean onCreateWindow(WebView v, boolean dialog,
                boolean userGesture, android.os.Message msg) {
            // Popup / target=_blank opens as a real new tab.
            Tab t = createTab(tab.incognito);
            WebView.WebViewTransport transport = (WebView.WebViewTransport) msg.obj;
            transport.setWebView(t.web);
            msg.sendToTarget();
            active = tabs.indexOf(t);
            t.home = false;
            navTab = 0; screen = "webpage";
            refreshTabVisibility();
            sync();
            return true;
        }

        @Override public void onShowCustomView(View view, CustomViewCallback cb) {
            customView = view;
            customCb = cb;
            fullBox.removeAllViews();
            fullBox.addView(view, new FrameLayout.LayoutParams(-1, -1));
            fullBox.setVisibility(View.VISIBLE);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            refreshTabVisibility();
        }

        @Override public void onHideCustomView() {
            hideCustomView();
        }

        @Override public void onPermissionRequest(PermissionRequest req) {
            // WebRTC: grant mic/camera only with the Android runtime permission.
            List<String> need = new ArrayList<>();
            for (String r : req.getResources()) {
                if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)
                        && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                            != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    need.add(android.Manifest.permission.RECORD_AUDIO);
                if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)
                        && checkSelfPermission(android.Manifest.permission.CAMERA)
                            != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    need.add(android.Manifest.permission.CAMERA);
            }
            if (need.isEmpty()) req.grant(req.getResources());
            else {
                pendingPerm = req;
                requestPermissions(need.toArray(new String[0]), REQ_PERM);
            }
        }

        @Override public void onGeolocationPermissionsShowPrompt(
                String origin, GeolocationPermissions.Callback cb) {
            if (tab.incognito) { cb.invoke(origin, false, false); return; }
            new AlertDialog.Builder(MainActivity.this)
                .setTitle("Share location?")
                .setMessage(hostOf(origin) + " wants your location.")
                .setPositiveButton("Allow", (d, w) -> cb.invoke(origin, true, false))
                .setNegativeButton("Block", (d, w) -> cb.invoke(origin, false, false))
                .setOnCancelListener(d -> cb.invoke(origin, false, false))
                .show();
        }

        @Override public boolean onShowFileChooser(WebView v,
                ValueCallback<Uri[]> cb, FileChooserParams params) {
            if (fileCb != null) fileCb.onReceiveValue(null);
            fileCb = cb;
            try {
                startActivityForResult(params.createIntent(), REQ_FILE);
                return true;
            } catch (Exception e) {
                fileCb = null;
                return false;
            }
        }
    }

    void hideCustomView() {
        fullBox.removeAllViews();
        fullBox.setVisibility(View.GONE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (customCb != null) customCb.onCustomViewHidden();
        customView = null;
        customCb = null;
        refreshTabVisibility();
    }

    // -------------------------------------------------------------- downloads

    void enqueueDownload(String url, String quality, String ua, String cd,
            String mime, Tab tab) {
        try {
            String name = URLUtil.guessFileName(url, cd, mime);
            if (quality != null && quality.toLowerCase(Locale.US).contains("mp3")
                    && !name.toLowerCase(Locale.US).endsWith(".mp3")) name += ".mp3";
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.setTitle(name);
            r.setDescription("Downloading with Sora");
            r.setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
            String agent = ua;
            if (agent == null && tab != null && tab.web != null)
                agent = tab.web.getSettings().getUserAgentString();
            if (agent != null) r.addRequestHeader("User-Agent", agent);
            if (tab == null || !tab.incognito) {
                String cookie = CookieManager.getInstance().getCookie(url);
                if (cookie != null) r.addRequestHeader("Cookie", cookie);
            }
            if (mime != null) r.setMimeType(mime);
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            long id = dm.enqueue(r);

            String ids = prefs.getString("dlIds", "");
            String[] parts = ids.split(",");
            StringBuilder kept = new StringBuilder().append(id);
            int count = 1;
            for (String part : parts) {
                if (part.isEmpty() || count >= 50) continue;
                kept.append(",").append(part);
                count++;
            }
            JSONObject meta;
            try { meta = new JSONObject(prefs.getString("dlMeta", "{}")); }
            catch (Exception e) { meta = new JSONObject(); }
            JSONObject m = new JSONObject();
            m.put("title", name);
            m.put("quality", quality == null ? "" : quality);
            meta.put(String.valueOf(id), m);
            prefs.edit().putString("dlIds", kept.toString())
                .putString("dlMeta", meta.toString()).apply();
            uiToast("Downloading " + name);
            sync();
        } catch (Exception e) {
            uiToast("Download failed: " + e.getMessage());
        }
    }

    JSONArray downloadsJson() {
        JSONArray out = new JSONArray();
        try {
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            JSONObject meta;
            try { meta = new JSONObject(prefs.getString("dlMeta", "{}")); }
            catch (Exception e) { meta = new JSONObject(); }
            for (String x : prefs.getString("dlIds", "").split(",")) {
                if (x.isEmpty()) continue;
                long id;
                try { id = Long.parseLong(x); } catch (Exception e) { continue; }
                Cursor c = dm.query(new DownloadManager.Query().setFilterById(id));
                if (c != null && c.moveToFirst()) {
                    String title = c.getString(
                        c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE));
                    int st = c.getInt(
                        c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    long done = c.getLong(c.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                    long total = c.getLong(c.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                    JSONObject m = meta.optJSONObject(x);
                    JSONObject o = new JSONObject();
                    o.put("title", title != null ? title
                        : (m != null ? m.optString("title", "Download") : "Download"));
                    o.put("quality", m != null ? m.optString("quality", "") : "");
                    int progress;
                    if (st == DownloadManager.STATUS_SUCCESSFUL) progress = 100;
                    else if (total > 0) progress = (int) (done * 100 / total);
                    else progress = 0;
                    o.put("progress", progress);
                    out.put(o);
                }
                if (c != null) c.close();
            }
        } catch (Exception ignored) {}
        return out;
    }

    boolean hasActiveDownload() {
        try {
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            for (String x : prefs.getString("dlIds", "").split(",")) {
                if (x.isEmpty()) continue;
                long id;
                try { id = Long.parseLong(x); } catch (Exception e) { continue; }
                Cursor c = dm.query(new DownloadManager.Query().setFilterById(id));
                boolean activeDl = false;
                if (c != null && c.moveToFirst()) {
                    int st = c.getInt(
                        c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    activeDl = st == DownloadManager.STATUS_RUNNING
                        || st == DownloadManager.STATUS_PENDING
                        || st == DownloadManager.STATUS_PAUSED;
                }
                if (c != null) c.close();
                if (activeDl) return true;
            }
        } catch (Exception ignored) {}
        return false;
    }

    void scheduleDownloadPoll() {
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                if (hasActiveDownload() && !uiOverlay) sync();
                handler.postDelayed(this, 2500L);
            }
        }, 2500L);
    }

    // ------------------------------------------- history / bookmarks / dial

    void addHistory(String title, String url) {
        try {
            JSONArray arr = jsonArr("history"), out = new JSONArray();
            JSONObject o = new JSONObject();
            o.put("title", title == null || title.isEmpty() ? url : title);
            o.put("url", url);
            out.put(o);
            for (int i = 0; i < arr.length() && out.length() < 200; i++) {
                JSONObject old = arr.optJSONObject(i);
                if (old != null && !old.optString("url").equals(url)) out.put(old);
            }
            prefs.edit().putString("history", out.toString()).apply();
        } catch (Exception ignored) {}
    }

    void toggleBookmark() {
        Tab t = cur();
        if (t.home || t.url == null) { uiToast("Open a site first"); return; }
        try {
            JSONArray folders = jsonArr("bookmarkFolders");
            String bare = t.url.replaceFirst("^https?://", "");
            boolean removed = false;
            for (int i = 0; i < folders.length() && !removed; i++) {
                JSONObject f = folders.optJSONObject(i);
                if (f == null) continue;
                JSONArray items = f.optJSONArray("items");
                if (items == null) continue;
                JSONArray kept = new JSONArray();
                for (int j = 0; j < items.length(); j++) {
                    String item = items.optString(j);
                    if (item.equals(t.url) || item.equals(bare)) removed = true;
                    else kept.put(item);
                }
                f.put("items", kept);
            }
            if (!removed) {
                JSONObject first = folders.length() > 0 ? folders.optJSONObject(0) : null;
                if (first == null) {
                    first = new JSONObject();
                    first.put("id", System.currentTimeMillis());
                    first.put("name", "Bookmarks");
                    first.put("items", new JSONArray());
                    folders.put(first);
                }
                JSONArray items = first.optJSONArray("items");
                if (items == null) { items = new JSONArray(); first.put("items", items); }
                JSONArray updated = new JSONArray();
                updated.put(bare);
                for (int j = 0; j < items.length(); j++) updated.put(items.optString(j));
                first.put("items", updated);
            }
            prefs.edit().putString("bookmarkFolders", folders.toString()).apply();
            uiToast(removed ? "Bookmark removed" : "Bookmarked");
            sync();
        } catch (Exception ignored) {}
    }

    void addFolder(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) return;
        try {
            JSONArray folders = jsonArr("bookmarkFolders");
            for (int i = 0; i < folders.length(); i++) {
                JSONObject f = folders.optJSONObject(i);
                if (f != null && f.optString("name").equalsIgnoreCase(n)) {
                    uiToast("Folder already exists");
                    return;
                }
            }
            JSONObject f = new JSONObject();
            f.put("id", System.currentTimeMillis());
            f.put("name", n);
            f.put("items", new JSONArray());
            JSONArray out = new JSONArray();
            out.put(f);
            for (int i = 0; i < folders.length(); i++) out.put(folders.get(i));
            prefs.edit().putString("bookmarkFolders", out.toString()).apply();
            sync();
        } catch (Exception ignored) {}
    }

    void addSpeedDial(String name, String url) {
        String n = name == null ? "" : name.trim();
        String u = url == null ? "" : url.trim();
        if (n.isEmpty() || u.isEmpty()) return;
        if (!u.startsWith("http")) u = "https://" + u;
        try {
            JSONArray dial = jsonArr("speedDial");
            for (int i = 0; i < dial.length(); i++) {
                JSONObject o = dial.optJSONObject(i);
                if (o != null && o.optString("url").equals(u)) {
                    uiToast("Already on speed dial");
                    return;
                }
            }
            String[] palette = {"#F87171", "#60A5FA", "#34D399", "#FBBF24", "#A78BFA", "#F5F4F0"};
            JSONObject o = new JSONObject();
            o.put("name", n);
            o.put("url", u);
            o.put("icon", n.substring(0, 1).toUpperCase(Locale.US));
            o.put("color", palette[dial.length() % palette.length]);
            dial.put(o);
            prefs.edit().putString("speedDial", dial.toString()).apply();
            uiToast("Added to speed dial");
            sync();
        } catch (Exception ignored) {}
    }

    void clearData() {
        prefs.edit().remove("history").apply();
        for (Tab t : tabs) {
            if (t.web != null) {
                t.web.clearCache(true);
                t.web.clearHistory();
                t.web.clearFormData();
            }
        }
        CookieManager cm = CookieManager.getInstance();
        cm.removeAllCookies(null);
        cm.flush();
        WebStorage.getInstance().deleteAllData();
        uiToast("History, cache and cookies cleared");
        sync();
    }

    // ------------------------------------------------ reader / voice / qr

    void extractPageText(int maxChars, ValueCallback<String> cb) {
        Tab t = cur();
        if (t.home || t.web == null) { cb.onReceiveValue(""); return; }
        t.web.evaluateJavascript(
            "(function(){var a=document.querySelector('article')"
            + "||document.querySelector('main')||document.body;"
            + "var t=a?a.innerText:'';return t.substring(0," + maxChars + ")})()",
            v -> cb.onReceiveValue(decodeJsString(v)));
    }

    static String decodeJsString(String v) {
        if (v == null || v.equals("null")) return "";
        try {
            Object o = new JSONTokener(v).nextValue();
            return o == null ? "" : o.toString();
        } catch (Exception e) { return ""; }
    }

    void reader() {
        if (cur().home || cur().web == null) { uiToast("Open an article first"); return; }
        String title = cur().title;
        extractPageText(60000, text -> uiReader(title,
            text == null || text.trim().isEmpty()
                ? "No readable text found on this page." : text));
    }

    void voiceSearch() {
        try {
            Intent in = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            in.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH);
            in.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search");
            startActivityForResult(in, REQ_VOICE);
        } catch (Exception e) {
            uiToast("Voice search not available on this phone");
        }
    }

    void qrScan() {
        try {
            Intent in = new Intent("com.google.zxing.client.android.SCAN");
            in.putExtra("SCAN_MODE", "QR_CODE_MODE");
            startActivityForResult(in, REQ_QR);
        } catch (Exception e) {
            uiToast("No QR scanner app found on this phone — install any scanner, "
                + "or type the link in the search bar");
        }
    }

    void pickBgVideo() {
        try {
            Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            in.setType("video/*");
            in.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(in, REQ_BG_VIDEO);
        } catch (Exception e) {
            uiToast("No file picker found on this phone");
        }
    }

    String displayName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String name = c.getString(0);
                if (name != null && !name.isEmpty()) return name;
            }
        } catch (Exception ignored) {}
        return "Custom video";
    }

    // ------------------------------------------------------- media / PiP

    void startMediaService() {
        Intent in = new Intent(this, MediaService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(in);
            else startService(in);
        } catch (Exception ignored) {}
    }

    void setBgAudio(boolean on) {
        prefs.edit().putBoolean("bgAudio", on).apply();
        if (on) {
            startMediaService();
            uiToast("Background audio on — media plays with screen locked");
        } else {
            stopService(new Intent(this, MediaService.class));
            uiToast("Background audio off");
        }
        sync();
    }

    /** Called by the UI bridge and by MediaService notification actions. */
    public void mediaControl(String action) {
        runOnUiThread(() -> {
            if (tabs.isEmpty() || cur().web == null) return;
            String js = "play".equals(action)
                ? "document.querySelectorAll('video,audio').forEach(m=>{var p=m.play();if(p)p.catch(()=>{})})"
                : "document.querySelectorAll('video,audio').forEach(m=>m.pause())";
            cur().web.evaluateJavascript(js, null);
        });
    }

    void enterPip() {
        if (cur().home) { uiToast("Open a video page first"); return; }
        if (Build.VERSION.SDK_INT < 26) {
            uiToast("Picture-in-picture needs Android 8+ on this phone");
            return;
        }
        try {
            PictureInPictureParams params = new PictureInPictureParams.Builder()
                .setAspectRatio(new Rational(16, 9))
                .build();
            if (!enterPictureInPictureMode(params))
                uiToast("Picture-in-picture not available for this page");
        } catch (Exception e) {
            uiToast("Picture-in-picture not available on this phone");
        }
    }

    // -------------------------------------------------------------------- AI

    boolean aiConfigured() { return prefs.contains("aiKeyEnc"); }

    SecretKey aiSecretKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(AI_KEY_ALIAS))
            return ((KeyStore.SecretKeyEntry) ks.getEntry(AI_KEY_ALIAS, null)).getSecretKey();
        KeyGenerator gen = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(AI_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build());
        return gen.generateKey();
    }

    void saveAiKey(String key) {
        String k = key == null ? "" : key.trim();
        if (k.isEmpty()) { uiToast("Paste an API key first"); return; }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, aiSecretKey());
            byte[] enc = cipher.doFinal(k.getBytes(StandardCharsets.UTF_8));
            prefs.edit()
                .putString("aiKeyEnc", Base64.encodeToString(enc, Base64.NO_WRAP))
                .putString("aiKeyIv",
                    Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                .apply();
            uiToast("AI key saved securely on this phone");
        } catch (Exception e) {
            uiToast("Could not save the AI key securely");
        }
        sync();
    }

    /** Decrypted key, or null. Never logged, never synced to the UI. */
    String aiKey() {
        try {
            String enc = prefs.getString("aiKeyEnc", null);
            String iv = prefs.getString("aiKeyIv", null);
            if (enc == null || iv == null) return null;
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, aiSecretKey(),
                new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(enc, Base64.NO_WRAP)),
                StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    void aiNotConfigured() {
        uiAi("Sora AI — NOT CONFIGURED",
            "Add your own Gemini, Groq or OpenRouter API key in Settings → Sora AI "
            + "to enable AI answers. The key stays encrypted on this phone.");
    }

    void aiAnswer(String query) {
        if (!aiConfigured()) { aiNotConfigured(); return; }
        uiAi("Sora AI", "Thinking…");
        callAi("Answer this question clearly and concisely. "
            + "Use short paragraphs or bullets where helpful.\n\nQuestion: " + query,
            "Sora AI");
    }

    void spark() {
        if (cur().home || cur().web == null) {
            uiToast("Open a page first, then tap ✦");
            return;
        }
        extractPageText(8000, text -> {
            String body = text == null ? "" : text.trim();
            if (body.isEmpty()) {
                uiAi("Sora AI", "No readable text found on this page.");
                return;
            }
            if (!aiConfigured()) {
                uiAi("Offline summary",
                    extractiveSummary(body)
                    + "\n\n(Offline extract — add an AI key in Settings for a real Sora AI summary.)");
                return;
            }
            uiAi("Sora AI", "Summarizing page…");
            callAi("Summarize this web page in 3-4 short bullet points. "
                + "Only use what is in the text.\n\n" + body, "Sora AI summary");
        });
    }

    String extractiveSummary(String text) {
        String flat = text.replaceAll("\\s+", " ").trim();
        String[] sentences = flat.split("(?<=[.!?])\\s+");
        StringBuilder sb = new StringBuilder();
        int added = 0;
        for (String s : sentences) {
            String sentence = s.trim();
            if (sentence.length() < 40) continue;
            if (added > 0) sb.append("\n");
            sb.append("• ").append(sentence);
            if (++added >= 4) break;
        }
        if (added == 0)
            return "• " + flat.substring(0, Math.min(flat.length(), 400));
        return sb.toString();
    }

    void askPage() {
        if (cur().home || cur().web == null) {
            uiToast("Open a page first");
            return;
        }
        EditText input = new EditText(this);
        input.setHint("Ask about this page…");
        new AlertDialog.Builder(this)
            .setTitle("Ask Sora")
            .setView(input)
            .setPositiveButton("Ask", (d, w) -> {
                String q = input.getText().toString().trim();
                if (q.isEmpty()) return;
                if (!aiConfigured()) { aiNotConfigured(); return; }
                extractPageText(8000, text -> {
                    uiAi("Ask Sora", "Thinking…");
                    callAi("Answer the question using only this web page text. "
                        + "If the page does not contain the answer, say so.\n\n"
                        + "Question: " + q + "\n\nPage text:\n"
                        + (text == null ? "" : text), "Ask Sora");
                });
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    void selectionAsk(boolean translate) {
        if (cur().web == null) return;
        cur().web.evaluateJavascript(
            "(function(){return window.getSelection?window.getSelection().toString():''})()",
            v -> {
                String selected = decodeJsString(v).trim();
                if (selected.isEmpty()) {
                    uiToast("Select some text first");
                    return;
                }
                if (!aiConfigured()) { aiNotConfigured(); return; }
                uiAi(translate ? "Translate" : "Ask Sora", "Thinking…");
                String prompt = translate
                    ? "Translate this text: if it is Hindi (Devanagari or Hinglish) "
                        + "translate to English, otherwise translate to Hindi. "
                        + "Reply with only the translation.\n\n" + selected
                    : "Explain this selected text clearly and concisely:\n\n" + selected;
                callAi(prompt, translate ? "Translate" : "Ask Sora");
            });
    }

    /** Provider is chosen by key prefix: AIza=Gemini, gsk_=Groq, sk-or=OpenRouter. */
    void callAi(String prompt, String title) {
        final String key = aiKey();
        if (key == null) { aiNotConfigured(); return; }
        new Thread(() -> {
            String result;
            try {
                if (key.startsWith("AIza")) result = callGemini(key, prompt);
                else if (key.startsWith("gsk_"))
                    result = callChatCompletions(
                        "https://api.groq.com/openai/v1/chat/completions",
                        key, "llama-3.3-70b-versatile", prompt);
                else if (key.startsWith("sk-or"))
                    result = callChatCompletions(
                        "https://openrouter.ai/api/v1/chat/completions",
                        key, "meta-llama/llama-3.3-70b-instruct:free", prompt);
                else result = "This key format is not recognised. Sora AI supports "
                    + "Gemini (AIza…), Groq (gsk_…) and OpenRouter (sk-or…) keys.";
            } catch (Exception e) {
                result = "AI request failed: " + e.getMessage();
            }
            final String text = result;
            runOnUiThread(() -> uiAi(title, text));
        }).start();
    }

    String callGemini(String key, String prompt) throws Exception {
        JSONObject part = new JSONObject().put("text", prompt);
        JSONObject content = new JSONObject()
            .put("parts", new JSONArray().put(part));
        JSONObject body = new JSONObject()
            .put("contents", new JSONArray().put(content));
        String resp = httpPost(
            "https://generativelanguage.googleapis.com/v1beta/models/"
                + "gemini-2.0-flash:generateContent?key="
                + URLEncoder.encode(key, "UTF-8"),
            body.toString(), null);
        JSONObject json = new JSONObject(resp);
        JSONArray candidates = json.optJSONArray("candidates");
        if (candidates != null && candidates.length() > 0) {
            JSONObject first = candidates.optJSONObject(0);
            JSONObject c = first == null ? null : first.optJSONObject("content");
            JSONArray parts = c == null ? null : c.optJSONArray("parts");
            if (parts != null && parts.length() > 0) {
                String text = parts.optJSONObject(0).optString("text", "");
                if (!text.isEmpty()) return text.trim();
            }
        }
        return aiErrorText(json);
    }

    String callChatCompletions(String endpoint, String key, String model,
            String prompt) throws Exception {
        JSONObject message = new JSONObject()
            .put("role", "user").put("content", prompt);
        JSONObject body = new JSONObject()
            .put("model", model)
            .put("messages", new JSONArray().put(message));
        String resp = httpPost(endpoint, body.toString(), "Bearer " + key);
        JSONObject json = new JSONObject(resp);
        JSONArray choices = json.optJSONArray("choices");
        if (choices != null && choices.length() > 0) {
            JSONObject first = choices.optJSONObject(0);
            JSONObject msg = first == null ? null : first.optJSONObject("message");
            String text = msg == null ? "" : msg.optString("content", "");
            if (!text.isEmpty()) return text.trim();
        }
        return aiErrorText(json);
    }

    String aiErrorText(JSONObject json) {
        JSONObject err = json.optJSONObject("error");
        String msg = err == null ? "" : err.optString("message", "");
        if (msg.isEmpty() && err != null) msg = err.toString();
        if (msg.length() > 300) msg = msg.substring(0, 300);
        return "AI provider returned no answer"
            + (msg.isEmpty() ? "." : ": " + msg);
    }

    String httpPost(String endpoint, String jsonBody, String authHeader)
            throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(30000);
        conn.setReadTimeout(60000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        if (authHeader != null) conn.setRequestProperty("Authorization", authHeader);
        try (OutputStream out = conn.getOutputStream()) {
            out.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }
        int code = conn.getResponseCode();
        InputStream in = code >= 200 && code < 300
            ? conn.getInputStream() : conn.getErrorStream();
        if (in == null) throw new Exception("HTTP " + code);
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
        } finally {
            conn.disconnect();
        }
        return sb.toString();
    }

    // -------------------------------------------------------------- lifecycle

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_VOICE && res == RESULT_OK && data != null) {
            ArrayList<String> r =
                data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) submitInput(r.get(0), engineLabel());
        } else if (req == REQ_QR && res == RESULT_OK && data != null) {
            String contents = data.getStringExtra("SCAN_RESULT");
            if (contents != null && !contents.trim().isEmpty())
                submitInput(contents.trim(), engineLabel());
        } else if (req == REQ_BG_VIDEO && res == RESULT_OK && data != null
                && data.getData() != null) {
            Uri uri = data.getData();
            new Thread(() -> {
                boolean ok = false;
                try (InputStream in = getContentResolver().openInputStream(uri);
                     FileOutputStream out = new FileOutputStream(
                         new File(getFilesDir(), "bg_custom.mp4"))) {
                    byte[] buf = new byte[65536];
                    int n;
                    while (in != null && (n = in.read(buf)) > 0) out.write(buf, 0, n);
                    ok = true;
                } catch (Exception ignored) {}
                final boolean done = ok;
                runOnUiThread(() -> {
                    if (done) {
                        prefs.edit().putString("bgVideoName", displayName(uri)).apply();
                        uiToast("Background video set");
                        sync();
                    } else {
                        uiToast("Could not copy that video");
                    }
                });
            }).start();
        } else if (req == REQ_FILE) {
            if (fileCb != null) {
                Uri[] uris = null;
                if (res == RESULT_OK && data != null) {
                    if (data.getClipData() != null) {
                        int count = data.getClipData().getItemCount();
                        uris = new Uri[count];
                        for (int i = 0; i < count; i++)
                            uris[i] = data.getClipData().getItemAt(i).getUri();
                    } else if (data.getData() != null) {
                        uris = new Uri[]{data.getData()};
                    }
                }
                fileCb.onReceiveValue(uris);
                fileCb = null;
            }
        }
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == REQ_PERM && pendingPerm != null) {
            boolean ok = res.length > 0;
            for (int r : res)
                if (r != android.content.pm.PackageManager.PERMISSION_GRANTED) ok = false;
            if (ok) pendingPerm.grant(pendingPerm.getResources());
            else pendingPerm.deny();
            pendingPerm = null;
        }
    }

    @Override public void onBackPressed() {
        if (customView != null) { hideCustomView(); return; }
        if (uiOverlay) {
            evalUi("(function(){"
                + "['closePlusPopover','closeDrawer','closeHistoryOverlay',"
                + "'closeBottomSheet','closeModal','closeAi','closeReader',"
                + "'closeFind','dismissKeyboard'].forEach(function(f){"
                + "if(typeof window[f]==='function')try{window[f]()}catch(e){}});"
                + "if(document.activeElement)document.activeElement.blur();})()");
            return;
        }
        if (navTab != 0) {
            evalUi("window.switchNavTab && switchNavTab(0)");
            return;
        }
        Tab t = cur();
        if (!t.home && t.web != null && t.web.canGoBack()) {
            t.web.goBack();
        } else if (!t.home) {
            t.home = true;
            screen = "home";
            refreshTabVisibility();
            sync();
        } else {
            super.onBackPressed();
        }
    }

    @Override protected void onPause() {
        if (!bgAudioOn())
            for (Tab t : tabs) if (t.web != null) t.web.onPause();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        for (Tab t : tabs) if (t.web != null) t.web.onResume();
        if (uiWeb != null) uiWeb.onResume();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        stopService(new Intent(this, MediaService.class));
        for (Tab t : new ArrayList<>(tabs)) destroyTabWeb(t);
        tabs.clear();
        if (uiWeb != null) {
            uiWeb.removeJavascriptInterface("SoraAndroid");
            uiWeb.stopLoading();
            uiWeb.setWebViewClient(null);
            uiWeb.setWebChromeClient(null);
            root.removeView(uiWeb);
            uiWeb.destroy();
            uiWeb = null;
        }
        if (instance == this) instance = null;
        super.onDestroy();
    }
}
