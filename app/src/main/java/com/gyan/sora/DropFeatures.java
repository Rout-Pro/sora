package com.gyan.sora;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.Environment;
import android.provider.MediaStore;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.text.InputType;
import android.util.Base64;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.widget.EditText;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Sora 3.4 pack: Sora Drop (local Wi-Fi), encrypted password vault,
 * Notes/web clipper, per-site controls, DevTools, backup/restore,
 * anti-fingerprinting and battery-aware background video.
 * Heavy work (HTTP server, crypto, SQLite, file I/O) runs off the UI thread.
 */
class DropFeatures {
    final MainActivity a;
    final ExecutorService pool = Executors.newCachedThreadPool();
    DropFeatures(MainActivity a) { this.a = a; }

    // ============================================================ Sora Drop
    volatile ServerSocket dropSocket;
    volatile boolean dropRunning = false;
    String dropPin = "";
    String dropUrl = "";
    final SecureRandom random = new SecureRandom();

    boolean dropOn() { return dropRunning; }

    void toggleDrop() { if (dropRunning) stopDrop(); else startDrop(); }

    void startDrop() {
        if (dropRunning) { showDropSheet(); return; }
        pool.execute(() -> {
            try {
                String ip = wifiIp();
                if (ip == null) {
                    a.runOnUiThread(() -> a.uiToast(
                        "Sora Drop needs Wi-Fi — connect to the same Wi-Fi as your PC"));
                    return;
                }
                ServerSocket ss;
                try { ss = new ServerSocket(8787); }
                catch (Exception e) { ss = new ServerSocket(0); }
                dropSocket = ss;
                dropPin = String.format(Locale.US, "%04d", random.nextInt(10000));
                dropUrl = "http://" + ip + ":" + ss.getLocalPort();
                dropRunning = true;
                a.runOnUiThread(() -> { showDropSheet(); a.sync(); });
                while (dropRunning) {
                    Socket s = ss.accept();
                    pool.execute(() -> handleDropClient(s));
                }
            } catch (Exception e) {
                dropRunning = false;
                if (dropSocket != null && !dropSocket.isClosed())
                    a.runOnUiThread(() -> a.uiToast("Sora Drop failed: " + e.getMessage()));
            }
        });
    }

    void stopDrop() {
        dropRunning = false;
        try { if (dropSocket != null) dropSocket.close(); } catch (Exception ignored) {}
        dropSocket = null;
        a.uiToast("Sora Drop off");
        a.sync();
    }

    String wifiIp() {
        try {
            List<NetworkInterface> ifs =
                Collections.list(NetworkInterface.getNetworkInterfaces());
            String fallback = null;
            for (NetworkInterface ni : ifs) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
                    if (addr instanceof Inet4Address && addr.isSiteLocalAddress()) {
                        String ip = addr.getHostAddress();
                        if (ni.getName().startsWith("wlan")) return ip;
                        if (fallback == null) fallback = ip;
                    }
                }
            }
            return fallback;
        } catch (Exception e) { return null; }
    }

    void showDropSheet() {
        if (!dropRunning) { startDrop(); return; }
        pool.execute(() -> {
            String qr = qrDataUri(dropUrl + "/?pin=" + dropPin);
            JSONObject o = new JSONObject();
            try {
                o.put("url", dropUrl);
                o.put("pin", dropPin);
                o.put("qr", qr);
            } catch (Exception ignored) {}
            a.runOnUiThread(() -> {
                if (a.uiReady) a.evalUi("window.nativeDrop && nativeDrop(" + o + ")");
            });
        });
    }

    String qrDataUri(String text) {
        try {
            BitMatrix m = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 420, 420);
            Bitmap bmp = Bitmap.createBitmap(420, 420, Bitmap.Config.ARGB_8888);
            for (int y = 0; y < 420; y++)
                for (int x = 0; x < 420; x++)
                    bmp.setPixel(x, y, m.get(x, y) ? Color.BLACK : Color.WHITE);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
            bmp.recycle();
            return "data:image/png;base64,"
                + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) { return ""; }
    }

    JSONObject dropStateJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("on", dropRunning);
            o.put("url", dropUrl);
        } catch (Exception ignored) {}
        return o;
    }

    List<File> dropFiles() {
        List<File> out = new ArrayList<>();
        File pub = new File(Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_DOWNLOADS), "Sora");
        File[] a1 = pub.listFiles();
        if (a1 != null) for (File f : a1) if (f.isFile()) out.add(f);
        File inbox = dropInbox();
        File[] a2 = inbox.listFiles();
        if (a2 != null) for (File f : a2) if (f.isFile()) out.add(f);
        out.sort((x, y) -> Long.compare(y.lastModified(), x.lastModified()));
        if (out.size() > 60) return new ArrayList<>(out.subList(0, 60));
        return out;
    }

    File dropInbox() {
        File d = new File(a.getFilesDir(), "drop_inbox");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    String dropStateForPc() {
        try {
            JSONObject o = new JSONObject();
            JSONArray tabs = new JSONArray();
            for (MainActivity.Tab t : a.tabs) {
                if (t.incognito || t.home || t.url == null) continue;
                tabs.put(new JSONObject().put("title", t.title).put("url", t.url));
            }
            o.put("tabs", tabs);
            o.put("clipboard", phoneClipboard());
            JSONArray files = new JSONArray();
            List<File> fs = dropFiles();
            for (int i = 0; i < fs.size(); i++) {
                File f = fs.get(i);
                files.put(new JSONObject().put("id", i).put("name", f.getName())
                    .put("size", f.length()));
            }
            o.put("files", files);
            return o.toString();
        } catch (Exception e) { return "{}"; }
    }

    String phoneClipboard() {
        try {
            ClipboardManager cm =
                (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()
                    && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(a);
                return t == null ? "" : t.toString();
            }
        } catch (Exception ignored) {}
        return "";
    }

    void setPhoneClipboard(String text) {
        a.runOnUiThread(() -> {
            ClipboardManager cm =
                (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Sora Drop", text));
            a.uiToast("Clipboard received from PC");
        });
    }

    void sendTabToDrop() {
        if (!dropRunning) { startDrop(); return; }
        showDropSheet();
        a.uiToast("Open the Drop page on your PC — this tab is listed there");
    }

    void sendClipboardToDrop() {
        if (!dropRunning) { startDrop(); return; }
        showDropSheet();
        a.uiToast("Phone clipboard is on the Drop dashboard");
    }

    boolean dropAuthed(Map<String, String> headers, Map<String, String> query) {
        String pin = query.get("pin");
        if (pin == null) pin = headers.get("x-sora-pin");
        if (pin == null) {
            String cookie = headers.getOrDefault("cookie", "");
            for (String part : cookie.split(";")) {
                part = part.trim();
                if (part.startsWith("sora_pin=")) pin = part.substring(9);
            }
        }
        return dropPin.equals(pin);
    }

    void handleDropClient(Socket s) {
        try {
            s.setSoTimeout(120000);
            BufferedInputStream in = new BufferedInputStream(s.getInputStream());
            OutputStream out = new BufferedOutputStream(s.getOutputStream());
            String head = readHttpHead(in);
            if (head == null) { s.close(); return; }
            String[] lines = head.split("\r\n");
            String[] first = lines[0].split(" ");
            String method = first.length > 0 ? first[0] : "GET";
            String target = first.length > 1 ? first[1] : "/";
            Map<String, String> headers = new HashMap<>();
            for (int i = 1; i < lines.length; i++) {
                int c = lines[i].indexOf(':');
                if (c > 0) headers.put(lines[i].substring(0, c).trim()
                    .toLowerCase(Locale.US), lines[i].substring(c + 1).trim());
            }
            String path = target, qs = "";
            int qi = target.indexOf('?');
            if (qi >= 0) { path = target.substring(0, qi); qs = target.substring(qi + 1); }
            Map<String, String> query = parseQuery(qs);
            long len = 0;
            try { len = Long.parseLong(headers.getOrDefault("content-length", "0")); }
            catch (Exception ignored) {}

            if (path.equals("/") && method.equals("GET")) {
                sendHttp(out, 200, "text/html; charset=utf-8",
                    DROP_DASHBOARD.getBytes(StandardCharsets.UTF_8), null);
            } else if (!dropAuthed(headers, query)) {
                drain(in, len);
                sendHttp(out, 401, "application/json",
                    "{\"error\":\"wrong PIN\"}".getBytes(StandardCharsets.UTF_8), null);
            } else if (path.equals("/api/state")) {
                sendHttp(out, 200, "application/json",
                    dropStateForPc().getBytes(StandardCharsets.UTF_8), null);
            } else if (path.equals("/api/open") && method.equals("POST")) {
                JSONObject body = new JSONObject(readBody(in, len));
                String url = body.optString("url", "");
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    a.runOnUiThread(() -> {
                        MainActivity.Tab t = a.createTab(false);
                        a.active = a.tabs.indexOf(t);
                        a.loadIn(t, url);
                        a.uiToast("Link received via Sora Drop");
                    });
                    sendJson(out, "{\"ok\":true}");
                } else sendJson(out, "{\"error\":\"bad url\"}");
            } else if (path.equals("/api/clip") && method.equals("POST")) {
                JSONObject body = new JSONObject(readBody(in, len));
                setPhoneClipboard(body.optString("text", ""));
                sendJson(out, "{\"ok\":true}");
            } else if (path.equals("/api/upload") && method.equals("POST")) {
                String name = handleUpload(in, len, headers.get("content-type"));
                if (name != null) {
                    a.runOnUiThread(() -> {
                        a.uiToast("Sora Drop received: " + name);
                        a.sync();
                    });
                    sendJson(out, "{\"ok\":true,\"name\":"
                        + JSONObject.quote(name) + "}");
                } else sendJson(out, "{\"error\":\"upload failed\"}");
            } else if (path.equals("/api/file")) {
                int id = -1;
                try { id = Integer.parseInt(query.getOrDefault("id", "-1")); }
                catch (Exception ignored) {}
                List<File> fs = dropFiles();
                if (id >= 0 && id < fs.size()) {
                    File f = fs.get(id);
                    String extra = "Content-Disposition: attachment; filename=\""
                        + f.getName().replace("\"", "") + "\"\r\n";
                    sendHttpHead(out, 200, "application/octet-stream", f.length(), extra);
                    try (InputStream fis = new FileInputStream(f)) {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = fis.read(buf)) > 0) out.write(buf, 0, n);
                    }
                    out.flush();
                } else sendJson(out, "{\"error\":\"not found\"}");
            } else {
                drain(in, len);
                sendHttp(out, 404, "text/plain",
                    "Not found".getBytes(StandardCharsets.UTF_8), null);
            }
            out.flush();
            s.close();
        } catch (Exception ignored) {
            try { s.close(); } catch (Exception ignored2) {}
        }
    }

    static Map<String, String> parseQuery(String qs) {
        Map<String, String> m = new HashMap<>();
        for (String pair : qs.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                try {
                    m.put(URLDecoder.decode(pair.substring(0, eq), "UTF-8"),
                        URLDecoder.decode(pair.substring(eq + 1), "UTF-8"));
                } catch (Exception ignored) {}
            }
        }
        return m;
    }

    static String readHttpHead(BufferedInputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        int matched = 0, b;
        while ((b = in.read()) != -1) {
            bos.write(b);
            if (bos.size() > 65536) return null;
            if ((matched == 0 && b == '\r') || (matched == 1 && b == '\n')
                    || (matched == 2 && b == '\r')) matched++;
            else if (matched == 3 && b == '\n') break;
            else matched = b == '\r' ? 1 : 0;
        }
        if (bos.size() == 0) return null;
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    static String readBody(InputStream in, long len) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        long left = Math.min(len, 1024 * 1024);
        while (left > 0) {
            int n = in.read(buf, 0, (int) Math.min(buf.length, left));
            if (n < 0) break;
            bos.write(buf, 0, n);
            left -= n;
        }
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    static void drain(InputStream in, long len) {
        try {
            byte[] buf = new byte[8192];
            long left = len;
            while (left > 0) {
                int n = in.read(buf, 0, (int) Math.min(buf.length, left));
                if (n < 0) break;
                left -= n;
            }
        } catch (Exception ignored) {}
    }

    /** Streaming multipart upload: first file part wins, boundary-safe. */
    String handleUpload(BufferedInputStream in, long len, String contentType) {
        try {
            if (contentType == null || !contentType.contains("boundary=")) return null;
            String boundary = contentType.substring(
                contentType.indexOf("boundary=") + 9).trim();
            if (boundary.startsWith("\"") && boundary.endsWith("\""))
                boundary = boundary.substring(1, boundary.length() - 1);
            byte[] marker = ("\r\n--" + boundary).getBytes(StandardCharsets.UTF_8);
            // Part headers
            String partHead = readHttpHead(in);
            if (partHead == null) return null;
            String name = "drop-file";
            java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("filename=\"([^\"]*)\"").matcher(partHead);
            if (m.find() && !m.group(1).isEmpty())
                name = new File(m.group(1)).getName();
            name = name.replaceAll("[\\\\/:*?\"<>|]", "_");
            File dest = new File(dropInbox(), name);
            int suffix = 1;
            String base = name, ext = "";
            int dot = name.lastIndexOf('.');
            if (dot > 0) { base = name.substring(0, dot); ext = name.substring(dot); }
            while (dest.exists()) dest = new File(dropInbox(), base + "-" + (suffix++) + ext);
            long written = 0;
            try (OutputStream fos = new BufferedOutputStream(new FileOutputStream(dest))) {
                byte[] buf = new byte[65536];
                byte[] carry = new byte[0];
                boolean done = false;
                while (!done) {
                    int n = in.read(buf);
                    if (n < 0) break;
                    byte[] chunk = new byte[carry.length + n];
                    System.arraycopy(carry, 0, chunk, 0, carry.length);
                    System.arraycopy(buf, 0, chunk, carry.length, n);
                    int idx = indexOf(chunk, marker);
                    if (idx >= 0) {
                        fos.write(chunk, 0, idx);
                        written += idx;
                        done = true;
                    } else {
                        int keep = Math.min(marker.length - 1, chunk.length);
                        fos.write(chunk, 0, chunk.length - keep);
                        written += chunk.length - keep;
                        carry = new byte[keep];
                        System.arraycopy(chunk, chunk.length - keep, carry, 0, keep);
                    }
                    if (written > 2L * 1024 * 1024 * 1024) break;
                }
            }
            return dest.getName();
        } catch (Exception e) { return null; }
    }

    static int indexOf(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) {
            for (int j = 0; j < needle.length; j++)
                if (hay[i + j] != needle[j]) continue outer;
            return i;
        }
        return -1;
    }

    static void sendJson(OutputStream out, String json) throws Exception {
        sendHttp(out, 200, "application/json",
            json.getBytes(StandardCharsets.UTF_8), null);
    }

    static void sendHttp(OutputStream out, int code, String type,
            byte[] body, String extra) throws Exception {
        sendHttpHead(out, code, type, body.length, extra);
        out.write(body);
        out.flush();
    }

    static void sendHttpHead(OutputStream out, int code, String type,
            long len, String extra) throws Exception {
        String status = code == 200 ? "OK" : code == 401 ? "Unauthorized" : "Not Found";
        String head = "HTTP/1.1 " + code + " " + status + "\r\n"
            + "Content-Type: " + type + "\r\n"
            + "Content-Length: " + len + "\r\n"
            + "Cache-Control: no-store\r\n"
            + (extra == null ? "" : extra)
            + "Connection: close\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.UTF_8));
    }

    static final String DROP_DASHBOARD =
        "<!doctype html><html><head><meta charset=utf-8>"
        + "<meta name=viewport content='width=device-width,initial-scale=1'>"
        + "<title>Sora Drop</title><style>"
        + "body{background:#0a0a0c;color:#f5f4f0;font-family:system-ui,sans-serif;"
        + "margin:0;padding:28px}main{max-width:760px;margin:auto}"
        + "h1{font-family:Georgia,serif;font-weight:500}.card{background:rgba(255,255,255,.06);"
        + "border:1px solid rgba(255,255,255,.12);border-radius:20px;padding:18px;margin:14px 0}"
        + "input,textarea{width:100%;box-sizing:border-box;background:#000;color:#fff;"
        + "border:1px solid rgba(255,255,255,.2);border-radius:12px;padding:11px;margin:6px 0}"
        + "button{background:#f5f4f0;color:#000;border:0;border-radius:99px;"
        + "padding:10px 18px;font-weight:600;cursor:pointer}"
        + "a{color:#f0a58c}li{margin:8px 0}.muted{color:#9a9a9e;font-size:13px}</style></head>"
        + "<body><main><h1>✳ Sora Drop</h1>"
        + "<p class=muted>Phone ↔ PC on your local Wi-Fi. Nothing leaves this network.</p>"
        + "<div class=card id=pinCard><b>Pairing PIN</b>"
        + "<input id=pin inputmode=numeric placeholder='4-digit PIN shown in Sora'>"
        + "<button onclick=pair()>Connect</button></div>"
        + "<div id=app style='display:none'>"
        + "<div class=card><b>Open tabs on phone</b><ul id=tabs></ul></div>"
        + "<div class=card><b>Send link to phone</b>"
        + "<input id=link placeholder='https://…'><button onclick=openLink()>Open in Sora</button></div>"
        + "<div class=card><b>Clipboard</b><textarea id=clip rows=3></textarea>"
        + "<button onclick=sendClip()>Send to phone clipboard</button></div>"
        + "<div class=card><b>Send file to phone</b>"
        + "<input type=file id=file><button onclick=upload()>Upload</button>"
        + "<p class=muted id=upStatus></p></div>"
        + "<div class=card><b>Files on phone</b><ul id=files></ul></div></div>"
        + "<script>"
        + "let pin=sessionStorage.getItem('soraPin')||new URLSearchParams(location.search).get('pin')||'';"
        + "if(pin){document.getElementById('pin').value=pin;pair()}"
        + "async function api(path,opt){opt=opt||{};opt.headers=Object.assign({'x-sora-pin':pin},opt.headers||{});"
        + "let r=await fetch(path,opt);if(!r.ok)throw new Error('PIN');return r}"
        + "async function pair(){pin=document.getElementById('pin').value.trim();"
        + "try{let r=await api('/api/state');let d=await r.json();"
        + "sessionStorage.setItem('soraPin',pin);"
        + "document.getElementById('pinCard').style.display='none';"
        + "document.getElementById('app').style.display='block';render(d)}"
        + "catch(e){alert('Wrong PIN')}}"
        + "function esc(s){return String(s||'').replace(/[&<>\"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','\"':'&quot;',\"'\":'&#39;'}[c]))}"
        + "function render(d){document.getElementById('tabs').innerHTML="
        + "(d.tabs||[]).map(t=>'<li><a href=\"'+esc(t.url)+'\" target=_blank>'+esc(t.title||t.url)+'</a></li>').join('')||'<li class=muted>No open tabs</li>';"
        + "document.getElementById('clip').value=d.clipboard||'';"
        + "document.getElementById('files').innerHTML=(d.files||[]).map(f=>"
        + "'<li><a href=\"/api/file?id='+f.id+'&pin='+pin+'\">'+esc(f.name)+'</a> '"
        + "+'<span class=muted>'+(f.size/1048576).toFixed(1)+' MB</span></li>').join('')"
        + "||'<li class=muted>No files yet</li>'}"
        + "async function refresh(){let r=await api('/api/state');render(await r.json())}"
        + "async function openLink(){await api('/api/open',{method:'POST',"
        + "headers:{'Content-Type':'application/json'},"
        + "body:JSON.stringify({url:document.getElementById('link').value})});alert('Sent to phone')}"
        + "async function sendClip(){await api('/api/clip',{method:'POST',"
        + "headers:{'Content-Type':'application/json'},"
        + "body:JSON.stringify({text:document.getElementById('clip').value})});alert('Clipboard sent')}"
        + "async function upload(){let f=document.getElementById('file').files[0];if(!f)return;"
        + "let fd=new FormData();fd.append('file',f);"
        + "document.getElementById('upStatus').textContent='Uploading…';"
        + "await api('/api/upload',{method:'POST',body:fd});"
        + "document.getElementById('upStatus').textContent='Done ✓';refresh()}"
        + "</script></main></body></html>";

    // ==================================================== password vault
    static final String PW_ALIAS = "sora_password_vault";
    JSONObject pendingSave; // transient, never synced to UI with password

    SharedPreferences pwPrefs() {
        return a.getSharedPreferences("sora_passwords", Context.MODE_PRIVATE);
    }

    SecretKey pwKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(PW_ALIAS))
            return ((KeyStore.SecretKeyEntry) ks.getEntry(PW_ALIAS, null)).getSecretKey();
        KeyGenerator gen = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(PW_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build());
        return gen.generateKey();
    }

    synchronized JSONArray loadPasswords() {
        try {
            String enc = pwPrefs().getString("vault_enc", null);
            String iv = pwPrefs().getString("vault_iv", null);
            if (enc == null || iv == null) return new JSONArray();
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, pwKey(), new GCMParameterSpec(128,
                Base64.decode(iv, Base64.NO_WRAP)));
            String json = new String(c.doFinal(Base64.decode(enc, Base64.NO_WRAP)),
                StandardCharsets.UTF_8);
            return new JSONArray(json);
        } catch (Exception e) { return new JSONArray(); }
    }

    synchronized boolean storePasswords(JSONArray arr) {
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, pwKey());
            byte[] enc = c.doFinal(arr.toString().getBytes(StandardCharsets.UTF_8));
            pwPrefs().edit()
                .putString("vault_enc", Base64.encodeToString(enc, Base64.NO_WRAP))
                .putString("vault_iv", Base64.encodeToString(c.getIV(), Base64.NO_WRAP))
                .apply();
            return true;
        } catch (Exception e) { return false; }
    }

    /** Masked list for the UI — passwords never leave native code here. */
    JSONArray passwordsMasked() {
        JSONArray out = new JSONArray();
        JSONArray all = loadPasswords();
        for (int i = 0; i < all.length(); i++) {
            JSONObject e = all.optJSONObject(i);
            if (e == null) continue;
            try {
                out.put(new JSONObject()
                    .put("id", e.optLong("id"))
                    .put("domain", e.optString("domain"))
                    .put("username", e.optString("username")));
            } catch (Exception ignored) {}
        }
        return out;
    }

    JSONObject passwordFor(String domain) {
        JSONArray all = loadPasswords();
        for (int i = 0; i < all.length(); i++) {
            JSONObject e = all.optJSONObject(i);
            if (e != null && domain.equalsIgnoreCase(e.optString("domain"))) return e;
        }
        return null;
    }

    static String generatePassword() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz"
            + "23456789!@#$%^&*()-_=+";
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }

    /** Biometric / device-credential gate, PIN fallback when none enrolled. */
    void gate(String title, Runnable action) {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                BiometricManager bm = a.getSystemService(BiometricManager.class);
                int can = bm == null ? -1 : bm.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
                if (can == BiometricManager.BIOMETRIC_SUCCESS) {
                    new BiometricPrompt.Builder(a)
                        .setTitle(title)
                        .setSubtitle("Confirm it's you")
                        .setAllowedAuthenticators(
                            BiometricManager.Authenticators.BIOMETRIC_WEAK
                                | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                        .build()
                        .authenticate(new CancellationSignal(), a.getMainExecutor(),
                            new BiometricPrompt.AuthenticationCallback() {
                                @Override public void onAuthenticationSucceeded(
                                        BiometricPrompt.AuthenticationResult r) {
                                    action.run();
                                }
                                @Override public void onAuthenticationError(
                                        int code, CharSequence msg) {
                                    a.uiToast("Locked: " + msg);
                                }
                            });
                    return;
                }
            } catch (Exception ignored) {}
        }
        pinGate(title, action);
    }

    void pinGate(String title, Runnable action) {
        boolean hasPin = a.prefs.contains("pwPinHash");
        EditText input = new EditText(a);
        input.setInputType(InputType.TYPE_CLASS_NUMBER
            | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint(hasPin ? "Vault PIN" : "Set a 4+ digit vault PIN");
        new AlertDialog.Builder(a)
            .setTitle(title)
            .setMessage(hasPin ? "Enter your password-vault PIN."
                : "No fingerprint / device lock found. Set a PIN for the vault.")
            .setView(input)
            .setPositiveButton(hasPin ? "Unlock" : "Set PIN", (d, w) -> {
                String pin = input.getText().toString().trim();
                if (pin.length() < 4) { a.uiToast("PIN too short"); return; }
                if (!hasPin) {
                    a.prefs.edit().putString("pwPinHash", sha256("sora-pw:" + pin)).apply();
                    action.run();
                } else if (sha256("sora-pw:" + pin)
                        .equals(a.prefs.getString("pwPinHash", ""))) {
                    action.run();
                } else a.uiToast("Wrong PIN");
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    static String sha256(String s) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256")
                .digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format(Locale.US, "%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }

    static final String PW_WATCH_JS =
        "(function(){if(window.__soraPw)return;window.__soraPw=1;"
        + "function userField(pw){var f=pw.closest('form')||document;"
        + "var ins=f.querySelectorAll('input');var best=null;"
        + "for(var i=0;i<ins.length;i++){var t=(ins[i].type||'text').toLowerCase();"
        + "if(t==='email'||t==='text'||t==='tel'){best=ins[i];"
        + "if(ins[i].compareDocumentPosition(pw)&4)break}}return best}"
        + "function send(kind,pw){try{var u=userField(pw);"
        + "SoraPage.pwEvent(JSON.stringify({kind:kind,host:location.hostname,"
        + "username:u?u.value:'',password:kind==='submit'?pw.value:''}))}catch(e){}}"
        + "document.addEventListener('focusin',function(e){"
        + "if(e.target&&e.target.type==='password')send('focus',e.target)},true);"
        + "document.addEventListener('submit',function(e){"
        + "var pw=e.target.querySelector('input[type=password]');"
        + "if(pw&&pw.value)send('submit',pw)},true);"
        + "document.addEventListener('click',function(e){"
        + "var b=e.target.closest('button,input[type=submit]');if(!b)return;"
        + "var pw=document.querySelector('input[type=password]');"
        + "if(pw&&pw.value&&/log ?in|sign ?in|submit|continue|next/i.test(b.innerText||b.value||''))"
        + "setTimeout(function(){send('submit',pw)},50)},true);})()";

    /** Page-side bridge: events only, credentials never flow back through it. */
    class PageBridge {
        final MainActivity.Tab tab;
        PageBridge(MainActivity.Tab t) { tab = t; }
        @JavascriptInterface
        public void pwEvent(String json) {
            a.runOnUiThread(() -> onPwEvent(tab, json));
        }
    }

    void injectPasswordWatch(MainActivity.Tab t) {
        if (t.incognito || t.web == null) return; // never in incognito
        t.web.evaluateJavascript(PW_WATCH_JS, null);
    }

    void onPwEvent(MainActivity.Tab tab, String json) {
        if (tab.incognito || tab != a.cur()) return;
        try {
            JSONObject e = new JSONObject(json);
            String host = e.optString("host", "");
            if (!host.equalsIgnoreCase(a.hostOf(tab.url))) return;
            String kind = e.optString("kind", "");
            if (kind.equals("focus")) {
                JSONObject saved = passwordFor(host);
                if (saved != null && a.uiReady) {
                    a.evalUi("window.nativePwPill && nativePwPill("
                        + JSONObject.quote(saved.optString("username")) + ","
                        + JSONObject.quote(host) + ")");
                } else if (a.uiReady) {
                    a.evalUi("window.nativePwPill && nativePwPill('',"
                        + JSONObject.quote(host) + ")");
                }
            } else if (kind.equals("submit")) {
                String user = e.optString("username", "");
                String pass = e.optString("password", "");
                if (pass.isEmpty()) return;
                JSONObject saved = passwordFor(host);
                if (saved != null && pass.equals(saved.optString("password"))
                        && user.equals(saved.optString("username"))) return;
                if (a.prefs.getString("pwNever", "").contains("," + host + ",")) return;
                pendingSave = new JSONObject()
                    .put("domain", host).put("username", user).put("password", pass);
                if (a.uiReady) a.evalUi("window.nativePwSave && nativePwSave("
                    + JSONObject.quote(user) + "," + JSONObject.quote(host) + ")");
            }
        } catch (Exception ignored) {}
    }

    void pwFill() {
        MainActivity.Tab t = a.cur();
        if (t.incognito || t.web == null) return;
        String host = a.hostOf(t.url);
        JSONObject saved = passwordFor(host);
        if (saved == null) { a.uiToast("No saved password for " + host); return; }
        gate("Fill password for " + host, () -> fillLogin(t,
            saved.optString("username"), saved.optString("password")));
    }

    void pwGenerateFill() {
        MainActivity.Tab t = a.cur();
        if (t.incognito || t.web == null) return;
        String host = a.hostOf(t.url);
        String generated = generatePassword();
        fillLogin(t, null, generated);
        // Offer to save the generated password with the typed username.
        t.web.evaluateJavascript(
            "(function(){var pw=document.querySelector('input[type=password]');"
            + "if(!pw)return '';var f=pw.closest('form')||document;"
            + "var ins=f.querySelectorAll('input');"
            + "for(var i=0;i<ins.length;i++){var ty=(ins[i].type||'text').toLowerCase();"
            + "if(ty==='email'||ty==='text'||ty==='tel')return ins[i].value}return ''})()",
            v -> {
                try {
                    String user = MainActivity.decodeJsString(v);
                    pendingSave = new JSONObject().put("domain", host)
                        .put("username", user).put("password", generated);
                    if (a.uiReady) a.evalUi("window.nativePwSave && nativePwSave("
                        + JSONObject.quote(user) + "," + JSONObject.quote(host) + ")");
                } catch (Exception ignored) {}
            });
        a.uiToast("Strong password generated & filled");
    }

    void fillLogin(MainActivity.Tab t, String username, String password) {
        if (t.web == null) return;
        String js = "(function(){function set(el,v){if(!el||v==null)return;"
            + "var d=Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype,'value');"
            + "if(d&&d.set)d.set.call(el,v);else el.value=v;"
            + "el.dispatchEvent(new Event('input',{bubbles:true}));"
            + "el.dispatchEvent(new Event('change',{bubbles:true}))}"
            + "var pw=document.querySelector('input[type=password]');"
            + "if(!pw)return;var f=pw.closest('form')||document;"
            + "var ins=f.querySelectorAll('input');var u=null;"
            + "for(var i=0;i<ins.length;i++){var ty=(ins[i].type||'text').toLowerCase();"
            + "if(ty==='email'||ty==='text'||ty==='tel'){u=ins[i];"
            + "if(ins[i].compareDocumentPosition(pw)&4)break}}"
            + "set(u," + (username == null ? "null" : JSONObject.quote(username)) + ");"
            + "set(pw," + JSONObject.quote(password) + ");pw.focus()})()";
        t.web.evaluateJavascript(js, null);
    }

    void pwSaveDecision(String decision) {
        if (pendingSave == null) return;
        JSONObject p = pendingSave;
        pendingSave = null;
        if (decision.equals("never")) {
            String never = a.prefs.getString("pwNever", ",");
            a.prefs.edit().putString("pwNever",
                never + p.optString("domain") + ",").apply();
            return;
        }
        if (!decision.equals("save")) return;
        pool.execute(() -> {
            JSONArray all = loadPasswords();
            JSONArray kept = new JSONArray();
            for (int i = 0; i < all.length(); i++) {
                JSONObject e = all.optJSONObject(i);
                if (e != null && !e.optString("domain")
                        .equalsIgnoreCase(p.optString("domain"))) kept.put(e);
            }
            try {
                kept.put(new JSONObject()
                    .put("id", System.currentTimeMillis())
                    .put("domain", p.optString("domain"))
                    .put("username", p.optString("username"))
                    .put("password", p.optString("password"))
                    .put("updated", System.currentTimeMillis()));
            } catch (Exception ignored) {}
            boolean ok = storePasswords(kept);
            a.runOnUiThread(() -> {
                a.uiToast(ok ? "Password saved 🔑 encrypted in Sora"
                    : "Could not save password");
                a.sync();
            });
        });
    }

    void pwAction(long id, String action) {
        if (action.equals("generate")) {
            String generated = generatePassword();
            gate("Generated password", () ->
                new AlertDialog.Builder(a)
                    .setTitle("Strong password")
                    .setMessage(generated)
                    .setPositiveButton("Copy", (d, w) -> {
                        ClipboardManager cm = (ClipboardManager)
                            a.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) cm.setPrimaryClip(
                            ClipData.newPlainText("password", generated));
                        a.uiToast("Copied — clipboard clears when you copy something else");
                    })
                    .setNegativeButton("Close", null)
                    .show());
            return;
        }
        JSONArray all = loadPasswords();
        JSONObject entry = null;
        for (int i = 0; i < all.length(); i++) {
            JSONObject e = all.optJSONObject(i);
            if (e != null && e.optLong("id") == id) entry = e;
        }
        if (entry == null) return;
        final JSONObject found = entry;
        if (action.equals("delete")) {
            gate("Delete password", () -> pool.execute(() -> {
                JSONArray kept = new JSONArray();
                JSONArray cur = loadPasswords();
                for (int i = 0; i < cur.length(); i++) {
                    JSONObject e = cur.optJSONObject(i);
                    if (e != null && e.optLong("id") != id) kept.put(e);
                }
                storePasswords(kept);
                a.runOnUiThread(() -> { a.uiToast("Password deleted"); a.sync(); });
            }));
        } else if (action.equals("reveal") || action.equals("copy")) {
            gate(found.optString("domain"), () -> {
                if (action.equals("copy")) {
                    ClipboardManager cm = (ClipboardManager)
                        a.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(
                        "password", found.optString("password")));
                    a.uiToast("Password copied");
                } else {
                    new AlertDialog.Builder(a)
                        .setTitle(found.optString("domain"))
                        .setMessage(found.optString("username") + "\n"
                            + found.optString("password"))
                        .setPositiveButton("OK", null)
                        .show();
                }
            });
        }
    }

    // ============================================================ Notes
    static class NotesDb extends SQLiteOpenHelper {
        NotesDb(Context c) { super(c, "sora_notes.db", null, 1); }
        @Override public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "title TEXT,quote TEXT,url TEXT,ts INTEGER,pinned INTEGER,"
                + "shot TEXT)");
        }
        @Override public void onUpgrade(SQLiteDatabase db, int o, int n) {}
    }

    NotesDb notesDb;
    volatile JSONArray notesCache = new JSONArray();

    NotesDb notes() {
        if (notesDb == null) notesDb = new NotesDb(a);
        return notesDb;
    }

    void refreshNotes(String query) {
        pool.execute(() -> {
            JSONArray out = new JSONArray();
            try {
                String q = query == null ? "" : query.trim();
                Cursor c = notes().getReadableDatabase().query("notes",
                    new String[]{"id", "title", "quote", "url", "ts", "pinned", "shot"},
                    q.isEmpty() ? null : "(title LIKE ? OR quote LIKE ? OR url LIKE ?)",
                    q.isEmpty() ? null : new String[]{"%" + q + "%", "%" + q + "%",
                        "%" + q + "%"},
                    null, null, "pinned DESC, ts DESC", "200");
                while (c.moveToNext()) {
                    out.put(new JSONObject()
                        .put("id", c.getLong(0))
                        .put("title", c.getString(1))
                        .put("quote", c.getString(2))
                        .put("url", c.getString(3))
                        .put("ts", c.getLong(4))
                        .put("pinned", c.getInt(5) == 1)
                        .put("hasShot", c.getString(6) != null
                            && !c.getString(6).isEmpty()));
                }
                c.close();
            } catch (Exception ignored) {}
            notesCache = out;
            a.runOnUiThread(a::sync);
        });
    }

    void addNote(String title, String quote, String url, String shotPath) {
        pool.execute(() -> {
            try {
                ContentValues v = new ContentValues();
                v.put("title", title == null || title.isEmpty() ? "Note" : title);
                v.put("quote", quote == null ? "" : quote);
                v.put("url", url == null ? "" : url);
                v.put("ts", System.currentTimeMillis());
                v.put("pinned", 0);
                v.put("shot", shotPath == null ? "" : shotPath);
                notes().getWritableDatabase().insert("notes", null, v);
            } catch (Exception ignored) {}
            refreshNotes("");
            a.runOnUiThread(() -> a.uiToast("Clipped to Notes 📌"));
        });
    }

    String capturePageShot() {
        try {
            MainActivity.Tab t = a.cur();
            if (t.web == null || t.web.getWidth() == 0) return "";
            Bitmap full = Bitmap.createBitmap(t.web.getWidth(),
                Math.min(t.web.getHeight(), t.web.getWidth() * 2),
                Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(full);
            t.web.draw(canvas);
            Bitmap small = Bitmap.createScaledBitmap(full, 360,
                Math.max(1, 360 * full.getHeight() / full.getWidth()), true);
            full.recycle();
            File dir = new File(a.getFilesDir(), "notes_shots");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, "shot-" + System.currentTimeMillis() + ".jpg");
            try (OutputStream os = new FileOutputStream(f)) {
                small.compress(Bitmap.CompressFormat.JPEG, 72, os);
            }
            small.recycle();
            return f.getAbsolutePath();
        } catch (Exception e) { return ""; }
    }

    void clipSelection() {
        MainActivity.Tab t = a.cur();
        if (t.incognito) { a.uiToast("Notes are off in Incognito"); return; }
        if (t.web == null) return;
        t.web.evaluateJavascript(
            "(function(){var s=window.getSelection();return s?s.toString():''})()",
            v -> {
                String quote = MainActivity.decodeJsString(v).trim();
                if (quote.isEmpty()) quote = t.title;
                String shot = capturePageShot();
                addNote(t.title, quote, t.url, shot);
            });
    }

    void clipPage() {
        MainActivity.Tab t = a.cur();
        if (t.incognito) { a.uiToast("Notes are off in Incognito"); return; }
        if (t.home || t.web == null) { a.uiToast("Open a page first"); return; }
        a.extractPageText(1200, text -> {
            String shot = capturePageShot();
            addNote(t.title, text == null ? "" : text.trim(), t.url, shot);
        });
    }

    void noteCreate(String title, String body) {
        if (body == null || body.trim().isEmpty()) {
            a.uiToast("Write something first");
            return;
        }
        addNote(title == null || title.trim().isEmpty() ? "My note" : title.trim(),
            body.trim(), "", "");
    }

    void noteAction(long id, String action) {
        pool.execute(() -> {
            try {
                SQLiteDatabase db = notes().getWritableDatabase();
                if (action.equals("delete")) {
                    Cursor c = db.query("notes", new String[]{"shot"}, "id=?",
                        new String[]{String.valueOf(id)}, null, null, null);
                    if (c.moveToFirst() && c.getString(0) != null)
                        new File(c.getString(0)).delete();
                    c.close();
                    db.delete("notes", "id=?", new String[]{String.valueOf(id)});
                    a.runOnUiThread(() -> a.uiToast("Note deleted"));
                } else if (action.equals("pin")) {
                    db.execSQL("UPDATE notes SET pinned=1-pinned WHERE id=?",
                        new Object[]{id});
                } else if (action.equals("export") || action.equals("exportMd")) {
                    Cursor c = db.query("notes",
                        new String[]{"title", "quote", "url"}, "id=?",
                        new String[]{String.valueOf(id)}, null, null, null);
                    if (c.moveToFirst()) {
                        boolean md = action.equals("exportMd");
                        String title = c.getString(0), quote = c.getString(1),
                            url = c.getString(2);
                        String body = md
                            ? "# " + title + "\n\n> " + quote.replace("\n", "\n> ")
                                + "\n\nSource: " + url + "\n"
                            : title + "\n\n" + quote + "\n\nSource: " + url + "\n";
                        exportNoteFile(title, body, md ? ".md" : ".txt");
                    }
                    c.close();
                }
            } catch (Exception ignored) {}
            refreshNotes("");
        });
    }

    void exportNoteFile(String title, String body, String ext) {
        String name = (title == null || title.isEmpty() ? "sora-note" : title)
            .replaceAll("[\\\\/:*?\"<>|]", "_");
        if (name.length() > 48) name = name.substring(0, 48);
        name += ext;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                v.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                v.put(MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/Sora/Notes");
                Uri uri = a.getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri != null) {
                    try (OutputStream os = a.getContentResolver().openOutputStream(uri)) {
                        os.write(body.getBytes(StandardCharsets.UTF_8));
                    }
                    a.runOnUiThread(() -> a.uiToast("Exported to Downloads/Sora/Notes"));
                    return;
                }
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), "Sora/Notes");
            dir.mkdirs();
            try (OutputStream os = new FileOutputStream(new File(dir, name))) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
            a.runOnUiThread(() -> a.uiToast("Exported to Downloads/Sora/Notes"));
        } catch (Exception e) {
            a.runOnUiThread(() -> {
                Intent share = new Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, title)
                    .putExtra(Intent.EXTRA_TEXT, body);
                a.startActivity(Intent.createChooser(share, "Export note"));
            });
        }
    }

    // ==================================================== per-site controls
    JSONObject siteControls() {
        try { return new JSONObject(a.prefs.getString("siteControls", "{}")); }
        catch (Exception e) { return new JSONObject(); }
    }

    JSONObject siteCfg(String host) {
        JSONObject o = siteControls().optJSONObject(host);
        return o == null ? new JSONObject() : o;
    }

    boolean siteBool(String host, String key, boolean def) {
        JSONObject cfg = siteCfg(host);
        return cfg.has(key) ? cfg.optBoolean(key, def) : def;
    }

    String siteStr(String host, String key, String def) {
        return siteCfg(host).optString(key, def);
    }

    void siteSet(String key, Object value) {
        String host = a.hostOf(a.cur().url);
        if (host.isEmpty()) { a.uiToast("Open a site first"); return; }
        try {
            JSONObject all = siteControls();
            JSONObject cfg = all.optJSONObject(host);
            if (cfg == null) cfg = new JSONObject();
            cfg.put(key, value);
            all.put(host, cfg);
            a.prefs.edit().putString("siteControls", all.toString()).apply();
        } catch (Exception ignored) {}
        if (key.equals("shield")) {
            // Shield off for a site = existing whitelist mechanism.
            boolean shieldOn = Boolean.TRUE.equals(value);
            java.util.HashSet<String> wl = a.whitelist();
            if (shieldOn) wl.remove(host); else wl.add(host);
            StringBuilder sb = new StringBuilder();
            for (String h : wl) sb.append(h).append(",");
            a.prefs.edit().putString("whitelist", sb.toString()).apply();
        }
        MainActivity.Tab t = a.cur();
        if (t.web != null && !t.home) {
            applySiteSettings(t);
            t.web.reload();
        }
        showSiteSheet();
        a.sync();
    }

    /** Apply per-site JS / desktop / dark choices to a tab's WebView. */
    void applySiteSettings(MainActivity.Tab t) {
        if (t.web == null) return;
        String host = a.hostOf(t.url);
        t.web.getSettings().setJavaScriptEnabled(siteBool(host, "js", true));
        boolean desktop = siteBool(host, "desktop", a.desktopOn());
        t.web.getSettings().setUserAgentString(desktop
            ? MainActivity.DESKTOP_UA
            : MainActivity.cleanMobileUa(t.web.getSettings()));
    }

    boolean siteDarkOn(String host) {
        return siteBool(host, "dark", a.forceDarkOn());
    }

    void showSiteSheet() {
        String host = a.hostOf(a.cur().url);
        if (host.isEmpty()) { a.uiToast("Open a site first"); return; }
        try {
            JSONObject o = new JSONObject()
                .put("host", host)
                .put("shield", !a.whitelist().contains(host))
                .put("dark", siteDarkOn(host))
                .put("desktop", siteBool(host, "desktop", a.desktopOn()))
                .put("js", siteBool(host, "js", true))
                .put("geo", siteStr(host, "geo", "ask"))
                .put("mic", siteStr(host, "mic", "ask"))
                .put("camera", siteStr(host, "camera", "ask"));
            if (a.uiReady) a.evalUi("window.nativeSite && nativeSite(" + o + ")");
        } catch (Exception ignored) {}
    }

    void clearSiteData() {
        String host = a.hostOf(a.cur().url);
        if (host.isEmpty()) return;
        pool.execute(() -> {
            try {
                CookieManager cm = CookieManager.getInstance();
                String cookies = cm.getCookie("https://" + host);
                if (cookies != null) {
                    for (String pair : cookies.split(";")) {
                        String name = pair.split("=")[0].trim();
                        cm.setCookie("https://" + host,
                            name + "=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/");
                        cm.setCookie("http://" + host,
                            name + "=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/");
                    }
                }
                cm.flush();
                WebStorage.getInstance().deleteOrigin("https://" + host);
                WebStorage.getInstance().deleteOrigin("http://" + host);
                // Drop this host from history.
                JSONArray hist = a.jsonArr("history");
                JSONArray kept = new JSONArray();
                for (int i = 0; i < hist.length(); i++) {
                    JSONObject h = hist.optJSONObject(i);
                    if (h != null && !host.equals(a.hostOf(h.optString("url"))))
                        kept.put(h);
                }
                a.prefs.edit().putString("history", kept.toString()).apply();
            } catch (Exception ignored) {}
            a.runOnUiThread(() -> {
                MainActivity.Tab t = a.cur();
                if (t.web != null) {
                    t.web.clearCache(true);
                    if (!t.home) t.web.reload();
                }
                a.uiToast("Site data cleared for " + host);
                a.sync();
            });
        });
    }

    // ============================================================ DevTools
    final Map<Long, ArrayDeque<String>> consoleLogs = new HashMap<>();
    final Map<Long, ArrayDeque<String>> networkLogs = new HashMap<>();

    void logConsole(MainActivity.Tab t, String msg) {
        ArrayDeque<String> q = consoleLogs.computeIfAbsent(t.id,
            k -> new ArrayDeque<>());
        synchronized (q) {
            q.addLast(msg);
            while (q.size() > 120) q.pollFirst();
        }
    }

    void logNetwork(MainActivity.Tab t, String url, boolean blocked) {
        ArrayDeque<String> q = networkLogs.computeIfAbsent(t.id,
            k -> new ArrayDeque<>());
        String host = a.hostOf(url);
        String path = "";
        try {
            String p = Uri.parse(url).getPath();
            if (p != null) path = p.length() > 64 ? p.substring(0, 64) + "…" : p;
        } catch (Exception ignored) {}
        synchronized (q) {
            q.addLast((blocked ? "⛔ " : "✓ ") + host + path);
            while (q.size() > 120) q.pollFirst();
        }
    }

    JSONArray logJson(ArrayDeque<String> q) {
        JSONArray out = new JSONArray();
        if (q != null) synchronized (q) { for (String s : q) out.put(s); }
        return out;
    }

    void devOpen() {
        MainActivity.Tab t = a.cur();
        try {
            JSONObject o = new JSONObject()
                .put("host", a.hostOf(t.url))
                .put("console", logJson(consoleLogs.get(t.id)))
                .put("network", logJson(networkLogs.get(t.id)));
            if (a.uiReady) a.evalUi("window.nativeDev && nativeDev(" + o + ")");
        } catch (Exception ignored) {}
    }

    void devSource() {
        MainActivity.Tab t = a.cur();
        if (t.web == null || t.home) { a.uiToast("Open a page first"); return; }
        t.web.evaluateJavascript(
            "(function(){return document.documentElement.outerHTML.slice(0,60000)})()",
            v -> {
                String src = MainActivity.decodeJsString(v);
                if (a.uiReady) a.evalUi("window.nativeDevSource && nativeDevSource("
                    + JSONObject.quote(src) + ")");
            });
    }

    void devEval(String code) {
        MainActivity.Tab t = a.cur();
        if (t.web == null || t.home || code == null || code.trim().isEmpty()) return;
        String js = "(function(){try{var r=eval(" + JSONObject.quote(code) + ");"
            + "return String(r===undefined?'undefined':r).slice(0,2000)}"
            + "catch(e){return 'Error: '+e.message}})()";
        t.web.evaluateJavascript(js, v -> {
            String result = MainActivity.decodeJsString(v);
            logConsole(t, "› " + code + "\n" + result);
            if (a.uiReady) a.evalUi("window.nativeDevEval && nativeDevEval("
                + JSONObject.quote(result) + ")");
        });
    }

    // ==================================================== backup / restore
    static final String[] BACKUP_KEYS = {
        "bookmarkFolders", "history", "speedDial", "whitelist", "siteControls",
        "archivedTabs", "engineLabel", "accentHex", "accentGlow", "doh",
        "autoArchive", "ttsLang", "translateTarget", "bgVideoName"
    };
    static final String[] BACKUP_BOOL_KEYS = {
        "adblock", "tracker", "cookieBlock", "forceDark", "desktop", "nano",
        "incognitoLock", "turbo", "aiCard", "pinchSummarize", "usSpeed",
        "usSkip", "usReader", "usScrollbar", "miniBrowser", "autoHideBars",
        "antiFingerprint", "batteryVideoSaver", "bgAudio"
    };

    void writeBackup(Uri uri) {
        pool.execute(() -> {
            try {
                JSONObject root = new JSONObject();
                root.put("app", "Sora Browser");
                root.put("backupVersion", 1);
                root.put("created", System.currentTimeMillis());
                JSONObject prefsJson = new JSONObject();
                for (String k : BACKUP_KEYS)
                    if (a.prefs.contains(k)) prefsJson.put(k, a.prefs.getString(k, ""));
                for (String k : BACKUP_BOOL_KEYS)
                    if (a.prefs.contains(k))
                        prefsJson.put(k, a.prefs.getBoolean(k, false));
                prefsJson.put("videoBlur", a.prefs.getFloat("videoBlur", 10f));
                prefsJson.put("videoDim", a.prefs.getFloat("videoDim", 0.42f));
                prefsJson.put("glassIntensity", a.prefs.getFloat("glassIntensity", 26f));
                root.put("prefs", prefsJson);
                // Notes travel; passwords + API keys never do (device-bound).
                JSONArray notesArr = new JSONArray();
                Cursor c = notes().getReadableDatabase().query("notes",
                    new String[]{"title", "quote", "url", "ts", "pinned"},
                    null, null, null, null, "ts DESC");
                while (c.moveToNext()) {
                    notesArr.put(new JSONObject()
                        .put("title", c.getString(0)).put("quote", c.getString(1))
                        .put("url", c.getString(2)).put("ts", c.getLong(3))
                        .put("pinned", c.getInt(4)));
                }
                c.close();
                root.put("notes", notesArr);
                try (OutputStream os = a.getContentResolver().openOutputStream(uri)) {
                    os.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
                }
                a.runOnUiThread(() -> a.uiToast(
                    "Backup saved (.sorabackup) — passwords & API keys stay on this phone"));
            } catch (Exception e) {
                a.runOnUiThread(() -> a.uiToast("Backup failed: " + e.getMessage()));
            }
        });
    }

    void readBackup(Uri uri) {
        pool.execute(() -> {
            try {
                StringBuilder sb = new StringBuilder();
                try (InputStream in = a.getContentResolver().openInputStream(uri)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while (in != null && (n = in.read(buf)) > 0) {
                        sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
                        if (sb.length() > 20 * 1024 * 1024)
                            throw new Exception("file too large");
                    }
                }
                JSONObject root = new JSONObject(sb.toString());
                if (!"Sora Browser".equals(root.optString("app")))
                    throw new Exception("not a Sora backup");
                JSONObject prefsJson = root.optJSONObject("prefs");
                SharedPreferences.Editor e = a.prefs.edit();
                if (prefsJson != null) {
                    for (String k : BACKUP_KEYS)
                        if (prefsJson.has(k)) e.putString(k, prefsJson.optString(k, ""));
                    for (String k : BACKUP_BOOL_KEYS)
                        if (prefsJson.has(k))
                            e.putBoolean(k, prefsJson.optBoolean(k, false));
                    if (prefsJson.has("videoBlur"))
                        e.putFloat("videoBlur", (float) prefsJson.optDouble("videoBlur", 10));
                    if (prefsJson.has("videoDim"))
                        e.putFloat("videoDim", (float) prefsJson.optDouble("videoDim", 0.42));
                    if (prefsJson.has("glassIntensity"))
                        e.putFloat("glassIntensity",
                            (float) prefsJson.optDouble("glassIntensity", 26));
                }
                e.apply();
                JSONArray notesArr = root.optJSONArray("notes");
                int restored = 0;
                if (notesArr != null) {
                    SQLiteDatabase db = notes().getWritableDatabase();
                    for (int i = 0; i < notesArr.length(); i++) {
                        JSONObject n = notesArr.optJSONObject(i);
                        if (n == null) continue;
                        ContentValues v = new ContentValues();
                        v.put("title", n.optString("title", "Note"));
                        v.put("quote", n.optString("quote", ""));
                        v.put("url", n.optString("url", ""));
                        v.put("ts", n.optLong("ts", System.currentTimeMillis()));
                        v.put("pinned", n.optInt("pinned", 0));
                        v.put("shot", "");
                        db.insert("notes", null, v);
                        restored++;
                    }
                }
                final int count = restored;
                refreshNotes("");
                a.runOnUiThread(() -> {
                    a.uiToast("Backup restored ✓ (" + count + " notes)");
                    a.sync();
                });
            } catch (Exception ex) {
                a.runOnUiThread(() -> a.uiToast("Restore failed: " + ex.getMessage()));
            }
        });
    }

    // ============================================== anti-fingerprinting
    boolean antiFpOn() { return a.prefs.getBoolean("antiFingerprint", false); }

    static final java.util.Set<String> TRACKING_PARAMS = new java.util.HashSet<>(
        java.util.Arrays.asList("fbclid", "gclid", "dclid", "igshid", "mc_cid",
            "mc_eid", "msclkid", "twclid", "yclid", "_ga", "si", "feature",
            "ref_src", "ref_url", "spm", "scm"));

    String stripTracking(String url) {
        if (!antiFpOn() || url == null) return url;
        try {
            Uri uri = Uri.parse(url);
            if (uri.getQuery() == null) return url;
            Uri.Builder b = uri.buildUpon().clearQuery();
            boolean changed = false;
            for (String name : uri.getQueryParameterNames()) {
                if (name.startsWith("utm_") || TRACKING_PARAMS.contains(name)) {
                    changed = true;
                    continue;
                }
                for (String v : uri.getQueryParameters(name))
                    b.appendQueryParameter(name, v);
            }
            return changed ? b.build().toString() : url;
        } catch (Exception e) { return url; }
    }

    static final String ANTI_FP_JS =
        "(function(){if(window.__soraFp)return;window.__soraFp=1;"
        + "function noise(data){for(var i=0;i<data.length;i+=997)"
        + "data[i]=(data[i]+((i*7)%3))&255;return data}"
        + "try{var origGet=CanvasRenderingContext2D.prototype.getImageData;"
        + "CanvasRenderingContext2D.prototype.getImageData=function(){"
        + "var r=origGet.apply(this,arguments);try{noise(r.data)}catch(e){}return r};"
        + "var origUrl=HTMLCanvasElement.prototype.toDataURL;"
        + "HTMLCanvasElement.prototype.toDataURL=function(){"
        + "try{var c=this.getContext('2d');if(c){var d=c.getImageData(0,0,"
        + "Math.min(8,this.width),Math.min(8,this.height));c.putImageData(d,0,0)}}catch(e){}"
        + "return origUrl.apply(this,arguments)}}catch(e){}"
        + "try{var gp=WebGLRenderingContext.prototype.getParameter;"
        + "WebGLRenderingContext.prototype.getParameter=function(p){"
        + "if(p===37445)return 'Sora';if(p===37446)return 'Sora GPU';"
        + "return gp.apply(this,arguments)}}catch(e){}"
        + "try{Object.defineProperty(navigator,'getBattery',"
        + "{value:function(){return Promise.reject(new Error('blocked'))}})}catch(e){}"
        + "try{Object.defineProperty(navigator,'hardwareConcurrency',{get:function(){return 4}});"
        + "Object.defineProperty(navigator,'deviceMemory',{get:function(){return 4}})}catch(e){}"
        + "})()";

    void injectAntiFingerprint(WebView v) {
        if (antiFpOn()) v.evaluateJavascript(ANTI_FP_JS, null);
    }

    // ============================================ battery-aware BG video
    android.content.BroadcastReceiver batteryReceiver;
    boolean batterySaverOn() {
        return a.prefs.getBoolean("batteryVideoSaver", true);
    }

    void registerBattery() {
        try {
            batteryReceiver = new android.content.BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    try { checkBattery(i); } catch (Throwable ignored) {}
                }
            };
            IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            Intent sticky;
            if (Build.VERSION.SDK_INT >= 33) {
                sticky = a.registerReceiver(batteryReceiver, filter,
                    Context.RECEIVER_NOT_EXPORTED);
            } else {
                sticky = a.registerReceiver(batteryReceiver, filter);
            }
            if (sticky != null) checkBattery(sticky);
        } catch (Throwable ignored) {
            // Battery saver is optional; never crash launch for it.
            batteryReceiver = null;
        }
    }

    /** Re-read sticky battery state without re-registering the receiver. */
    void registerBatteryCheckOnly() {
        try {
            Intent sticky = a.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (sticky != null) checkBattery(sticky);
        } catch (Exception ignored) {}
    }

    void checkBattery(Intent i) {
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
            || status == BatteryManager.BATTERY_STATUS_FULL;
        int pct = scale > 0 && level >= 0 ? level * 100 / scale : 100;
        boolean pause = batterySaverOn() && pct <= 20 && !charging;
        if (a.uiReady) a.evalUi("window.nativeBattery && nativeBattery(" + pause + ")");
    }

    void destroy() {
        stopDropQuiet();
        try {
            if (batteryReceiver != null) a.unregisterReceiver(batteryReceiver);
        } catch (Exception ignored) {}
        batteryReceiver = null;
        pendingSave = null;
        pool.shutdownNow();
    }

    void stopDropQuiet() {
        dropRunning = false;
        try { if (dropSocket != null) dropSocket.close(); } catch (Exception ignored) {}
        dropSocket = null;
    }
}
