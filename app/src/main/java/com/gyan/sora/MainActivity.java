package com.gyan.sora;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.app.PictureInPictureParams;
import android.app.role.RoleManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.media.AudioManager;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.provider.MediaStore;
import android.provider.Settings;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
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
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.gyan.sora.engine.SecureKeys;
import com.gyan.sora.engine.SoraAIEngine;
import com.gyan.sora.engine.SoraSearchEngine;
import com.gyan.sora.engine.SoraWebEngine;
import com.gyan.sora.engine.TabPoolManager;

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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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
    static final int REQ_VOICE = 42, REQ_FILE = 44, REQ_PERM = 45, REQ_QR = 46, REQ_BG_VIDEO = 47,
        REQ_BACKUP_EXPORT = 48, REQ_BACKUP_IMPORT = 49;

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
        final java.util.LinkedHashSet<String> streams = new java.util.LinkedHashSet<>();
        String themeColor = "";
        boolean incognito;
        boolean home = true;
        boolean hibernated = false;
        long lastActive = System.currentTimeMillis();
        Bundle state;
        int scrollY = 0;
        Bitmap thumbnail;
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
                    menu.add(0, 0x5103, 2, "Clip to Notes");
                    return r;
                }
                @Override public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
                    return cb.onPrepareActionMode(mode, menu);
                }
                @Override public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                    if (item.getItemId() == 0x5103) {
                        mode.finish();
                        if (drop != null) drop.clipSelection();
                        return true;
                    }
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
    LinearLayout fallbackBox;
    TextView fallbackStatus;
    EditText fallbackInput;
    boolean fallbackCompact = false;
    String uiDiag = "";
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
    DownloadEngine downloadEngine;
    final ExecutorService bgPool = Executors.newCachedThreadPool();
    volatile HashSet<String> shieldHosts = new HashSet<>();
    volatile java.util.List<String> shieldPatterns = new ArrayList<>();
    volatile boolean shieldLoaded = false;
    long trackersTotal = 0;
    String lastClipboardUrl = "";
    long splitTabId = -1;
    float splitRatio = 0.5f;
    FrameLayout splitDivider;
    WebView snifferWeb;
    Tab snifferForTab;
    SecureKeys secureKeys;
    UpgradeFeatures features;
    DropFeatures drop;
    boolean barsHidden = false;
    boolean pwPillVisible = false;
    String pendingAction = null;
    Object backCallback;
    SoraAIEngine aiEngine;
    final SoraWebEngine webEngine = new SoraWebEngine();
    final java.util.concurrent.atomic.AtomicInteger suggestGen =
        new java.util.concurrent.atomic.AtomicInteger();
    final java.util.concurrent.atomic.AtomicInteger hybridGen =
        new java.util.concurrent.atomic.AtomicInteger();

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    Tab cur() { return tabs.get(active); }
    boolean adblockOn() { return prefs.getBoolean("adblock", true); }
    boolean trackerOn() { return prefs.getBoolean("tracker", true); }
    boolean cookieBlockOn() { return prefs.getBoolean("cookieBlock", true); }
    boolean forceDarkOn() { return prefs.getBoolean("forceDark", true); }
    boolean desktopOn() { return prefs.getBoolean("desktop", false); }
    boolean bgAudioOn() { return prefs.getBoolean("bgAudio", false); }
    boolean turboOn() { return prefs.getBoolean("turbo", false); }
    String engineId() {
        return SoraSearchEngine.engineId(prefs.getString("engineLabel", "google"));
    }
    String engineLabel() { return SoraSearchEngine.engineLabel(engineId()); }
    boolean aiCardOn() { return prefs.getBoolean("aiCard", false); }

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

    /** Run a non-essential startup step; a failure must never crash launch. */
    void safe(Runnable r) { try { r.run(); } catch (Throwable ignored) {} }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        instance = this;
        safe(() -> {
            final Thread.UncaughtExceptionHandler prev =
                Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
                try {
                    java.io.StringWriter sw = new java.io.StringWriter();
                    e.printStackTrace(new java.io.PrintWriter(sw));
                    getSharedPreferences("sora", MODE_PRIVATE).edit()
                        .putString("lastCrash", sw.toString()).commit();
                } catch (Throwable ignored) {}
                if (prev != null) prev.uncaughtException(t, e);
            });
        });
        prefs = getSharedPreferences("sora", MODE_PRIVATE);
        safe(() -> secureKeys = new SecureKeys(prefs));
        if (secureKeys == null) secureKeys = new SecureKeys(prefs);
        safe(() -> aiEngine = new SoraAIEngine(secureKeys));
        safe(() -> blockedTotal = prefs.getLong("blocked", 0));
        safe(() -> trackersTotal = prefs.getLong("trackersBlocked", 0));
        features = new UpgradeFeatures(this);
        drop = new DropFeatures(this);

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setNavigationBarContrastEnforced(false);
            getWindow().setStatusBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        pageBox = new FrameLayout(this);
        pageBox.setBackgroundColor(Color.BLACK);
        root.addView(pageBox, new FrameLayout.LayoutParams(-1, -1));

        uiWeb = new WebView(this);
        uiWeb.setBackgroundColor(Color.rgb(5,5,7));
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
        uiWeb.setWebViewClient(new WebViewClient() {
            @Override public void onReceivedError(WebView v,
                    android.webkit.WebResourceRequest req,
                    android.webkit.WebResourceError err) {
                if (req != null && req.isForMainFrame())
                    showFallbackProblem("UI load error: " + err.getDescription());
            }
            @Override public boolean onRenderProcessGone(WebView v,
                    android.webkit.RenderProcessGoneDetail detail) {
                showFallbackProblem("UI renderer stopped — tap Retry UI");
                return true;
            }
        });
        uiWeb.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage m) {
                if (m != null && m.messageLevel() == ConsoleMessage.MessageLevel.ERROR)
                    uiDiag = m.message();
                return true;
            }
        });
        root.addView(uiWeb, new FrameLayout.LayoutParams(-1, -1));

        fullBox = new FrameLayout(this);
        fullBox.setBackgroundColor(Color.BLACK);
        fullBox.setVisibility(View.GONE);
        root.addView(fullBox, new FrameLayout.LayoutParams(-1, -1));

        buildFallback();
        setContentView(root);
        hideSystemNav();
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
        handler.postDelayed(() -> {
            if (!uiReady) showFallbackProblem(uiDiag.isEmpty()
                ? "UI is taking too long. Search here, or tap Retry UI."
                : "UI error: " + uiDiag);
        }, 5000);

        // Everything non-essential waits until the first screen is up.
        handler.postDelayed(() -> {
            safe(this::loadShieldAsync);
            safe(() -> { if (downloadEngine == null) downloadEngine =
                new DownloadEngine(this, prefs, () -> runOnUiThread(this::syncSoon)); });
            safe(this::seedDefaults);
            safe(() -> { if (bgAudioOn()) startMediaService(); });
            safe(this::scheduleHibernation);
            safe(() -> drop.refreshNotes(""));
            safe(() -> features.refreshOfflineCache(""));
            safe(this::preconnectSpeedDial);
            safe(this::scheduleDownloadPoll);
            safe(() -> drop.registerBattery());
            safe(this::prefer120Hz);
            safe(this::registerPredictiveBack);
            if (uiReady) sync();
        }, 1600);
        handler.postDelayed(() -> safe(() -> features.archiveCheck()), 4500);
        pendingAction = getIntent() == null ? null
            : getIntent().getStringExtra("soraAction");

        String intentUrl = null;
        try { intentUrl = intentUrl(getIntent()); } catch (Throwable ignored) {}
        if (intentUrl != null) {
            final String iu = intentUrl;
            safe(() -> {
                if (maybeMiniBrowser(getIntent(), iu)) { finish(); return; }
                if (!tabs.isEmpty()) loadIn(cur(), iu);
            });
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String act = intent == null ? null : intent.getStringExtra("soraAction");
        if (act != null) {
            pendingAction = act;
            if (uiReady) runPendingAction();
        }
        String url = intentUrl(intent);
        if (url != null && maybeMiniBrowser(intent, url)) return;
        if (url != null && !tabs.isEmpty()) {
            Tab t = createTab(false);
            active = tabs.indexOf(t);
            navTab = 0; screen = "webpage";
            loadIn(t, url);
        }
    }

    String intentUrl(Intent intent) {
        if (intent == null) return null;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            String text = intent.getStringExtra(Intent.EXTRA_TEXT);
            return extractUrl(text);
        }
        if (!Intent.ACTION_VIEW.equals(intent.getAction())) return null;
        Uri d = intent.getData();
        if (d == null) return null;
        String s = d.toString();
        return (s.startsWith("http://") || s.startsWith("https://")) ? s : null;
    }

    boolean miniBrowserOn() { return prefs.getBoolean("miniBrowser", false); }
    boolean autoHideBarsOn() { return prefs.getBoolean("autoHideBars", true); }

    /** External VIEW links open in the floating sheet when enabled. */
    boolean maybeMiniBrowser(Intent intent, String url) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction()))
            return false;
        if (!miniBrowserOn() || intent.getBooleanExtra("forceFull", false))
            return false;
        Intent mini = new Intent(this, MiniBrowserActivity.class)
            .putExtra("url", url);
        startActivity(mini);
        return true;
    }

    void runPendingAction() {
        if (pendingAction == null) return;
        String act = pendingAction;
        pendingAction = null;
        switch (act) {
            case "search":
                navTab = 0; screen = cur().home ? "home" : "webpage";
                evalUi("window.focusComposer && focusComposer()");
                break;
            case "voice": voiceSearch(); break;
            case "qr": qrScan(); break;
            case "incognito": toggleIncognito(); break;
            case "downloads":
                evalUi("window.switchNavTab && switchNavTab(2)");
                break;
            default: break;
        }
        refreshTabVisibility();
        sync();
    }

    /** Ask the display for its highest refresh rate (90/120Hz panels). */
    void prefer120Hz() {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                android.view.Display display = getWindowManager().getDefaultDisplay();
                android.view.Display.Mode best = null;
                for (android.view.Display.Mode m : display.getSupportedModes()) {
                    if (best == null || m.getRefreshRate() > best.getRefreshRate())
                        best = m;
                }
                if (best != null && best.getRefreshRate() > 60f) {
                    WindowManager.LayoutParams lp = getWindow().getAttributes();
                    lp.preferredDisplayModeId = best.getModeId();
                    if (Build.VERSION.SDK_INT >= 30)
                        lp.preferredRefreshRate = best.getRefreshRate();
                    getWindow().setAttributes(lp);
                }
            }
        } catch (Exception ignored) {}
    }

    /** Android 13+ predictive back, via reflection for older devices. */
    void registerPredictiveBack() {
        if (Build.VERSION.SDK_INT < 33) return;
        try {
            Class<?> cbClass = Class.forName("android.window.OnBackInvokedCallback");
            Object cb = java.lang.reflect.Proxy.newProxyInstance(
                getClassLoader(), new Class<?>[]{cbClass},
                (proxy, method, args) -> {
                    if (method.getName().equals("onBackInvoked")) handleBack();
                    return null;
                });
            backCallback = cb;
            Object dispatcher = getClass().getMethod("getOnBackInvokedDispatcher")
                .invoke(this);
            dispatcher.getClass().getMethod("registerOnBackInvokedCallback",
                int.class, cbClass).invoke(dispatcher, 0, cb);
        } catch (Exception ignored) {}
    }

    void unregisterPredictiveBack() {
        if (Build.VERSION.SDK_INT < 33 || backCallback == null) return;
        try {
            Class<?> cbClass = Class.forName("android.window.OnBackInvokedCallback");
            Object dispatcher = getClass().getMethod("getOnBackInvokedDispatcher")
                .invoke(this);
            dispatcher.getClass().getMethod("unregisterOnBackInvokedCallback",
                cbClass).invoke(dispatcher, backCallback);
        } catch (Exception ignored) {}
        backCallback = null;
    }

    static String extractUrl(String text) {
        if (text == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern
            .compile("https?://[^\\s]+").matcher(text);
        return m.find() ? m.group() : null;
    }

    /** Layer 1 blocklist loads off the UI thread; built-in hosts apply until ready. */
    void loadShieldAsync() {
        bgPool.execute(() -> {
            HashSet<String> hosts = new HashSet<>();
            java.util.List<String> patterns = new ArrayList<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(
                    getAssets().open("blocklist.txt"), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    if (line.startsWith("PATTERN ")) patterns.add(line.substring(8));
                    else hosts.add(line);
                }
            } catch (Exception ignored) {}
            shieldHosts = hosts;
            shieldPatterns = patterns;
            shieldLoaded = true;
        });
    }

    boolean shieldHost(String host) {
        return isAdHost(host) || hostMatches(shieldHosts, host);
    }

    boolean shieldPattern(String lowerUrl) {
        for (String pat : shieldPatterns)
            if (lowerUrl.contains(pat)) return true;
        return lowerUrl.contains("/ads/") || lowerUrl.contains("popunder")
            || lowerUrl.contains("/adserver") || lowerUrl.contains("/prebid");
    }

    void checkClipboard() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip()) return;
            ClipData clip = cm.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return;
            CharSequence text = clip.getItemAt(0).coerceToText(this);
            String url = extractUrl(text == null ? null : text.toString());
            if (url != null && !url.equals(lastClipboardUrl)
                    && (tabs.isEmpty() || !url.equals(cur().url))) {
                lastClipboardUrl = url;
                if (uiReady) evalUi("window.nativeClipboard && nativeClipboard("
                    + JSONObject.quote(url) + ")");
            }
        } catch (Exception ignored) {}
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
        if (barsHidden && pageVisible())
            lp.setMargins(0, statusInset, 0, navInset);
        else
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
                t.web.setVisibility(i == active || t.id == splitTabId
                    ? View.VISIBLE : View.GONE);
        }
        if (splitTabId > 0) layoutSplit();
        if (pageBox != null)
            pageBox.setVisibility(pageVisible() ? View.VISIBLE : View.GONE);
    }

    /** Visual skin only: frosted-glass style rounded surface for the native fallback. */
    GradientDrawable glassBg(int radiusDp, int fill, int stroke) {
        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{fill, Color.rgb(18,18,24)});
        d.setCornerRadius(dp(radiusDp));
        d.setStroke(Math.max(1, dp(1)), stroke);
        return d;
    }

    /** Native home shown instantly; stays usable if the HTML UI fails. */
    void buildFallback() {
        fallbackBox = new LinearLayout(this);
        fallbackBox.setOrientation(LinearLayout.VERTICAL);
        fallbackBox.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        fallbackBox.setBackgroundColor(Color.rgb(5,5,7));
        fallbackBox.setPadding(dp(24), dp(72), dp(24), dp(24));
        TextView star = new TextView(this);
        star.setText("\u2733"); star.setTextSize(44);
        star.setTextColor(Color.rgb(224,122,95));
        star.setGravity(android.view.Gravity.CENTER);
        fallbackBox.addView(star);
        TextView title = new TextView(this);
        title.setText("Sora"); title.setTextSize(40);
        title.setTextColor(Color.WHITE);
        title.setGravity(android.view.Gravity.CENTER);
        fallbackBox.addView(title);
        fallbackStatus = new TextView(this);
        String crash = prefs.getString("lastCrash", "");
        fallbackStatus.setText(crash.isEmpty() ? "Loading\u2026"
            : "Last crash saved. Search here or tap Retry UI.");
        fallbackStatus.setTextColor(Color.rgb(154,154,158));
        fallbackStatus.setTextSize(13);
        fallbackStatus.setGravity(android.view.Gravity.CENTER);
        fallbackStatus.setPadding(0, dp(10), 0, dp(18));
        fallbackBox.addView(fallbackStatus);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        fallbackInput = new EditText(this);
        fallbackInput.setHint("Search or enter URL");
        fallbackInput.setTextColor(Color.WHITE);
        fallbackInput.setHintTextColor(Color.rgb(154,154,158));
        fallbackInput.setSingleLine(true);
        fallbackInput.setBackground(glassBg(24, Color.argb(235,44,44,54), Color.argb(70,255,255,255)));
        fallbackInput.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.addView(fallbackInput, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView go = new TextView(this);
        go.setText("  Go  "); go.setTextSize(16); go.setTextColor(Color.BLACK);
        go.setBackground(glassBg(24, Color.rgb(245,244,240), Color.argb(90,255,255,255)));
        go.setPadding(dp(14), dp(12), dp(14), dp(12));
        go.setOnClickListener(v -> fallbackGo());
        row.addView(go);
        fallbackBox.addView(row, new LinearLayout.LayoutParams(-1, -2));
        TextView retry = new TextView(this);
        retry.setText("Retry UI"); retry.setTextSize(15);
        retry.setTextColor(Color.rgb(224,122,95));
        retry.setGravity(android.view.Gravity.CENTER);
        retry.setPadding(0, dp(22), 0, dp(10));
        retry.setOnClickListener(v -> {
            fallbackStatus.setText("Reloading UI\u2026");
            uiReady = false;
            if (uiWeb != null) {
                uiWeb.setVisibility(View.VISIBLE);
                safe(() -> uiWeb.clearCache(true));
                uiWeb.loadUrl("file:///android_asset/ui/index.html");
            }
            handler.postDelayed(() -> { if (!uiReady)
                showFallbackProblem("UI still not responding. Search above works."); }, 5000);
        });
        fallbackBox.addView(retry);
        root.addView(fallbackBox, new FrameLayout.LayoutParams(-1, -1));
    }

    void showFallbackProblem(String msg) {
        runOnUiThread(() -> {
            if (fallbackBox == null || uiReady) return;
            fallbackBox.setVisibility(View.VISIBLE);
            if (fallbackStatus != null) fallbackStatus.setText(msg);
        });
    }

    void fallbackGo() {
        String q = fallbackInput == null ? "" : fallbackInput.getText().toString().trim();
        if (q.isEmpty() || tabs.isEmpty()) return;
        String url = (q.startsWith("http://") || q.startsWith("https://")) ? q
            : (!q.contains(" ") && q.contains(".")) ? "https://" + q
            : SoraSearchEngine.searchUrl(q, engineId());
        if (uiWeb != null) uiWeb.setVisibility(View.GONE);
        fallbackCompact = true;
        // Shrink fallback to a top bar so the page shows underneath.
        fallbackBox.setGravity(android.view.Gravity.TOP);
        fallbackBox.setPadding(dp(12), dp(36), dp(12), dp(8));
        for (int i = 0; i < fallbackBox.getChildCount(); i++) {
            View c = fallbackBox.getChildAt(i);
            if (c instanceof TextView && i < 3) c.setVisibility(View.GONE);
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2);
        fallbackBox.setLayoutParams(lp);
        fallbackBox.setBackgroundColor(Color.argb(235, 5, 5, 7));
        loadIn(cur(), url);
        refreshTabVisibility();
    }

    /**
     * Route touches in the page area directly to the active page WebView,
     * bypassing the transparent UI WebView on top. The toolbar / composer /
     * dock zone at the bottom (232dp + nav inset) and any open UI overlay
     * keep their touches. A gesture that starts on the page stays routed to
     * the page until it ends, so scrolling never drops mid-swipe.
     */
    @Override public boolean dispatchTouchEvent(MotionEvent ev) {
        if (features != null && features.handlePinch(ev)) return true;
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            routingToPage = false;
            if (pageVisible() && !uiOverlay && cur().web != null) {
                float y = ev.getY();
                int top = statusInset + dp(60);
                int reserve = ((features != null && features.readBarVisible) ? 302 : 232)
                    + (pwPillVisible ? 76 : 0);
                int bottom = root.getHeight() - navInset - dp(reserve);
                if (imePx > 0) bottom = Math.min(bottom, root.getHeight() - imePx - dp(140));
                if (y > top && y < bottom) routingToPage = true;
            }
        }
        if (routingToPage && !tabs.isEmpty() && cur().web != null) {
            Tab target = cur();
            Tab split = tabById(splitTabId);
            if (split != null && split.web != null
                    && ev.getY() - pageBox.getTop() > pageBox.getHeight() * splitRatio + dp(34))
                target = split;
            MotionEvent copy = MotionEvent.obtain(ev);
            copy.offsetLocation(-pageBox.getLeft(),
                -pageBox.getTop() - (target == split ? split.web.getTop() : 0));
            boolean handled = target.web.dispatchTouchEvent(copy);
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
            runOnUiThread(() -> { try { handleAction(action, payload); } catch (Throwable ignored) {} });
        }
    }

    void evalUi(String js) {
        try { if (uiWeb != null) uiWeb.evaluateJavascript(js, null); }
        catch (Throwable ignored) {}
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
                if (fallbackBox != null) fallbackBox.setVisibility(View.GONE);
                if (uiWeb != null) {
                    uiWeb.setVisibility(View.VISIBLE);
                    uiWeb.setBackgroundColor(Color.TRANSPARENT);
                }
                if (lastKbDp > 0)
                    evalUi("window.nativeKeyboard && nativeKeyboard(" + lastKbDp + ")");
                sync();
                runPendingAction();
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
                aiEngine.cancel(); hybridGen.incrementAndGet();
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
            case "back":
                if (!cur().home && cur().web != null && cur().web.canGoBack())
                    cur().web.goBack();
                break;
            case "forward":
                if (!cur().home && cur().web != null && cur().web.canGoForward())
                    cur().web.goForward();
                break;
            case "goHome":
                haptic();
                cur().home = true;
                navTab = 0; screen = "home";
                refreshTabVisibility();
                sync();
                break;
            case "downloadSniffed":
                if (cur().streams.isEmpty())
                    uiToast("No video found on this page yet — play the video first");
                else showQualityPicker(new ArrayList<>(cur().streams), cur());
                break;
            case "download": {
                String url = p.optString("url", "").trim();
                if (!url.startsWith("http://") && !url.startsWith("https://"))
                    uiToast("Paste a video or page link first");
                else startUniversalDownload(url, p.optString("quality", ""));
                break;
            }
            case "downloadChoice": {
                String url = p.optString("url", "").trim();
                boolean toVault = boolVal(p, "vault", false);
                Runnable startDl = () -> {
                    if (!url.isEmpty())
                        downloadEngine.start(url, p.optString("title", ""),
                            p.optString("quality", ""), null, null, cur().url,
                            toVault);
                    uiToast(toVault
                        ? "Downloading to Private Vault 🔒"
                        : "Download started — progress in Origin Island / Tools");
                    sync();
                };
                if (toVault) features.gateVault(() -> {
                    features.vaultUnlocked = true;
                    startDl.run();
                });
                else startDl.run();
                break;
            }
            case "dlPause": downloadEngine.pause(p.optLong("id", -1)); break;
            case "dlResume": downloadEngine.resume(p.optLong("id", -1)); break;
            case "dlCancel": downloadEngine.cancel(p.optLong("id", -1)); break;
            case "dlRetry": downloadEngine.retry(p.optLong("id", -1)); break;
            case "clipboardOpen": {
                String url = p.optString("url", lastClipboardUrl);
                if (url != null && !url.isEmpty()) loadIn(cur(), url);
                break;
            }
            case "clipboardDownload": {
                String url = p.optString("url", lastClipboardUrl);
                if (url != null && !url.isEmpty()) startUniversalDownload(url, "");
                break;
            }
            case "defaultBrowser": requestDefaultBrowser(); break;
            case "dohSettings": openPrivateDnsSettings(); break;
            case "whitelistSite": toggleWhitelist(); break;
            case "splitScreen": toggleSplit(p.optLong("id", -1)); break;
            case "splitSwap": splitSwap(); break;
            case "splitClose": closeSplit(); break;
            case "burn": burnAll(); break;
            case "savePdf": savePdf(); break;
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
            case "saveProviderKey": {
                String provider = p.optString("provider", "");
                boolean ok = secureKeys.save(provider, p.optString("key", ""));
                uiToast(ok ? "Key saved securely in this app"
                    : "Paste a valid key first");
                sync();
                break;
            }
            case "clearProviderKeys":
                secureKeys.clearAll();
                uiToast("All API keys removed");
                sync();
                break;
            case "suggest": suggest(p.optString("q", ""), p.optLong("seq", 0)); break;
            case "suggestCancel": suggestGen.incrementAndGet(); break;
            case "aiCancel": aiEngine.cancel(); hybridGen.incrementAndGet(); break;
            case "compareTabs": compareTabs(); break;
            case "askAi": aiAnswer(p.optString("q", "")); break;
            case "clearCache": clearEngineCache(); break;
            case "clearAiKey":
                secureKeys.clearAll();
                uiToast("AI key removed");
                sync();
                break;
            case "clearData": clearData(); break;
            case "agent": features.agentExtract(); break;
            case "agentCommand": features.agentCommand(p.optString("cmd", "")); break;
            case "agentGate": features.agentGate(p); break;
            case "readAloud": features.readAloud(p.optString("text", "")); break;
            case "readAloudControl":
                features.readAloudControl(p.optString("action", "pause")); break;
            case "readAloudSpeed":
                features.readAloudSpeed(p.optDouble("speed", 1)); break;
            case "vaultOpen": features.vaultOpen(); break;
            case "vaultLock": features.vaultLock(); uiToast("Vault locked"); break;
            case "vaultFile":
                features.vaultFileAction(p.optString("name", ""),
                    p.optString("action", "open")); break;
            case "moveDownloadToVault":
                features.moveDownloadToVault(p.optLong("id", -1)); break;
            case "moveBookmarkToVault":
                features.moveBookmarkToVault(p.optInt("folder", -1),
                    p.optInt("index", -1)); break;
            case "translatePage":
                features.translatePage(p.optString("target", "auto")); break;
            case "translateRevert": features.translateRevert(); break;
            case "archiveTab": features.archiveTabById(p.optLong("id", -1)); break;
            case "restoreArchived": features.restoreArchived(p.optInt("index", -1)); break;
            case "deleteArchived": features.deleteArchived(p.optInt("index", -1)); break;
            case "saveOffline": features.saveOffline(); break;
            case "offlineSearch":
                features.refreshOfflineCache(p.optString("q", "")); break;
            case "offlineOpen": features.offlineOpen(p.optLong("id", -1)); break;
            case "offlineDelete": features.offlineDelete(p.optLong("id", -1)); break;
            case "dropToggle": drop.toggleDrop(); break;
            case "dropSheet": drop.showDropSheet(); break;
            case "dropSendTab": drop.sendTabToDrop(); break;
            case "dropSendClipboard": drop.sendClipboardToDrop(); break;
            case "pwFill": drop.pwFill(); break;
            case "pwGenerateFill": drop.pwGenerateFill(); break;
            case "pwSaveDecision":
                drop.pwSaveDecision(p.optString("decision", "dismiss")); break;
            case "pwAction":
                drop.pwAction(p.optLong("id", -1), p.optString("action", "")); break;
            case "pwPill": pwPillVisible = boolVal(p, "visible", false); break;
            case "clipPage": drop.clipPage(); break;
            case "noteCreate":
                drop.noteCreate(p.optString("title", ""), p.optString("body", ""));
                break;
            case "noteAction":
                drop.noteAction(p.optLong("id", -1), p.optString("action", ""));
                break;
            case "notesSearch": drop.refreshNotes(p.optString("q", "")); break;
            case "siteControls": drop.showSiteSheet(); break;
            case "siteSet": {
                Object v = p.opt("value");
                drop.siteSet(p.optString("key", ""), v);
                break;
            }
            case "clearSiteData": drop.clearSiteData(); break;
            case "devTools": drop.devOpen(); break;
            case "devSource": drop.devSource(); break;
            case "devEval": drop.devEval(p.optString("code", "")); break;
            case "backupExport": backupExport(); break;
            case "backupImport": backupImport(); break;
            default: break;
        }
    }

    void backupExport() {
        try {
            Intent in = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/octet-stream")
                .putExtra(Intent.EXTRA_TITLE, "sora-backup.sorabackup");
            startActivityForResult(in, REQ_BACKUP_EXPORT);
        } catch (Exception e) { uiToast("No file picker found"); }
    }

    void backupImport() {
        try {
            Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*");
            startActivityForResult(in, REQ_BACKUP_IMPORT);
        } catch (Exception e) { uiToast("No file picker found"); }
    }

    void loadUrlAction(JSONObject p) {
        String input = p.optString("input", "").trim();
        String engine = p.optString("engine", engineLabel());
        boolean inc = boolVal(p, "incognito", cur().incognito);
        Runnable go = () -> submitInput(input, engine);
        if (inc && !cur().incognito) {
            gateIncognito(() -> { openNewTab(true); go.run(); });
        } else {
            go.run();
        }
    }

    /** 3-way intent router: URL / AI question (hybrid) / web search. */
    void submitInput(String input, String engine) {
        String q = input == null ? "" : input.trim();
        if (q.isEmpty()) return;
        suggestGen.incrementAndGet();
        navTab = 0; screen = "webpage";
        if (SoraSearchEngine.looksLikeUrl(q)) {
            aiEngine.cancel(); hybridGen.incrementAndGet();
            loadIn(cur(), SoraSearchEngine.normalizeUrl(q));
            return;
        }
        // AI answer card is OFF by default: it appears only when the user
        // enabled it in Settings, or explicitly taps Spark / Ask Sora.
        if (aiCardOn() && SoraSearchEngine.isQuestion(q)) {
            hybridSearch(q, engineId());
            return;
        }
        aiEngine.cancel(); hybridGen.incrementAndGet();
        loadIn(cur(), SoraSearchEngine.searchUrl(q, engine));
    }

    /** Live snippets + cited streaming answer card above the results. */
    void hybridSearch(String query, String engine) {
        final int gen = hybridGen.incrementAndGet();
        loadIn(cur(), SoraSearchEngine.searchUrl(query, engine));
        uiAi("Sora AI", "Searching live sources…");
        bgPool.execute(() -> {
            java.util.List<SoraSearchEngine.Snippet> snippets =
                SoraSearchEngine.fetchSnippets(query, secureKeys,
                    () -> gen != hybridGen.get());
            if (gen != hybridGen.get()) return;
            StringBuilder prompt = new StringBuilder();
            prompt.append("Answer the question crisply using the live sources below. ")
                .append("Cite sources inline as [1], [2] matching the list. ")
                .append("If sources are thin, say so and answer from general knowledge.\n\n")
                .append("Question: ").append(query).append("\n\nSources:\n");
            JSONArray sources = new JSONArray();
            for (int i = 0; i < snippets.size(); i++) {
                SoraSearchEngine.Snippet sn = snippets.get(i);
                prompt.append("[").append(i + 1).append("] ").append(sn.title)
                    .append(" (").append(sn.url).append(")\n")
                    .append(sn.text == null ? "" : sn.text.substring(
                        0, Math.min(sn.text.length(), 700)))
                    .append("\n\n");
                try {
                    sources.put(new JSONObject().put("title",
                        sn.title == null || sn.title.isEmpty() ? sn.url : sn.title)
                        .put("url", sn.url));
                } catch (Exception ignored) {}
            }
            runOnUiThread(() -> {
                if (gen != hybridGen.get()) return;
                if (uiReady) evalUi("window.nativeAiSources && nativeAiSources("
                    + sources.toString() + "," + JSONObject.quote(query) + ")");
            });
            streamAi(prompt.toString(), "Sora AI", SoraAIEngine.Task.FAST);
        });
    }

    void suggest(String query, long seq) {
        final int gen = suggestGen.incrementAndGet();
        String q = query == null ? "" : query.trim();
        if (q.length() < 2) return;
        if (SoraSearchEngine.looksLikeUrl(q))
            webEngine.preconnect(hostOf(SoraSearchEngine.normalizeUrl(q)));
        bgPool.execute(() -> {
            java.util.List<String> sugg = SoraSearchEngine.autocomplete(q,
                () -> gen != suggestGen.get());
            if (gen != suggestGen.get() || sugg.isEmpty()) return;
            JSONArray arr = new JSONArray();
            for (String x : sugg) arr.put(x);
            runOnUiThread(() -> {
                if (gen == suggestGen.get() && uiReady)
                    evalUi("window.nativeSuggest && nativeSuggest(" + seq + ","
                        + arr.toString() + ")");
            });
        });
    }

    void preconnectSpeedDial() {
        java.util.List<String> hosts = new ArrayList<>();
        JSONArray dial = jsonArr("speedDial");
        for (int i = 0; i < dial.length(); i++) {
            JSONObject o = dial.optJSONObject(i);
            if (o != null) hosts.add(hostOf(o.optString("url", "")));
        }
        webEngine.preconnectAll(hosts);
    }

    void clearEngineCache() {
        for (Tab t : tabs) if (t.web != null) t.web.clearCache(true);
        bgPool.execute(() -> {
            deleteRecursive(getCacheDir());
            runOnUiThread(() -> {
                uiToast("Engine cache cleared");
                sync();
            });
        });
    }

    static void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRecursive(k);
        if (!f.getName().equals("WebView")) f.delete();
    }

    boolean looksLikeUrl(String q) { return SoraSearchEngine.looksLikeUrl(q); }

    String searchUrl(String query, String engine) {
        return SoraSearchEngine.searchUrl(query, engine);
    }

    String smartUrl(String q) {
        q = q.trim();
        if (looksLikeUrl(q)) return SoraSearchEngine.normalizeUrl(q);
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
            case "doh": e.putString("doh", p.optString("value", "off")); break;
            case "usSpeed": e.putBoolean("usSpeed", boolVal(p, "value", false)); break;
            case "usSkip": e.putBoolean("usSkip", boolVal(p, "value", true)); break;
            case "usReader": e.putBoolean("usReader", boolVal(p, "value", false)); break;
            case "usScrollbar": e.putBoolean("usScrollbar", boolVal(p, "value", true)); break;
            case "nano": e.putBoolean("nano", boolVal(p, "value", true)); break;
            case "incognitoLock":
                e.putBoolean("incognitoLock", boolVal(p, "value", false));
                break;
            case "forceDark": {
                boolean on = boolVal(p, "value", true);
                e.putBoolean("forceDark", on);
                e.apply();
                for (Tab t : tabs) if (t.web != null) applyForceDark(t.web, t);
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
                        t.web.getSettings().setUserAgentString(on ? DESKTOP_UA : cleanMobileUa(t.web.getSettings()));
                if (!cur().home && cur().web != null) cur().web.reload();
                uiToast("Desktop site " + (on ? "on" : "off"));
                sync();
                return;
            }
            case "turbo": {
                boolean on = boolVal(p, "value", false);
                e.putBoolean("turbo", on);
                e.apply();
                for (Tab t : tabs)
                    if (t.web != null)
                        t.web.getSettings().setLoadsImagesAutomatically(!on);
                if (on) preconnectSpeedDial();
                uiToast(on ? "Turbo Mode on — lite data + pre-connect"
                    : "Turbo Mode off");
                sync();
                return;
            }
            case "engine": {
                e.putString("engineLabel",
                    SoraSearchEngine.engineId(p.optString("value", "google")));
                break;
            }
            case "pinchSummarize":
                e.putBoolean("pinchSummarize", boolVal(p, "value", true));
                break;
            case "autoArchive": {
                String v = p.optString("value", "7d");
                if (!v.equals("never") && !v.equals("24h") && !v.equals("7d"))
                    v = "7d";
                e.putString("autoArchive", v);
                e.apply();
                features.archiveCheck();
                sync();
                return;
            }
            case "ttsLang":
                e.putString("ttsLang", p.optString("value", "auto"));
                break;
            case "translateTarget":
                e.putString("translateTarget", p.optString("value", "auto"));
                break;
            case "miniBrowser":
                e.putBoolean("miniBrowser", boolVal(p, "value", false));
                break;
            case "autoHideBars": {
                boolean on = boolVal(p, "value", true);
                e.putBoolean("autoHideBars", on);
                e.apply();
                if (!on && barsHidden) setBarsHidden(false);
                sync();
                return;
            }
            case "antiFingerprint":
                e.putBoolean("antiFingerprint", boolVal(p, "value", false));
                break;
            case "batteryVideoSaver":
                e.putBoolean("batteryVideoSaver", boolVal(p, "value", true));
                e.apply();
                drop.registerBatteryCheckOnly();
                sync();
                return;
            case "aiCard":
                e.putBoolean("aiCard", boolVal(p, "value", false));
                break;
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
            d.put("archivedTabs", features.archivedJson());
            d.put("offlineLibrary", features.offlineCache);
            d.put("notes", drop.notesCache);
            d.put("passwords", drop.passwordsMasked());
            d.put("drop", drop.dropStateJson());
            d.put("speedDial", jsonArr("speedDial"));
            JSONArray allDl = downloadEngine == null ? new JSONArray() : downloadEngine.toJson();
            JSONArray dmDl = downloadsJson();
            for (int i = 0; i < dmDl.length(); i++) allDl.put(dmDl.get(i));
            d.put("downloads", allDl);
            d.put("adsBlocked", blockedTotal);
            d.put("trackersBlocked", trackersTotal);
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
            s.put("searchEngineId", engineId());
            s.put("aiCard", aiCardOn());
            s.put("accent", prefs.getString("accentHex", "#E07A5F"));
            float _vb=prefs.getFloat("videoBlur", 3f); s.put("videoBlur", _vb==10f?3f:_vb);
            float _vd=prefs.getFloat("videoDim", 0.28f); s.put("videoDim", _vd==0.42f?0.28f:_vd);
            s.put("glassIntensity", prefs.getFloat("glassIntensity", 26f));
            s.put("bgAudio", bgAudioOn());
            s.put("doh", prefs.getString("doh", "off"));
            s.put("usSpeed", prefs.getBoolean("usSpeed", false));
            s.put("usSkip", prefs.getBoolean("usSkip", true));
            s.put("usReader", prefs.getBoolean("usReader", false));
            s.put("usScrollbar", prefs.getBoolean("usScrollbar", true));
            s.put("shieldHosts", shieldHosts.size());
            s.put("siteWhitelisted", whitelist().contains(hostOf(cur().url)));
            s.put("siteHost", hostOf(cur().url));
            s.put("splitActive", splitTabId > 0);
            s.put("aiConfigured", aiConfigured());
            s.put("keysConfigured", secureKeys.configuredJson());
            s.put("turbo", turboOn());
            s.put("pinchSummarize", features.pinchOn());
            s.put("autoArchive", features.autoArchive());
            s.put("ttsLang", prefs.getString("ttsLang", "auto"));
            s.put("translateTarget", prefs.getString("translateTarget", "auto"));
            s.put("translated", features.translated);
            s.put("miniBrowser", miniBrowserOn());
            s.put("autoHideBars", autoHideBarsOn());
            s.put("antiFingerprint", drop.antiFpOn());
            s.put("batteryVideoSaver", drop.batterySaverOn());
            int hot = 0, frozen = 0;
            for (Tab t : tabs) {
                if (t.web != null) hot++;
                else if (t.hibernated) frozen++;
            }
            s.put("hotTabs", hot);
            s.put("frozenTabs", frozen);
            s.put("ramSavedMb", TabPoolManager.ramSavedEstimateMb(frozen));
            s.put("cacheSize", SoraWebEngine.humanBytes(
                SoraWebEngine.cacheSizeBytes(this)));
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
                page.put("sniffed", !cur().streams.isEmpty());
                page.put("themeColor", cur().themeColor);
                page.put("title", cur().title);
                page.put("canGoBack", cur().web != null && cur().web.canGoBack());
                page.put("canGoForward",
                    cur().web != null && cur().web.canGoForward());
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
        enforceTabPool();
        sync();
    }

    /** Max 4 hot WebViews: freeze oldest inactive tabs beyond that. */
    void enforceTabPool() {
        java.util.List<Tab> victims = TabPoolManager.freezeCandidates(tabs,
            t -> t.web != null,
            t -> t == cur() || t.id == splitTabId,
            t -> t.lastActive);
        for (Tab v : victims) hibernate(v);
    }

    void switchTo(Tab t) {
        active = tabs.indexOf(t);
        t.lastActive = System.currentTimeMillis();
        if (t.hibernated || t.web == null) wakeTab(t);
        enforceTabPool();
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
        s.setCacheMode(t.incognito ? WebSettings.LOAD_NO_CACHE
            : SoraWebEngine.isOnline(this) ? WebSettings.LOAD_DEFAULT
            : WebSettings.LOAD_CACHE_ELSE_NETWORK);
        s.setLoadsImagesAutomatically(!turboOn());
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
        s.setUserAgentString(desktopOn() ? DESKTOP_UA : cleanMobileUa(s));
        applyForceDark(w, t);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(w, !t.incognito);
        w.setWebViewClient(new SoraClient(t));
        w.setWebChromeClient(new SoraChrome(t));
        if (!t.incognito)
            w.addJavascriptInterface(drop.new PageBridge(t), "SoraPage");
        safe(() -> drop.applySiteSettings(t));
        final int[] lastScroll = {0};
        w.setOnScrollChangeListener((v, sx, sy, osx, osy) -> {
            if (t != cur() || t.home || !autoHideBarsOn() || uiOverlay) return;
            int dy = sy - lastScroll[0];
            if (sy < dp(40)) setBarsHidden(false);
            else if (dy > dp(14)) { setBarsHidden(true); lastScroll[0] = sy; }
            else if (dy < -dp(14)) { setBarsHidden(false); lastScroll[0] = sy; }
        });
        w.setDownloadListener((url, ua, cd, mime, len) ->
            enqueueDownload(url, "", ua, cd, mime, t));
        pageBox.addView(w, new FrameLayout.LayoutParams(-1, -1));
        w.setVisibility(View.GONE);
    }

    /** Default WebView UA minus the "; wv" / "Version/x" WebView markers,
     *  so sites serve their normal mobile Chrome experience. */
    static String cleanMobileUa(WebSettings s) {
        String ua = s.getUserAgentString();
        if (ua == null || ua.isEmpty())
            return "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 "
                + "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";
        ua = ua.replace("; wv", "").replaceAll(" Version/[0-9.]+", "");
        return ua;
    }

    void applyForceDark(WebView w, Tab t) {
        boolean on = drop != null ? drop.siteDarkOn(hostOf(t == null ? null : t.url))
            : forceDarkOn();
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
        url = drop.stripTracking(url);
        if (t.hibernated || t.web == null) wakeTab(t);
        if (!t.incognito)
            t.web.getSettings().setCacheMode(SoraWebEngine.isOnline(this)
                ? WebSettings.LOAD_DEFAULT
                : WebSettings.LOAD_CACHE_ELSE_NETWORK);
        webEngine.preconnect(hostOf(url));
        t.home = false;
        t.url = url;
        t.title = hostOf(url);
        t.sniffed = "";
        t.streams.clear();
        t.lastActive = System.currentTimeMillis();
        active = tabs.indexOf(t);
        navTab = 0; screen = "webpage";
        setBarsHidden(false);
        safe(() -> drop.applySiteSettings(t));
        refreshTabVisibility();
        t.web.loadUrl(url);
        enforceTabPool();
        sync();
    }

    void setBarsHidden(boolean hide) {
        if (barsHidden == hide) return;
        barsHidden = hide;
        layoutPageBox();
        if (uiReady) evalUi("window.nativeBars && nativeBars(" + hide + ")");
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
                if (features != null) features.archiveCheck();
                handler.postDelayed(this, 60 * 1000L);
            }
        }, 60 * 1000L);
    }

    void hibernate(Tab t) {
        if (t.web == null) { t.hibernated = true; return; }
        t.state = new Bundle();
        try { t.web.saveState(t.state); } catch (Exception ignored) {}
        try {
            t.scrollY = t.web.getScrollY();
            if (t.web.getWidth() > 0 && t.web.getHeight() > 0) {
                Bitmap full = Bitmap.createBitmap(t.web.getWidth(),
                    t.web.getHeight(), Bitmap.Config.ARGB_8888);
                android.graphics.Canvas canvas = new android.graphics.Canvas(full);
                t.web.draw(canvas);
                t.thumbnail = Bitmap.createScaledBitmap(full, 180,
                    Math.max(1, 180 * full.getHeight() / full.getWidth()), true);
                full.recycle();
            }
        } catch (Exception ignored) {}
        destroyTabWeb(t);
        t.hibernated = true;
    }

    void wakeTab(Tab t) {
        t.hibernated = false;
        t.lastActive = System.currentTimeMillis();
        if (t.web == null) attachTab(t);
        if (t.state != null) {
            boolean restored = false;
            try { restored = t.web.restoreState(t.state) != null; }
            catch (Exception ignored) {}
            t.state = null;
            if (!restored && !t.home && t.url != null) t.web.loadUrl(t.url);
            if (t.scrollY > 0) {
                final int y = t.scrollY;
                t.web.postDelayed(() -> {
                    if (t.web != null) t.web.scrollTo(0, y);
                }, 600);
            }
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
            boolean media = path.endsWith(".mp4") || path.endsWith(".m3u8")
                || path.endsWith(".webm") || path.endsWith(".mpd")
                || path.endsWith(".mp3") || path.endsWith(".m4a")
                || lower.contains("videoplayback");
            if (media && !shieldHost(host)) {
                if (tab.streams.add(url)) {
                    tab.sniffed = url;
                    if (tab == cur()) runOnUiThread(MainActivity.this::syncSoon);
                }
            }
            if (req.isForMainFrame()) return null;
            if (whitelist().contains(hostOf(tab.url))) return null;
            drop.logNetwork(tab, url, false);
            boolean tracker = isTrackerHost(host);
            boolean block = (adblockOn() && (shieldHost(host) || shieldPattern(lower)))
                || (trackerOn() && tracker);
            if (!block) return null;
            if (tracker && trackerOn()) {
                trackersTotal++;
                prefs.edit().putLong("trackersBlocked", trackersTotal).apply();
            } else {
                blockedTotal++;
                prefs.edit().putLong("blocked", blockedTotal).apply();
            }
            drop.logNetwork(tab, url, true);
            runOnUiThread(MainActivity.this::syncSoon);
            return new WebResourceResponse("text/plain", "utf-8",
                new ByteArrayInputStream(new byte[0]));
        }

        @Override public boolean shouldOverrideUrlLoading(
                WebView v, WebResourceRequest req) {
            String url = req.getUrl() == null ? "" : req.getUrl().toString();
            String lower = url.toLowerCase(Locale.US);
            // Web navigation always stays inside Sora.
            if (lower.startsWith("http://") || lower.startsWith("https://")
                    || lower.startsWith("about:") || lower.startsWith("data:")
                    || lower.startsWith("blob:")) {
                String host = req.getUrl() == null ? "" : req.getUrl().getHost();
                if (req.isForMainFrame()) {
                    String stripped = drop.stripTracking(url);
                    if (!stripped.equals(url)) {
                        v.loadUrl(stripped);
                        return true;
                    }
                }
                if (req.isForMainFrame() && adblockOn() && shieldHost(host)
                        && !whitelist().contains(hostOf(tab.url))
                        && !host.equals(hostOf(tab.url))) {
                    blockedTotal++;
                    prefs.edit().putLong("blocked", blockedTotal).apply();
                    syncSoon();
                    return true; // ad redirect blocked
                }
                return false;
            }
            // Dangerous / internal schemes never leave the WebView.
            if (lower.startsWith("javascript:") || lower.startsWith("file:")
                    || lower.startsWith("content:") || lower.startsWith("view-source:"))
                return true;
            // Safe external schemes hand off to the right app.
            try {
                Intent in;
                if (lower.startsWith("intent://")) {
                    in = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                    String fallback = in.getStringExtra("browser_fallback_url");
                    if (fallback != null && fallback.startsWith("http")) {
                        v.loadUrl(fallback);
                        return true;
                    }
                } else if (lower.startsWith("tel:") || lower.startsWith("mailto:")
                        || lower.startsWith("sms:") || lower.startsWith("smsto:")
                        || lower.startsWith("geo:") || lower.startsWith("market:")) {
                    in = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                } else {
                    return true; // unknown scheme: stay put, no crash
                }
                in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(in);
            } catch (Exception e) {
                if (tab == cur()) uiToast("No app found to open that link");
            }
            return true;
        }

        @Override public void onPageStarted(WebView v, String url, Bitmap fav) {
            drop.injectAntiFingerprint(v);
            if (tab == cur()) setBarsHidden(false);
            if (!url.equals(tab.url)) { tab.sniffed = ""; tab.streams.clear(); }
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

        @Override public void onPageCommitVisible(WebView v, String url) {
            injectShieldCosmetics(v);
        }

        @Override public void onPageFinished(WebView v, String url) {
            if (tab == cur() && features != null) features.translated = false;
            tab.url = url;
            String title = v.getTitle();
            if (title != null && !title.isEmpty()) tab.title = title;
            injectShieldCosmetics(v);
            injectUserscripts(v);
            drop.injectAntiFingerprint(v);
            drop.injectPasswordWatch(tab);
            extractThemeColor(v, tab);
            extractDomStreams(v, tab);
            if (drop.siteDarkOn(hostOf(url))) injectForceDarkCss(v);
            if (!tab.incognito && url != null && url.startsWith("http"))
                addHistory(tab.title, url);
            if (tab == cur()) syncSoon();
        }

        @Override public void onReceivedError(WebView v, WebResourceRequest req,
                android.webkit.WebResourceError err) {
            if (req.isForMainFrame() && tab == cur())
                uiToast("Page failed to load — check connection");
        }

        @Override public boolean onRenderProcessGone(WebView v,
                android.webkit.RenderProcessGoneDetail detail) {
            // Heavy page killed the renderer: rebuild this tab, never crash Sora.
            runOnUiThread(() -> {
                String url = tab.url;
                destroyTabWeb(tab);
                tab.hibernated = false;
                tab.state = null;
                attachTab(tab);
                if (!tab.home && url != null) tab.web.loadUrl(url);
                refreshTabVisibility();
                if (tab == cur()) uiToast("Page renderer recovered — tab reloaded");
                syncSoon();
            });
            return true;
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

        @Override public boolean onConsoleMessage(ConsoleMessage msg) {
            drop.logConsole(tab, msg.messageLevel() + ": " + msg.message()
                + " (" + msg.sourceId() + ":" + msg.lineNumber() + ")");
            return true;
        }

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
            if (!userGesture && adblockOn()
                    && !whitelist().contains(hostOf(tab.url))) {
                blockedTotal++;
                prefs.edit().putLong("blocked", blockedTotal).apply();
                syncSoon();
                return false; // pop-under / auto popup blocked
            }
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
            fullBox.addView(new GestureView(), new FrameLayout.LayoutParams(-1, -1));
            fullBox.setVisibility(View.VISIBLE);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            refreshTabVisibility();
        }

        @Override public void onHideCustomView() {
            hideCustomView();
        }

        @Override public void onPermissionRequest(PermissionRequest req) {
            String host = hostOf(tab.url);
            for (String r : req.getResources()) {
                String key = PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)
                    ? "mic" : PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)
                    ? "camera" : null;
                if (key != null && drop.siteStr(host, key, "ask").equals("block")) {
                    req.deny();
                    return;
                }
            }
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
            String geo = drop.siteStr(hostOf(origin), "geo", "ask");
            if (geo.equals("allow")) { cb.invoke(origin, true, false); return; }
            if (geo.equals("block")) { cb.invoke(origin, false, false); return; }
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
                if ((hasActiveDownload() || (downloadEngine != null && downloadEngine.hasActive())) && !uiOverlay) sync();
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

    static final String READABILITY_JS =
        "(function(max){var clone=document.body?document.body.cloneNode(true):null;"
        + "if(!clone)return '';"
        + "clone.querySelectorAll('script,style,nav,header,footer,aside,form,"
        + "iframe,[class*=\"ad-\"],[class*=\"advert\"],[class*=\"cookie\"],"
        + "[class*=\"newsletter\"],[class*=\"popup\"]').forEach(function(e){e.remove()});"
        + "var a=clone.querySelector('article')||clone.querySelector('main')||clone;"
        + "var t=(a.innerText||'').replace(/\\n{3,}/g,'\\n\\n').trim();"
        + "return t.substring(0,max)})(";

    void extractPageText(int maxChars, ValueCallback<String> cb) {
        Tab t = cur();
        if (t.home || t.web == null) { cb.onReceiveValue(""); return; }
        t.web.evaluateJavascript(READABILITY_JS + maxChars + ")",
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
        in.putExtra("mode", "media");
        in.putExtra("title", "Sora background audio");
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

    boolean aiConfigured() { return secureKeys.hasAnyAi(); }

    void saveAiKey(String key) {
        String k = key == null ? "" : key.trim();
        if (k.isEmpty()) { uiToast("Paste an API key first"); return; }
        String provider = k.startsWith("gsk_") ? SecureKeys.GROQ
            : k.startsWith("sk-or") ? SecureKeys.OPENROUTER : SecureKeys.GEMINI;
        uiToast(secureKeys.save(provider, k)
            ? "AI key saved securely in this app"
            : "Could not save the AI key securely");
        sync();
    }

    void aiNotConfigured() {
        uiAi("Sora AI — NOT CONFIGURED",
            "Add your own Groq, Gemini or OpenRouter API key in Settings → "
            + "API Keys & Engine. Keys stay encrypted in this app only.");
    }

    /** Streaming answer into the Liquid Glass AI card, token by token. */
    void streamAi(String prompt, String title, SoraAIEngine.Task task) {
        uiAi(title, "");
        aiEngine.stream(prompt, task, new SoraAIEngine.Listener() {
            @Override public void onProvider(String label) {
                runOnUiThread(() -> {
                    if (uiReady) evalUi("window.onSoraAIProvider && onSoraAIProvider("
                        + JSONObject.quote(label) + ")");
                });
            }
            @Override public void onToken(String token) {
                runOnUiThread(() -> {
                    if (uiReady) evalUi("window.onSoraAIStream && onSoraAIStream("
                        + JSONObject.quote(token) + ")");
                });
            }
            @Override public void onDone(String label) {
                runOnUiThread(() -> {
                    if (uiReady) evalUi("window.onSoraAIDone && onSoraAIDone("
                        + JSONObject.quote(label) + ")");
                });
            }
            @Override public void onError(String message) {
                runOnUiThread(() -> uiAi(title, message));
            }
        });
    }

    void aiAnswer(String query) {
        streamAi("Answer this question clearly and concisely. "
            + "Use short paragraphs or bullets where helpful.\n\nQuestion: " + query,
            "Sora AI", SoraAIEngine.Task.FAST);
    }

    void spark() {
        if (cur().home || cur().web == null) {
            uiToast("Open a page first, then tap ✦");
            return;
        }
        extractPageText(12000, text -> {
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
            streamAi("Summarize this web page in 3-4 short bullet points. "
                + "Only use what is in the text.\n\n" + body,
                "Sora AI summary", SoraAIEngine.Task.LONG);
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
                extractPageText(12000, text -> streamAi(
                    "Answer the question using only this web page text. "
                    + "If the page does not contain the answer, say so.\n\n"
                    + "Question: " + q + "\n\nPage text:\n"
                    + (text == null ? "" : text),
                    "Ask Sora", SoraAIEngine.Task.LONG));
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
                String prompt = translate
                    ? "Translate this text: if it is Hindi (Devanagari or Hinglish) "
                        + "translate to English, otherwise translate to Hindi. "
                        + "Reply with only the translation.\n\n" + selected
                    : "Explain this selected text clearly and concisely:\n\n" + selected;
                streamAi(prompt, translate ? "Translate" : "Ask Sora",
                    SoraAIEngine.Task.FAST);
            });
    }

    /** Compare current tab with the next open page tab. */
    void compareTabs() {
        Tab first = cur();
        Tab second = null;
        for (Tab t : tabs)
            if (t != first && !t.home && t.web != null) { second = t; break; }
        if (first.home || first.web == null || second == null) {
            uiToast("Open two pages first, then Compare Tabs");
            return;
        }
        final Tab other = second;
        extractPageText(12000, textA -> {
            other.web.evaluateJavascript(READABILITY_JS + "12000)", v -> {
                String textB = decodeJsString(v);
                streamAi("Compare these two web pages: what each covers, key "
                    + "differences, and which is more useful for what. Short bullets.\n\n"
                    + "Page A (" + first.title + "):\n" + textA
                    + "\n\nPage B (" + other.title + "):\n" + textB,
                    "Compare Tabs", SoraAIEngine.Task.LONG);
            });
        });
    }

    // ---------------------------------------------------- shield cosmetics

    void injectShieldCosmetics(WebView v) {
        if (!adblockOn() && !cookieBlockOn()) return;
        String js = "(function(){"
            + "var css='ins.adsbygoogle,[id^=\"google_ads\"],[class*=\"ad-banner\"],"
            + "[class*=\"advert\"],[class*=\"sponsored\"],.taboola,.outbrain,[data-ad],"
            + "[data-ad-slot],[id*=\"taboola\"],[class*=\"sticky-ad\"],[class*=\"ad-sticky\"],"
            + "iframe[src*=\"doubleclick\"],iframe[src*=\"googlesyndication\"],"
            + "iframe[src*=\"amazon-adsystem\"]{display:none!important;height:0!important;"
            + "min-height:0!important;visibility:hidden!important}';"
            + (cookieBlockOn()
                ? "css+='[class*=\"cookie-banner\"],[id*=\"cookie-banner\"],"
                  + "[class*=\"consent-banner\"],[id*=\"consent\"],[class*=\"gdpr\"],"
                  + "#onetrust-banner-sdk,.qc-cmp2-container{display:none!important}';"
                : "")
            + "function apply(){var s=document.getElementById('sora-css');"
            + "if(!s){s=document.createElement('style');s.id='sora-css';"
            + "(document.head||document.documentElement).appendChild(s)}s.textContent=css;"
            // cookie accept click + anti-adblock overlay cleanup
            + "document.querySelectorAll('button,a').forEach(function(b){"
            + "var t=(b.innerText||'').trim().toLowerCase();"
            + "if(t==='accept all'||t==='accept cookies'||t==='i agree'||t==='got it')"
            + "try{b.click()}catch(e){}});"
            + "document.querySelectorAll('div,section').forEach(function(d){"
            + "var t=(d.innerText||'').toLowerCase();"
            + "if(t.length<400&&(t.includes('disable your adblocker')"
            + "||t.includes('disable ad blocker')||t.includes('turn off your adblock'))){"
            + "d.style.display='none';"
            + "document.documentElement.style.overflow='auto';"
            + "document.body.style.overflow='auto';"
            + "document.body.style.filter='none';}});}"
            + "apply();"
            + "if(!window.__soraObs){window.__soraObs=new MutationObserver(function(){"
            + "clearTimeout(window.__soraT);window.__soraT=setTimeout(apply,350)});"
            + "window.__soraObs.observe(document.documentElement,"
            + "{childList:true,subtree:true})}"
            + "})()";
        v.evaluateJavascript(js, null);
    }

    void injectUserscripts(WebView v) {
        StringBuilder js = new StringBuilder("(function(){");
        if (prefs.getBoolean("usSpeed", false))
            js.append("document.querySelectorAll('video').forEach(function(m){m.playbackRate=2});");
        if (prefs.getBoolean("usSkip", true))
            js.append("setInterval(function(){"
                + "document.querySelectorAll('.ytp-skip-ad-button,.ytp-ad-skip-button,"
                + "button[class*=\"skip\"]').forEach(function(b){try{b.click()}catch(e){}});"
                + "document.querySelectorAll('tp-yt-paper-dialog,ytd-popup-container')"
                + ".forEach(function(d){var t=(d.innerText||'').toLowerCase();"
                + "if(t.includes('video paused')||t.includes('still watching'))"
                + "d.style.display='none'});},1500);");
        if (prefs.getBoolean("usReader", false))
            // Clean overlay reader: removes clutter overlays only, no paywall bypass.
            js.append("document.querySelectorAll('[class*=\"newsletter\"],"
                + "[class*=\"subscribe-modal\"],[class*=\"popup-overlay\"]')"
                + ".forEach(function(d){d.style.display='none'});"
                + "document.body.style.overflow='auto';");
        if (prefs.getBoolean("usScrollbar", true))
            js.append("var s=document.createElement('style');"
                + "s.textContent='::-webkit-scrollbar{width:4px;height:4px}"
                + "::-webkit-scrollbar-thumb{background:rgba(255,255,255,.28);border-radius:99px}"
                + "::-webkit-scrollbar-track{background:transparent}';"
                + "document.documentElement.appendChild(s);");
        js.append("})()");
        v.evaluateJavascript(js.toString(), null);
    }

    void extractThemeColor(WebView v, Tab tab) {
        v.evaluateJavascript(
            "(function(){var m=document.querySelector('meta[name=\"theme-color\"]');"
            + "if(m&&m.content)return m.content;"
            + "return document.body?getComputedStyle(document.body).backgroundColor:''})()",
            val -> {
                String c = decodeJsString(val).trim();
                if (!c.isEmpty() && !c.equals(tab.themeColor)) {
                    tab.themeColor = c;
                    if (tab == cur() && uiReady)
                        evalUi("window.nativeThemeColor && nativeThemeColor("
                            + JSONObject.quote(c) + ")");
                }
            });
    }

    void extractDomStreams(WebView v, Tab tab) {
        v.evaluateJavascript(
            "(function(){var out=[];"
            + "document.querySelectorAll('video,source').forEach(function(e){"
            + "var s=e.currentSrc||e.src;if(s)out.push(s)});"
            + "var og=document.querySelector('meta[property=\"og:video\"],"
            + "meta[property=\"og:video:url\"],meta[name=\"twitter:player:stream\"]');"
            + "if(og&&og.content)out.push(og.content);"
            + "return out.join('\\n')})()",
            val -> {
                String text = decodeJsString(val);
                boolean changed = false;
                for (String u : text.split("\n")) {
                    u = u.trim();
                    if ((u.startsWith("http")) && tab.streams.add(u)) changed = true;
                }
                if (changed && tab == cur()) syncSoon();
            });
    }

    // ------------------------------------------- universal video downloader

    boolean isDirectMedia(String url) {
        String l = url.toLowerCase(Locale.US);
        int q = l.indexOf('?');
        String path = q >= 0 ? l.substring(0, q) : l;
        return path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".mkv")
            || path.endsWith(".mp3") || path.endsWith(".m4a")
            || path.endsWith(".m3u8") || path.endsWith(".mpd");
    }

    void startUniversalDownload(String url, String quality) {
        if (isDirectMedia(url)) {
            downloadEngine.start(url, DownloadEngine.fileNameOf(url), quality,
                null, null, cur().url);
            uiToast("Download started — progress in Origin Island / Tools");
            sync();
        } else {
            uiToast("Finding video streams on that page…");
            sniffPage(url, quality);
        }
    }

    /** Stage 2: hidden headless WebView sniffer. */
    void sniffPage(String url, String quality) {
        if (snifferWeb != null) {
            try { root.removeView(snifferWeb); snifferWeb.destroy(); } catch (Exception ignored) {}
        }
        Tab probe = new Tab(-99, false);
        probe.url = url;
        WebView w = new WebView(this);
        snifferWeb = w;
        snifferForTab = probe;
        w.setVisibility(View.INVISIBLE);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        if (desktopOn()) s.setUserAgentString(DESKTOP_UA);
        w.setWebViewClient(new SoraClient(probe) {
            @Override public void onPageFinished(WebView v, String u) {
                super.onPageFinished(v, u);
                handler.postDelayed(() -> finishSniff(probe, url, quality), 3500);
            }
        });
        root.addView(w, new FrameLayout.LayoutParams(1, 1));
        w.loadUrl(url);
        handler.postDelayed(() -> {
            if (snifferWeb == w) finishSniff(probe, url, quality);
        }, 15000);
    }

    void finishSniff(Tab probe, String pageUrl, String quality) {
        if (snifferWeb == null) return;
        WebView w = snifferWeb;
        extractDomStreams(w, probe);
        handler.postDelayed(() -> {
            if (snifferWeb != w) return;
            snifferWeb = null;
            try { root.removeView(w); w.destroy(); } catch (Exception ignored) {}
            java.util.List<String> streams = new ArrayList<>();
            for (String u : probe.streams)
                if (!u.startsWith("blob:")) streams.add(u);
            if (streams.isEmpty()) {
                uiToast("No downloadable video found on that page — "
                    + "it may be DRM-protected or need login");
            } else if (streams.size() == 1 && quality != null && !quality.isEmpty()) {
                downloadEngine.start(streams.get(0),
                    DownloadEngine.fileNameOf(streams.get(0)), quality,
                    null, null, pageUrl);
                uiToast("Download started");
                sync();
            } else {
                showQualityPicker(streams, probe);
            }
        }, 600);
    }

    void showQualityPicker(java.util.List<String> streams, Tab tab) {
        try {
            JSONArray arr = new JSONArray();
            for (String u : streams) {
                JSONObject o = new JSONObject();
                o.put("url", u);
                o.put("title", DownloadEngine.fileNameOf(u));
                String l = u.toLowerCase(Locale.US);
                o.put("kind", l.contains(".m3u8") ? "HLS stream"
                    : l.contains(".mpd") ? "DASH stream"
                    : l.contains(".mp3") || l.contains(".m4a") ? "Audio" : "Video");
                arr.put(o);
            }
            if (uiReady) evalUi("window.nativeQuality && nativeQuality(" + arr + ")");
            else downloadEngine.start(streams.get(0),
                DownloadEngine.fileNameOf(streams.get(0)), "", null, null, tab.url);
        } catch (Exception ignored) {}
    }

    // ---------------------------------------------- default browser / DoH

    void requestDefaultBrowser() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = (RoleManager) getSystemService(Context.ROLE_SERVICE);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_BROWSER)) {
                    if (rm.isRoleHeld(RoleManager.ROLE_BROWSER)) {
                        uiToast("Sora is already your default browser");
                        return;
                    }
                    startActivity(rm.createRequestRoleIntent(RoleManager.ROLE_BROWSER));
                    return;
                }
            }
            startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
            } catch (Exception ignored) {
                uiToast("Open phone Settings → Apps → Default apps → Browser");
            }
        }
    }

    void openPrivateDnsSettings() {
        String doh = prefs.getString("doh", "off");
        String host = "adguard".equals(doh) ? "dns.adguard-dns.com"
            : "cloudflare".equals(doh) ? "one.one.one.one" : "";
        uiToast(host.isEmpty()
            ? "WebView uses the phone DNS — pick AdGuard/Cloudflare first"
            : "Set Private DNS hostname to " + host
                + " (WebView cannot do per-app DoH by itself)");
        try {
            Intent in = new Intent("android.settings.PRIVATE_DNS_SETTINGS");
            startActivity(in);
        } catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS)); }
            catch (Exception ignored) {}
        }
    }

    void toggleWhitelist() {
        String host = hostOf(cur().url);
        if (host.isEmpty()) { uiToast("Open a site first"); return; }
        HashSet<String> wl = whitelist();
        boolean added = wl.add(host);
        if (!added) wl.remove(host);
        prefs.edit().putString("whitelist", String.join(",", wl)).apply();
        uiToast(added ? "Shield off for " + host : "Shield on for " + host);
        if (cur().web != null) cur().web.reload();
        sync();
    }

    // ------------------------------------------------------------ split screen

    void toggleSplit(long id) {
        if (splitTabId > 0) { closeSplit(); return; }
        Tab other = id > 0 ? tabById(id) : null;
        if (other == null || other == cur()) {
            for (Tab t : tabs) if (t != cur() && !t.home) { other = t; break; }
        }
        if (other == null) {
            other = createTab(cur().incognito);
            uiToast("Split screen: second tab opened below");
        }
        if (other.hibernated || other.web == null) wakeTab(other);
        splitTabId = other.id;
        splitRatio = 0.5f;
        navTab = 0; screen = "webpage";
        if (cur().home) loadIn(cur(), "https://www.google.com");
        refreshTabVisibility();
        layoutSplit();
        sync();
    }

    void closeSplit() {
        splitTabId = -1;
        if (splitDivider != null) splitDivider.setVisibility(View.GONE);
        layoutSplit();
        refreshTabVisibility();
        sync();
    }

    void splitSwap() {
        Tab other = tabById(splitTabId);
        if (other == null) return;
        long oldActive = cur().id;
        active = tabs.indexOf(other);
        splitTabId = oldActive;
        refreshTabVisibility();
        layoutSplit();
        sync();
    }

    void layoutSplit() {
        if (pageBox == null || tabs.isEmpty()) return;
        int h = pageBox.getHeight();
        if (h <= 0) h = root.getHeight() - statusInset - navInset - dp(128);
        Tab top = cur();
        Tab bottom = tabById(splitTabId);
        if (bottom == null || bottom.web == null) {
            if (top.web != null)
                top.web.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
            return;
        }
        int topH = (int) (h * splitRatio);
        if (top.web != null)
            top.web.setLayoutParams(new FrameLayout.LayoutParams(-1, topH));
        FrameLayout.LayoutParams blp =
            new FrameLayout.LayoutParams(-1, h - topH - dp(34));
        blp.topMargin = topH + dp(34);
        bottom.web.setLayoutParams(blp);
        bottom.web.setVisibility(View.VISIBLE);
        ensureDivider(topH);
    }

    void ensureDivider(int topH) {
        if (splitDivider == null) {
            splitDivider = new FrameLayout(this);
            splitDivider.setBackgroundColor(Color.parseColor("#1C1C1E"));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER);
            TextView grip = new TextView(this);
            grip.setText("—  Split  —");
            grip.setTextColor(Color.parseColor("#F5F4F0"));
            grip.setTextSize(11);
            row.addView(grip);
            TextView swap = new TextView(this);
            swap.setText("  ⇅ Swap  ");
            swap.setTextColor(Color.parseColor("#FFD84D"));
            swap.setTextSize(12);
            swap.setOnClickListener(v -> splitSwap());
            row.addView(swap);
            TextView close = new TextView(this);
            close.setText("  ✕ Close  ");
            close.setTextColor(Color.parseColor("#FCA5A5"));
            close.setTextSize(12);
            close.setOnClickListener(v -> closeSplit());
            row.addView(close);
            splitDivider.addView(row, new FrameLayout.LayoutParams(-1, -1));
            splitDivider.setOnTouchListener((v, ev) -> {
                if (ev.getAction() == MotionEvent.ACTION_MOVE) {
                    float y = ev.getRawY() - pageBox.getTop() - statusInset;
                    int h = pageBox.getHeight();
                    if (h > 0) {
                        splitRatio = Math.max(0.2f, Math.min(0.8f, y / h));
                        layoutSplit();
                    }
                }
                return true;
            });
            pageBox.addView(splitDivider);
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, dp(34));
        lp.topMargin = topH;
        splitDivider.setLayoutParams(lp);
        splitDivider.setVisibility(View.VISIBLE);
        splitDivider.bringToFront();
    }

    // ------------------------------------------------------------------- burn

    void burnAll() {
        aiEngine.cancel(); hybridGen.incrementAndGet();
        haptic();
        if (uiReady) evalUi("window.nativeBurn && nativeBurn()");
        closeSplit();
        for (Tab t : new ArrayList<>(tabs)) destroyTabWeb(t);
        tabs.clear();
        prefs.edit().remove("history").apply();
        CookieManager cm = CookieManager.getInstance();
        cm.removeAllCookies(null);
        cm.flush();
        WebStorage.getInstance().deleteAllData();
        Tab fresh = createTab(false);
        active = tabs.indexOf(fresh);
        navTab = 0; screen = "home";
        refreshTabVisibility();
        uiToast("Burned — all tabs, cache, cookies and history cleared");
        sync();
    }

    // -------------------------------------------------------------------- PDF

    void savePdf() {
        Tab t = cur();
        if (t.home || t.web == null) { uiToast("Open a page first"); return; }
        uiToast("Saving page as PDF…");
        final WebView web = t.web;
        final String title = t.title;
        // Render the WebView into a multi-page PDF off the UI thread snapshot.
        int width = Math.max(320, web.getWidth());
        int contentH = Math.max(web.getHeight(),
            (int) (web.getContentHeight() * getResources().getDisplayMetrics().density));
        android.graphics.pdf.PdfDocument doc = new android.graphics.pdf.PdfDocument();
        int pageH = (int) (width * 1.414f); // A4 ratio
        int pages = Math.max(1, Math.min(30, (contentH + pageH - 1) / pageH));
        for (int i = 0; i < pages; i++) {
            android.graphics.pdf.PdfDocument.PageInfo info =
                new android.graphics.pdf.PdfDocument.PageInfo.Builder(width, pageH, i).create();
            android.graphics.pdf.PdfDocument.Page page = doc.startPage(info);
            android.graphics.Canvas canvas = page.getCanvas();
            canvas.drawColor(Color.WHITE);
            canvas.translate(0, -i * pageH);
            web.draw(canvas);
            doc.finishPage(page);
        }
        bgPool.execute(() -> {
            try {
                File tmp = new File(getCacheDir(), "sora-page.pdf");
                try (FileOutputStream out = new FileOutputStream(tmp)) {
                    doc.writeTo(out);
                }
                doc.close();
                publishPdf(tmp, title);
            } catch (Exception e) {
                try { doc.close(); } catch (Exception ignored) {}
                runOnUiThread(() -> uiToast("PDF failed: " + e.getMessage()));
            }
        });
    }

    void publishPdf(File tmp, String title) {
        try {
            String name = DownloadEngine.sanitize(
                (title == null || title.isEmpty() ? "Sora page" : title)) + ".pdf";
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                v.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                v.put(MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/Sora/PDFs");
                v.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri uri = getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                try (java.io.FileInputStream in = new java.io.FileInputStream(tmp);
                     OutputStream out = getContentResolver().openOutputStream(uri)) {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
                v.clear();
                v.put(MediaStore.Downloads.IS_PENDING, 0);
                getContentResolver().update(uri, v, null, null);
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), "Sora/PDFs");
                dir.mkdirs();
                DownloadEngine.copyFile(tmp, new File(dir, name));
            }
            runOnUiThread(() -> uiToast("PDF saved to Downloads/Sora/PDFs"));
        } catch (Exception e) {
            runOnUiThread(() -> uiToast("PDF save failed: " + e.getMessage()));
        }
    }

    // ------------------------------------------------------- fullscreen gestures

    /** MX-style gesture layer over fullscreen web video. */
    class GestureView extends FrameLayout {
        float downX, downY, startBright, startVol;
        long downTime, lastTapTime;
        float lastTapX;
        boolean gesturing = false, longPressed = false;
        final Handler gh = new Handler(Looper.getMainLooper());
        final Runnable longPressRun = () -> {
            longPressed = true;
            videoJs("m.playbackRate=2");
            showGestureLabel("2× speed");
        };
        TextView label;

        GestureView() {
            super(MainActivity.this);
            label = new TextView(MainActivity.this);
            label.setTextColor(Color.WHITE);
            label.setTextSize(15);
            label.setPadding(dp(16), dp(8), dp(16), dp(8));
            label.setBackgroundColor(Color.argb(140, 0, 0, 0));
            label.setVisibility(View.GONE);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2);
            lp.gravity = android.view.Gravity.CENTER;
            addView(label, lp);
        }

        void showGestureLabel(String text) {
            label.setText(text);
            label.setVisibility(View.VISIBLE);
            gh.removeCallbacksAndMessages(null);
            gh.postDelayed(() -> label.setVisibility(View.GONE), 700);
        }

        void videoJs(String body) {
            if (!tabs.isEmpty() && cur().web != null)
                cur().web.evaluateJavascript(
                    "document.querySelectorAll('video').forEach(function(m){" + body + "})",
                    null);
        }

        @Override public boolean dispatchTouchEvent(MotionEvent ev) {
            int action = ev.getActionMasked();
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getX(); downY = ev.getY();
                    downTime = System.currentTimeMillis();
                    gesturing = false; longPressed = false;
                    WindowManager.LayoutParams lp = getWindow().getAttributes();
                    startBright = lp.screenBrightness < 0 ? 0.5f : lp.screenBrightness;
                    startVol = am.getStreamVolume(AudioManager.STREAM_MUSIC);
                    gh.postDelayed(longPressRun, 450);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = ev.getX() - downX;
                    float dy = ev.getY() - downY;
                    if (Math.abs(dy) > dp(24) && Math.abs(dy) > Math.abs(dx)) {
                        gesturing = true;
                        gh.removeCallbacks(longPressRun);
                        float frac = -dy / Math.max(1, getHeight());
                        if (downX < getWidth() / 2f) {
                            float b = Math.max(0.02f, Math.min(1f, startBright + frac));
                            WindowManager.LayoutParams wlp = getWindow().getAttributes();
                            wlp.screenBrightness = b;
                            getWindow().setAttributes(wlp);
                            showGestureLabel("Brightness " + Math.round(b * 100) + "%");
                        } else {
                            int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                            int vol = Math.round(Math.max(0,
                                Math.min(max, startVol + frac * max)));
                            am.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0);
                            showGestureLabel("Volume " + Math.round(vol * 100f / max) + "%");
                        }
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    gh.removeCallbacks(longPressRun);
                    if (longPressed) {
                        videoJs("m.playbackRate=1");
                        longPressed = false;
                        return true;
                    }
                    long now = System.currentTimeMillis();
                    if (!gesturing && now - downTime < 300) {
                        if (now - lastTapTime < 350
                                && Math.abs(ev.getX() - lastTapX) < dp(80)) {
                            boolean right = ev.getX() > getWidth() / 2f;
                            videoJs("m.currentTime+=" + (right ? "10" : "-10"));
                            showGestureLabel(right ? "+10s" : "-10s");
                            lastTapTime = 0;
                        } else {
                            lastTapTime = now;
                            lastTapX = ev.getX();
                            // Single tap: forward to video controls after delay.
                            final MotionEvent copy = MotionEvent.obtain(ev);
                            gh.postDelayed(() -> {
                                if (lastTapTime != 0 && customView != null)
                                    customView.dispatchTouchEvent(copy);
                                copy.recycle();
                            }, 360);
                        }
                    }
                    return true;
                }
                default:
                    return true;
            }
        }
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
        } else if (req == REQ_BACKUP_EXPORT && res == RESULT_OK && data != null
                && data.getData() != null) {
            drop.writeBackup(data.getData());
        } else if (req == REQ_BACKUP_IMPORT && res == RESULT_OK && data != null
                && data.getData() != null) {
            drop.readBackup(data.getData());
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

    @Override public void onBackPressed() { handleBack(); }

    void handleBack() {
        if (features != null && features.vaultViewerOpen) {
            features.closeVaultViewer(); return;
        }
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
        } else if (barsHidden) {
            setBarsHidden(false);
        } else {
            finish();
        }
    }

    /** MediaService notification / MediaSession delegate. */
    public void readAloudControl(String action) {
        runOnUiThread(() -> {
            if (features != null) features.readAloudControl(action);
        });
    }

    @Override protected void onPause() {
        safe(() -> { if (features != null) features.vaultLock(); });
        if (uiReady) evalUi("window.nativeVisibility && nativeVisibility(false)");
        safe(() -> {
            if (!bgAudioOn())
                for (Tab t : tabs) if (t.web != null) t.web.onPause();
        });
        super.onPause();
    }

    /** Hide the system gesture/navigation bar so no white line or extra
        strip sits below the dock; swipe from edge reveals it transiently. */
    void hideSystemNav() {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController c = getWindow().getInsetsController();
                if (c != null) {
                    c.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    c.hide(WindowInsets.Type.navigationBars());
                }
            } else if (root != null) {
                root.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
        } catch (Throwable ignored) {}
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemNav();
    }

    @Override protected void onResume() {
        super.onResume();
        hideSystemNav();
        safe(() -> {
            if (features != null && !features.vaultUnlocked && uiReady)
                evalUi("window.closeVaultSheet && closeVaultSheet()");
        });
        safe(() -> { for (Tab t : tabs) if (t.web != null) t.web.onResume(); });
        safe(() -> { if (uiWeb != null) uiWeb.onResume(); });
        if (uiReady) evalUi("window.nativeVisibility && nativeVisibility(true)");
        safe(() -> { if (drop != null) drop.registerBatteryCheckOnly(); });
        handler.postDelayed(() -> safe(this::checkClipboard), 600);
    }

    @Override protected void onDestroy() {
        unregisterPredictiveBack();
        if (drop != null) drop.destroy();
        if (aiEngine != null) aiEngine.cancel();
        bgPool.shutdownNow();
        if (features != null) features.destroyTts();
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
