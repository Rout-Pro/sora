package com.gyan.sora;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Environment;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Sora 3.3 upgrade pack: Agent mode, pinch-to-summarize, Read Aloud,
 * Private Vault, page Translate, tab auto-archive and Offline Library.
 * Heavy work (network translate, SQLite, file moves) runs on bgPool.
 */
class UpgradeFeatures {
    final MainActivity a;
    UpgradeFeatures(MainActivity a) { this.a = a; }

    // ------------------------------------------------------------ pinch
    float pinchStartDist = 0f;
    boolean pinchFired = false;

    boolean pinchOn() { return a.prefs.getBoolean("pinchSummarize", true); }

    /** Returns true when the gesture is consumed by pinch-to-summarize. */
    boolean handlePinch(MotionEvent ev) {
        if (!pinchOn() || a.tabs.isEmpty() || !a.pageVisible() || a.uiOverlay)
            return false;
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_POINTER_DOWN && ev.getPointerCount() == 2) {
            pinchStartDist = dist(ev);
            pinchFired = false;
            return false;
        }
        if (action == MotionEvent.ACTION_MOVE && ev.getPointerCount() == 2
                && pinchStartDist > 0) {
            float ratio = dist(ev) / pinchStartDist;
            if (ratio < 0.72f && !pinchFired) {
                pinchFired = true;
                a.haptic();
                a.uiToast("Pinch — summarizing page");
                a.spark();
                return true;
            }
            if (pinchFired) return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL
                || action == MotionEvent.ACTION_POINTER_UP) {
            boolean was = pinchFired;
            pinchStartDist = 0f;
            pinchFired = false;
            return was;
        }
        return pinchFired;
    }

    static float dist(MotionEvent ev) {
        float dx = ev.getX(0) - ev.getX(1), dy = ev.getY(0) - ev.getY(1);
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    // ------------------------------------------------------------ Agent mode
    static final String AGENT_JS =
        "(function(){function clean(s){return (s||'').replace(/\\s+/g,' ').trim()}"
        + "function vis(e){var r=e.getBoundingClientRect();var cs=getComputedStyle(e);"
        + "return r.width>0&&r.height>0&&cs.visibility!=='hidden'&&cs.display!=='none'}"
        + "var idn=0;function tag(e){if(!e.dataset.soraAgent)e.dataset.soraAgent='a'+(++idn);"
        + "return e.dataset.soraAgent}"
        + "var prices=[],seen={};"
        + "var priceRe=/(?:\\u20B9|Rs\\.?|INR|\\$|\\u20AC|\\u00A3)\\s?[\\d,]+(?:\\.\\d{1,2})?/g;"
        + "document.querySelectorAll('body *').forEach(function(e){"
        + "if(prices.length>=40||e.children.length>3||!vis(e))return;"
        + "var t=clean(e.innerText);if(!t||t.length>160)return;"
        + "var m=t.match(priceRe);if(!m)return;"
        + "var v=parseFloat(m[0].replace(/[^\\d.]/g,''));if(!v)return;"
        + "var key=m[0]+'|'+t.substring(0,60);if(seen[key])return;seen[key]=1;"
        + "var ctx='';var p=e.closest('li,article,div,td,tr');"
        + "if(p)ctx=clean(p.innerText).substring(0,180);"
        + "prices.push({text:m[0],value:v,context:ctx,id:tag(e)})});"
        + "prices.sort(function(x,y){return x.value-y.value});"
        + "var specs=[];"
        + "document.querySelectorAll('dl').forEach(function(dl){"
        + "var dts=dl.querySelectorAll('dt'),dds=dl.querySelectorAll('dd');"
        + "for(var i=0;i<Math.min(dts.length,dds.length)&&specs.length<30;i++)"
        + "specs.push({k:clean(dts[i].innerText),v:clean(dds[i].innerText)})});"
        + "document.querySelectorAll('table').forEach(function(tb){"
        + "tb.querySelectorAll('tr').forEach(function(tr){"
        + "if(specs.length>=40)return;var c=tr.querySelectorAll('th,td');"
        + "if(c.length===2){var k=clean(c[0].innerText),v=clean(c[1].innerText);"
        + "if(k&&v&&k.length<80)specs.push({k:k,v:v})}})});"
        + "var tables=[];"
        + "document.querySelectorAll('table').forEach(function(tb){"
        + "if(tables.length>=4)return;var rows=[];"
        + "tb.querySelectorAll('tr').forEach(function(tr){if(rows.length>=12)return;"
        + "var cells=[];tr.querySelectorAll('th,td').forEach(function(c){"
        + "cells.push(clean(c.innerText).substring(0,80))});"
        + "if(cells.length)rows.push(cells)});"
        + "if(rows.length>1)tables.push({caption:clean((tb.querySelector('caption')||{}).innerText||''),rows:rows})});"
        + "var links=[],lseen={};"
        + "document.querySelectorAll('a[href]').forEach(function(e){"
        + "if(links.length>=30||!vis(e))return;var h=e.href;"
        + "if(!/^https?:/.test(h)||lseen[h])return;lseen[h]=1;"
        + "var t=clean(e.innerText)||h;links.push({text:t.substring(0,90),href:h,id:tag(e)})});"
        + "var bodyText=document.body?document.body.innerText:'';"
        + "var emails=(bodyText.match(/[\\w.+-]+@[\\w-]+\\.[\\w.]+/g)||[]).slice(0,8);"
        + "var phones=(bodyText.match(/(?:\\+91[\\s-]?)?[6-9]\\d{4}[\\s-]?\\d{5}/g)||[]).slice(0,8);"
        + "var dates=[];var dre=/\\b(?:\\d{1,2}[\\/\\-.]\\d{1,2}[\\/\\-.]\\d{2,4}|\\d{1,2}\\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{4}|(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{1,2},?\\s+\\d{4})\\b/g;"
        + "var dm;while((dm=dre.exec(bodyText))&&dates.length<15)dates.push(dm[0]);"
        + "var sensitive=[];"
        + "document.querySelectorAll('input').forEach(function(i){"
        + "var t=(i.type||'').toLowerCase(),n=((i.name||'')+' '+(i.id||'')+' '+(i.autocomplete||'')).toLowerCase();"
        + "if(t==='password')sensitive.push('password');"
        + "else if(/card|cvv|upi|pay|bank|account/.test(n))sensitive.push('payment');"
        + "else if(/otp|aadhaar|pan|ssn|dob|birth/.test(n))sensitive.push('personal')});"
        + "var actions=[];"
        + "document.querySelectorAll('button,input[type=submit],input[type=button],a[role=button]').forEach(function(e){"
        + "if(actions.length>=15||!vis(e))return;"
        + "var t=clean(e.innerText||e.value||'');if(!t||t.length>60)return;"
        + "var f=e.closest('form');"
        + "var isSubmit=(e.type==='submit')||(f&&e.tagName==='BUTTON'&&(!e.type||e.type==='submit'));"
        + "actions.push({text:t,id:tag(e),submit:!!isSubmit})});"
        + "var hasReviews=!!document.querySelector('[id*=review i],[class*=review i],[id*=rating i]')"
        + "||/reviews?/i.test(bodyText.substring(0,4000));"
        + "return JSON.stringify({title:document.title,url:location.href,prices:prices,"
        + "specs:specs,tables:tables,links:links,emails:emails,phones:phones,"
        + "dates:dates,sensitive:sensitive,actions:actions,hasReviews:hasReviews})})()";

    JSONObject lastAgent;

    void agentExtract() {
        if (a.cur().home || a.cur().web == null) {
            a.uiToast("Open a page first, then Agent mode");
            return;
        }
        a.uiToast("Agent reading page…");
        a.cur().web.evaluateJavascript(AGENT_JS, v -> {
            String json = MainActivity.decodeJsString(v);
            try {
                lastAgent = new JSONObject(json);
            } catch (Exception e) {
                a.uiAi("Agent mode", "Could not read this page's structure.");
                return;
            }
            if (a.uiReady) a.evalUi("window.nativeAgentCard && nativeAgentCard("
                + lastAgent.toString() + ")");
        });
    }

    void agentCommand(String cmdRaw) {
        String cmd = cmdRaw == null ? "" : cmdRaw.trim().toLowerCase(Locale.US);
        if (cmd.isEmpty()) { agentExtract(); return; }
        if (a.cur().home || a.cur().web == null) {
            a.uiToast("Open a page first");
            return;
        }
        if (cmd.contains("cheap") || cmd.contains("lowest") || cmd.contains("sasta")) {
            agentExtractThen(() -> {
                JSONArray prices = lastAgent.optJSONArray("prices");
                if (prices == null || prices.length() == 0) {
                    a.uiToast("No prices found on this page");
                    return;
                }
                JSONObject best = prices.optJSONObject(0);
                highlight(best.optString("id"));
                a.uiToast("Cheapest: " + best.optString("text"));
            });
        } else if (cmd.contains("date")) {
            highlightDates();
        } else if (cmd.contains("review")) {
            scrollToReviews();
        } else if (cmd.contains("contact") || cmd.contains("phone")
                || cmd.contains("email") || cmd.contains("spec")
                || cmd.contains("table") || cmd.contains("link")
                || cmd.contains("price") || cmd.contains("compare")) {
            agentExtract();
        } else {
            // Free-form guided command: extract, then let AI answer from data.
            agentExtractThen(() -> {
                if (!a.aiConfigured()) {
                    a.uiToast("Agent data shown — add an AI key for free-form commands");
                    return;
                }
                a.streamAi("You are Sora Agent. Answer the command using ONLY this "
                    + "extracted page data (prices, specs, tables, links, contacts). "
                    + "Never invent. Command: " + cmdRaw + "\n\nData:\n"
                    + lastAgent.toString().substring(0,
                        Math.min(9000, lastAgent.toString().length())),
                    "Sora Agent", com.gyan.sora.engine.SoraAIEngine.Task.FAST);
            });
        }
    }

    void agentExtractThen(Runnable then) {
        a.cur().web.evaluateJavascript(AGENT_JS, v -> {
            try { lastAgent = new JSONObject(MainActivity.decodeJsString(v)); }
            catch (Exception e) { lastAgent = new JSONObject(); }
            if (a.uiReady) a.evalUi("window.nativeAgentCard && nativeAgentCard("
                + lastAgent.toString() + ")");
            then.run();
        });
    }

    void highlight(String id) {
        if (id == null || id.isEmpty() || a.cur().web == null) return;
        a.cur().web.evaluateJavascript(
            "(function(){var e=document.querySelector('[data-sora-agent=\""
            + id + "\"]');if(!e)return;"
            + "e.scrollIntoView({behavior:'smooth',block:'center'});"
            + "var old=e.style.outline;e.style.outline='3px solid #FFD84D';"
            + "e.style.outlineOffset='3px';e.style.borderRadius='8px';"
            + "setTimeout(function(){e.style.outline=old},5000)})()", null);
    }

    void highlightDates() {
        if (a.cur().web == null) return;
        a.cur().web.evaluateJavascript(
            "(function(){var re=/\\b(?:\\d{1,2}[\\/\\-.]\\d{1,2}[\\/\\-.]\\d{2,4}|"
            + "\\d{1,2}\\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{4}|"
            + "(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{1,2},?\\s+\\d{4})\\b/g;"
            + "var n=0,first=null;"
            + "var walker=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT);"
            + "var nodes=[];while(walker.nextNode())nodes.push(walker.currentNode);"
            + "nodes.forEach(function(node){var p=node.parentNode;"
            + "if(!p||/SCRIPT|STYLE/.test(p.nodeName))return;"
            + "if(re.test(node.nodeValue)){re.lastIndex=0;"
            + "var span=document.createElement('span');"
            + "span.innerHTML=node.nodeValue.replace(/&/g,'&amp;').replace(/</g,'&lt;')"
            + ".replace(re,'<mark style=\"background:#FFD84D;color:#000;border-radius:4px;padding:0 3px\">$&</mark>');"
            + "p.replaceChild(span,node);n++;if(!first)first=span}});"
            + "if(first)first.scrollIntoView({behavior:'smooth',block:'center'});"
            + "return n})()",
            v -> a.uiToast("Dates highlighted on page"));
    }

    void scrollToReviews() {
        if (a.cur().web == null) return;
        a.cur().web.evaluateJavascript(
            "(function(){var e=document.querySelector('[id*=review i],[class*=review i],"
            + "[id*=rating i],[class*=rating i]');"
            + "if(!e){var all=document.querySelectorAll('h1,h2,h3,h4,div,span');"
            + "for(var i=0;i<all.length;i++){var t=(all[i].innerText||'').trim();"
            + "if(/^reviews?$/i.test(t)||/customer reviews/i.test(t)){e=all[i];break}}}"
            + "if(e){e.scrollIntoView({behavior:'smooth',block:'start'});return 'ok'}"
            + "window.scrollTo({top:document.body.scrollHeight*0.7,behavior:'smooth'});"
            + "return 'fallback'})()",
            v -> a.uiToast("Scrolled to reviews"));
    }

    /**
     * Confirmation gate: every Agent click / submit / navigation needs an
     * explicit user tap on Allow. Password, payment and personal-data
     * forms are never auto-submitted or auto-filled.
     */
    void agentGate(JSONObject p) {
        String type = p.optString("type", "nav");
        String label = p.optString("label", "");
        String href = p.optString("href", "");
        String id = p.optString("id", "");
        JSONArray sensitive = lastAgent != null
            ? lastAgent.optJSONArray("sensitive") : null;
        boolean hasSensitive = sensitive != null && sensitive.length() > 0;
        if ("submit".equals(type) && hasSensitive) {
            new AlertDialog.Builder(a)
                .setTitle("Agent stopped")
                .setMessage("This page has password / payment / personal-data "
                    + "fields. Sora Agent never fills or submits those — "
                    + "please do it yourself.")
                .setPositiveButton("OK", null).show();
            return;
        }
        String what = "nav".equals(type)
            ? "Open this link?\n\n" + label + "\n" + href
            : "submit".equals(type)
                ? "Submit this form?\n\n" + label
                : "Click this on the page?\n\n" + label;
        new AlertDialog.Builder(a)
            .setTitle("Agent confirmation")
            .setMessage(what + "\n\nAgent never enters passwords, payment "
                + "or personal details.")
            .setPositiveButton("Allow", (d, w) -> {
                if ("nav".equals(type)) {
                    if (href.startsWith("http")) a.loadIn(a.cur(), href);
                } else if (a.cur().web != null && !id.isEmpty()) {
                    String js = "submit".equals(type)
                        ? "(function(){var e=document.querySelector("
                            + "'[data-sora-agent=\"" + id + "\"]');"
                            + "if(!e)return;var f=e.closest('form');"
                            + "if(f){if(f.querySelector('input[type=password]'))return;"
                            + "f.requestSubmit?f.requestSubmit():f.submit()}"
                            + "else e.click()})()"
                        : "(function(){var e=document.querySelector("
                            + "'[data-sora-agent=\"" + id + "\"]');"
                            + "if(e){e.scrollIntoView({block:'center'});e.click()}})()";
                    a.cur().web.evaluateJavascript(js, null);
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    // ------------------------------------------------------------ Read Aloud
    TextToSpeech tts;
    boolean ttsReady = false, ttsPlaying = false;
    List<String> ttsParas = new ArrayList<>();
    int ttsIndex = 0;
    float ttsSpeed = 1f;
    String ttsTitle = "Sora Read Aloud";
    int ttsGen = 0;
    boolean readBarVisible = false;

    void readAloud(String suppliedText) {
        if (suppliedText != null && suppliedText.trim().length() > 20) {
            ttsTitle = "Sora Read Aloud";
            startReadAloud(suppliedText);
            return;
        }
        if (a.cur().home || a.cur().web == null) {
            a.uiToast("Open a page first, then Read Aloud");
            return;
        }
        ttsTitle = a.cur().title == null ? "Sora Read Aloud" : a.cur().title;
        a.extractPageText(60000, text -> {
            if (text == null || text.trim().isEmpty())
                a.uiToast("No readable text on this page");
            else startReadAloud(text);
        });
    }

    void startReadAloud(String text) {
        ttsParas = new ArrayList<>();
        for (String p : text.split("\\n\\s*\\n")) {
            String t = p.replaceAll("\\s+", " ").trim();
            if (t.length() > 1) ttsParas.add(t);
        }
        if (ttsParas.isEmpty()) {
            String t = text.replaceAll("\\s+", " ").trim();
            for (int i = 0; i < t.length(); i += 600)
                ttsParas.add(t.substring(i, Math.min(t.length(), i + 600)));
        }
        ttsIndex = 0;
        ensureTts(() -> speakCurrent());
        showReadBar();
    }

    void ensureTts(Runnable then) {
        if (tts != null && ttsReady) { then.run(); return; }
        if (tts != null) { a.handler.postDelayed(() -> ensureTts(then), 400); return; }
        tts = new TextToSpeech(a, status -> {
            ttsReady = status == TextToSpeech.SUCCESS;
            if (!ttsReady) {
                a.uiToast("Text-to-speech not available on this phone");
                if (tts != null) { tts.shutdown(); tts = null; }
                readBarVisible = false;
                if (a.uiReady) a.evalUi(
                    "window.nativeReadAloudClose && nativeReadAloudClose()");
                return;
            }
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) {}
                @Override public void onDone(String id) {
                    a.runOnUiThread(() -> {
                        if (!ttsPlaying) return;
                        String[] parts = id.split(":");
                        if (parts.length == 3
                                && Integer.parseInt(parts[0]) == ttsGen
                                && "last".equals(parts[2])) {
                            if (ttsIndex < ttsParas.size() - 1) {
                                ttsIndex++;
                                speakCurrent();
                            } else {
                                ttsPlaying = false;
                                showReadBar();
                                pushMediaState();
                            }
                        }
                    });
                }
                @Override public void onError(String id) {}
            });
            then.run();
        });
    }

    Locale ttsLocale() {
        String all = ttsParas.isEmpty() ? "" : ttsParas.get(0);
        for (int i = 0; i < Math.min(all.length(), 500); i++) {
            char c = all.charAt(i);
            if (c >= 0x0900 && c <= 0x097F) return new Locale("hi", "IN");
        }
        String pref = a.prefs.getString("ttsLang", "auto");
        if ("hi".equals(pref)) return new Locale("hi", "IN");
        return new Locale("en", "IN");
    }

    void speakCurrent() {
        if (tts == null || !ttsReady || ttsParas.isEmpty()) return;
        ttsGen++;
        tts.stop();
        Locale loc = ttsLocale();
        int r = tts.setLanguage(loc);
        if (r == TextToSpeech.LANG_MISSING_DATA
                || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(new Locale("en", "IN"));
            a.uiToast("Hindi voice not installed — using English voice");
        }
        tts.setSpeechRate(ttsSpeed);
        String para = ttsParas.get(ttsIndex);
        List<String> chunks = new ArrayList<>();
        for (String s : para.split("(?<=[.!?।])\\s+")) {
            String t = s.trim();
            if (t.isEmpty()) continue;
            while (t.length() > 350) {
                chunks.add(t.substring(0, 350));
                t = t.substring(350);
            }
            chunks.add(t);
        }
        if (chunks.isEmpty()) chunks.add(para);
        Bundle params = new Bundle();
        for (int i = 0; i < chunks.size(); i++) {
            String id = ttsGen + ":" + i + ":"
                + (i == chunks.size() - 1 ? "last" : "mid");
            tts.speak(chunks.get(i),
                i == 0 ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD,
                params, id);
        }
        ttsPlaying = true;
        showReadBar();
        pushMediaState();
    }

    void showReadBar() {
        readBarVisible = true;
        if (!a.uiReady) return;
        try {
            JSONObject o = new JSONObject();
            o.put("playing", ttsPlaying);
            o.put("speed", ttsSpeed);
            o.put("index", ttsIndex + 1);
            o.put("total", Math.max(1, ttsParas.size()));
            o.put("title", ttsTitle);
            a.evalUi("window.nativeReadAloud && nativeReadAloud(" + o + ")");
        } catch (Exception ignored) {}
    }

    void pushMediaState() {
        Intent in = new Intent(a, MediaService.class);
        in.putExtra("mode", "readaloud");
        in.putExtra("title", ttsTitle);
        in.putExtra("playing", ttsPlaying);
        try {
            if (Build.VERSION.SDK_INT >= 26) a.startForegroundService(in);
            else a.startService(in);
        } catch (Exception ignored) {}
    }

    /** play / pause / next / prev / stop — UI bar, notification, MediaSession. */
    void readAloudControl(String action) {
        if (action == null) return;
        switch (action) {
            case "play":
                if (!ttsParas.isEmpty()) ensureTts(this::speakCurrent);
                break;
            case "pause":
                ttsPlaying = false;
                ttsGen++;
                if (tts != null) tts.stop();
                showReadBar();
                pushMediaState();
                break;
            case "next":
                if (ttsIndex < ttsParas.size() - 1) {
                    ttsIndex++;
                    if (ttsPlaying) speakCurrent(); else showReadBar();
                }
                break;
            case "prev":
                if (ttsIndex > 0) {
                    ttsIndex--;
                    if (ttsPlaying) speakCurrent(); else showReadBar();
                }
                break;
            case "stop":
                readBarVisible = false;
                ttsPlaying = false;
                ttsGen++;
                if (tts != null) tts.stop();
                if (a.uiReady)
                    a.evalUi("window.nativeReadAloudClose && nativeReadAloudClose()");
                if (a.bgAudioOn()) a.startMediaService();
                else a.stopService(new Intent(a, MediaService.class));
                break;
        }
    }

    void readAloudSpeed(double speed) {
        if (speed == 1 || speed == 1.25 || speed == 1.5 || speed == 2)
            ttsSpeed = (float) speed;
        if (ttsPlaying) speakCurrent();
        else showReadBar();
    }

    void destroyTts() {
        if (tts != null) { tts.stop(); tts.shutdown(); tts = null; }
    }

    // ------------------------------------------------------------ Private Vault
    boolean vaultUnlocked = false;
    boolean vaultViewerOpen = false;

    File vaultDir() {
        File d = new File(a.getFilesDir(), "sora_vault");
        if (!d.exists()) d.mkdirs();
        File nomedia = new File(d, ".nomedia");
        try { if (!nomedia.exists()) nomedia.createNewFile(); }
        catch (Exception ignored) {}
        return d;
    }

    void vaultOpen() {
        gateVault(() -> {
            vaultUnlocked = true;
            showVault();
        });
    }

    void showVault() {
        JSONArray arr = new JSONArray();
        File[] files = vaultDir().listFiles();
        if (files != null) {
            java.util.Arrays.sort(files,
                (x, y) -> Long.compare(y.lastModified(), x.lastModified()));
            for (File f : files) {
                if (f.isDirectory() || f.getName().equals(".nomedia")) continue;
                try {
                    JSONObject o = new JSONObject();
                    o.put("name", f.getName());
                    o.put("size", f.length());
                    o.put("kind", vaultKind(f.getName()));
                    arr.put(o);
                } catch (Exception ignored) {}
            }
        }
        if (a.uiReady)
            a.evalUi("window.nativeVault && nativeVault(" + arr + ")");
    }

    static String vaultKind(String name) {
        String l = name.toLowerCase(Locale.US);
        if (l.matches(".*\\.(mp4|webm|mkv|mov)$")) return "video";
        if (l.matches(".*\\.(jpg|jpeg|png|webp|gif)$")) return "photo";
        if (l.matches(".*\\.(mp3|m4a|ogg|wav)$")) return "audio";
        if (l.endsWith(".txt")) return "text";
        return "file";
    }

    void gateVault(Runnable action) {
        if (vaultUnlocked) { action.run(); return; }
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                BiometricManager bm = a.getSystemService(BiometricManager.class);
                int can = bm == null ? BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE
                    : bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
                if (can == BiometricManager.BIOMETRIC_SUCCESS) {
                    BiometricPrompt prompt = new BiometricPrompt.Builder(a)
                        .setTitle("Private Vault")
                        .setSubtitle("Confirm to open your vault")
                        .setAllowedAuthenticators(
                            BiometricManager.Authenticators.BIOMETRIC_WEAK
                                | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                        .build();
                    prompt.authenticate(new CancellationSignal(),
                        a.getMainExecutor(),
                        new BiometricPrompt.AuthenticationCallback() {
                            @Override public void onAuthenticationSucceeded(
                                    BiometricPrompt.AuthenticationResult r) {
                                action.run();
                            }
                            @Override public void onAuthenticationError(
                                    int code, CharSequence msg) {
                                pinGate(action);
                            }
                        });
                    return;
                }
            } catch (Exception ignored) {}
        }
        pinGate(action);
    }

    /** PIN fallback when no biometric / device credential is enrolled. */
    void pinGate(Runnable action) {
        boolean hasPin = a.prefs.contains("vaultPinHash");
        EditText input = new EditText(a);
        input.setInputType(InputType.TYPE_CLASS_NUMBER
            | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint(hasPin ? "Vault PIN" : "Set a 4+ digit Vault PIN");
        new AlertDialog.Builder(a)
            .setTitle(hasPin ? "Private Vault PIN" : "Create Vault PIN")
            .setMessage(hasPin ? "Enter your vault PIN."
                : "No fingerprint/PIN lock found on this phone. "
                    + "Set a Sora Vault PIN instead.")
            .setView(input)
            .setPositiveButton(hasPin ? "Unlock" : "Set PIN", (d, w) -> {
                String pin = input.getText().toString().trim();
                if (pin.length() < 4) {
                    a.uiToast("PIN must be at least 4 digits");
                    return;
                }
                if (!hasPin) {
                    a.prefs.edit().putString("vaultPinHash", sha256(pin)).apply();
                    action.run();
                } else if (sha256(pin).equals(
                        a.prefs.getString("vaultPinHash", ""))) {
                    action.run();
                } else {
                    a.uiToast("Wrong PIN");
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(("sora-vault:" + s)
                .getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }

    void vaultLock() { vaultUnlocked = false; }

    File vaultFile(String name) {
        String safe = new File(name == null ? "" : name).getName();
        return new File(vaultDir(), safe);
    }

    void vaultFileAction(String name, String action) {
        gateVault(() -> {
            vaultUnlocked = true;
            File f = vaultFile(name);
            if (!f.exists()) { a.uiToast("File not found in vault"); return; }
            switch (action == null ? "open" : action) {
                case "delete":
                    new AlertDialog.Builder(a)
                        .setTitle("Delete from Vault?")
                        .setMessage(f.getName())
                        .setPositiveButton("Delete", (d, w) -> {
                            f.delete();
                            a.uiToast("Deleted from Vault");
                            showVault();
                        })
                        .setNegativeButton("Cancel", null).show();
                    break;
                case "moveOut":
                    a.bgPool.execute(() -> {
                        boolean ok = moveOutOfVault(f);
                        a.runOnUiThread(() -> {
                            a.uiToast(ok ? "Moved to Downloads/Sora"
                                : "Could not move file out");
                            showVault();
                            a.sync();
                        });
                    });
                    break;
                default:
                    openVaultFile(f);
            }
        });
    }

    boolean moveOutOfVault(File f) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, f.getName());
                v.put(MediaStore.Downloads.MIME_TYPE,
                    DownloadEngine.mimeOf(f.getName()));
                v.put(MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/Sora");
                v.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri uri = a.getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri == null) return false;
                try (InputStream in = new FileInputStream(f);
                     OutputStream out = a.getContentResolver()
                         .openOutputStream(uri)) {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
                v.clear();
                v.put(MediaStore.Downloads.IS_PENDING, 0);
                a.getContentResolver().update(uri, v, null, null);
            } else {
                File dir = new File(Environment
                    .getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS), "Sora");
                dir.mkdirs();
                DownloadEngine.copyFile(f, new File(dir, f.getName()));
            }
            f.delete();
            return true;
        } catch (Exception e) { return false; }
    }

    /** In-app vault viewer: video player / photo viewer / text. */
    void openVaultFile(File f) {
        String kind = vaultKind(f.getName());
        a.fullBox.removeAllViews();
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.BLACK);
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(a.dp(12), a.dp(36), a.dp(12), a.dp(8));
        Button close = new Button(a);
        close.setText("← Vault");
        close.setOnClickListener(v -> closeVaultViewer());
        TextView title = new TextView(a);
        title.setText(f.getName());
        title.setTextColor(Color.WHITE);
        title.setPadding(a.dp(10), 0, 0, 0);
        bar.addView(close);
        bar.addView(title);
        col.addView(bar);
        if ("video".equals(kind) || "audio".equals(kind)) {
            VideoView vv = new VideoView(a);
            vv.setVideoPath(f.getAbsolutePath());
            MediaController mc = new MediaController(a);
            mc.setAnchorView(vv);
            vv.setMediaController(mc);
            col.addView(vv, new LinearLayout.LayoutParams(-1, 0, 1f));
            vv.setOnPreparedListener(mp -> vv.start());
        } else if ("photo".equals(kind)) {
            ImageView iv = new ImageView(a);
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            BitmapFactory.Options opts = new BitmapFactory.Options();
            int sample = 1;
            while (bounds.outWidth / sample > 1600
                    || bounds.outHeight / sample > 1600) sample *= 2;
            opts.inSampleSize = sample;
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
            if (bmp != null) iv.setImageBitmap(bmp);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            col.addView(iv, new LinearLayout.LayoutParams(-1, 0, 1f));
        } else {
            ScrollView sv = new ScrollView(a);
            TextView tv = new TextView(a);
            tv.setTextColor(Color.WHITE);
            tv.setPadding(a.dp(16), a.dp(8), a.dp(16), a.dp(24));
            tv.setTextIsSelectable(true);
            a.bgPool.execute(() -> {
                String text;
                try {
                    byte[] data = new byte[(int) Math.min(f.length(), 200000)];
                    try (FileInputStream in = new FileInputStream(f)) {
                        int n = in.read(data);
                        text = new String(data, 0, Math.max(0, n),
                            StandardCharsets.UTF_8);
                    }
                } catch (Exception e) {
                    text = "Preview not available for this file type.";
                }
                final String shown = text;
                a.runOnUiThread(() -> tv.setText(shown));
            });
            sv.addView(tv);
            col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        }
        a.fullBox.addView(col, new FrameLayout.LayoutParams(-1, -1));
        a.fullBox.setVisibility(View.VISIBLE);
        vaultViewerOpen = true;
    }

    void closeVaultViewer() {
        vaultViewerOpen = false;
        a.fullBox.removeAllViews();
        a.fullBox.setVisibility(View.GONE);
        a.refreshTabVisibility();
        if (vaultUnlocked) showVault();
    }

    void moveDownloadToVault(long id) {
        DownloadEngine.Job job = null;
        synchronized (a.downloadEngine.jobs) {
            for (DownloadEngine.Job j : a.downloadEngine.jobs)
                if (j.id == id) job = j;
        }
        if (job == null) { a.uiToast("Download not found"); return; }
        if (job.vault) { a.uiToast("Already in Private Vault"); return; }
        final DownloadEngine.Job j = job;
        gateVault(() -> {
            vaultUnlocked = true;
            a.uiToast("Moving to Vault…");
            a.bgPool.execute(() -> {
                boolean ok = copyDownloadIntoVault(j);
                a.runOnUiThread(() -> {
                    if (ok) {
                        j.vault = true;
                        j.savedPath = "Private Vault/" + vaultNameFor(j);
                        a.downloadEngine.persist();
                        a.uiToast("Moved to Private Vault 🔒");
                    } else {
                        a.uiToast("Could not find the downloaded file to move");
                    }
                    a.sync();
                });
            });
        });
    }

    String vaultNameFor(DownloadEngine.Job j) {
        String name = DownloadEngine.sanitize(j.title);
        if (!name.contains(".")) name += DownloadEngine.extOf(j.url);
        return name;
    }

    boolean copyDownloadIntoVault(DownloadEngine.Job j) {
        File dest = new File(vaultDir(), vaultNameFor(j));
        try {
            // 1) Absolute path (older Android / direct file).
            if (j.savedPath != null && j.savedPath.startsWith("/")) {
                File src = new File(j.savedPath);
                if (src.exists()) {
                    DownloadEngine.copyFile(src, dest);
                    src.delete();
                    return dest.exists() && dest.length() > 0;
                }
            }
            // 2) Public Downloads/Sora file.
            File pub = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), "Sora/" + vaultNameFor(j));
            if (pub.exists()) {
                DownloadEngine.copyFile(pub, dest);
                pub.delete();
                return dest.exists() && dest.length() > 0;
            }
            // 3) MediaStore Downloads entry by display name.
            if (Build.VERSION.SDK_INT >= 29) {
                Cursor c = a.getContentResolver().query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    new String[]{MediaStore.Downloads._ID},
                    MediaStore.Downloads.DISPLAY_NAME + "=?",
                    new String[]{vaultNameFor(j)}, null);
                if (c != null && c.moveToFirst()) {
                    long mid = c.getLong(0);
                    c.close();
                    Uri uri = Uri.withAppendedPath(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        String.valueOf(mid));
                    try (InputStream in = a.getContentResolver()
                             .openInputStream(uri);
                         OutputStream out = new FileOutputStream(dest)) {
                        byte[] buf = new byte[65536];
                        int n;
                        while (in != null && (n = in.read(buf)) > 0)
                            out.write(buf, 0, n);
                    }
                    try { a.getContentResolver().delete(uri, null, null); }
                    catch (Exception ignored) {}
                    return dest.exists() && dest.length() > 0;
                }
                if (c != null) c.close();
            }
        } catch (Exception ignored) {}
        return false;
    }

    void moveBookmarkToVault(int folderIdx, int itemIdx) {
        try {
            JSONArray folders = a.jsonArr("bookmarkFolders");
            JSONObject folder = folders.optJSONObject(folderIdx);
            if (folder == null) return;
            JSONArray items = folder.optJSONArray("items");
            if (items == null || itemIdx < 0 || itemIdx >= items.length())
                return;
            String item = items.optString(itemIdx);
            gateVault(() -> {
                vaultUnlocked = true;
                a.bgPool.execute(() -> {
                    try {
                        String host = item.replaceFirst("^https?://", "")
                            .split("/")[0].replaceAll("[^A-Za-z0-9.-]", "_");
                        File f = new File(vaultDir(),
                            "bookmark-" + host + ".txt");
                        String url = item.startsWith("http")
                            ? item : "https://" + item;
                        try (FileOutputStream out = new FileOutputStream(f)) {
                            out.write((url + "\nSaved from Sora Bookmarks\n")
                                .getBytes(StandardCharsets.UTF_8));
                        }
                        JSONArray kept = new JSONArray();
                        for (int i = 0; i < items.length(); i++)
                            if (i != itemIdx) kept.put(items.optString(i));
                        folder.put("items", kept);
                        a.prefs.edit().putString("bookmarkFolders",
                            folders.toString()).apply();
                        a.runOnUiThread(() -> {
                            a.uiToast("Bookmark moved to Private Vault 🔒");
                            a.sync();
                        });
                    } catch (Exception e) {
                        a.runOnUiThread(() ->
                            a.uiToast("Could not move bookmark"));
                    }
                });
            });
        } catch (Exception ignored) {}
    }

    // ------------------------------------------------------------ Translate page
    boolean translated = false;

    static final String TRANSLATE_COLLECT_JS =
        "(function(){if(window.__soraTranslated)return 'ALREADY';"
        + "var nodes=[],out=[];"
        + "var walker=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT);"
        + "while(walker.nextNode()){var n=walker.currentNode;var p=n.parentNode;"
        + "if(!p||/SCRIPT|STYLE|NOSCRIPT|CODE|PRE|TEXTAREA/.test(p.nodeName))continue;"
        + "var t=n.nodeValue;if(!t||t.trim().length<2)continue;"
        + "if(!/[A-Za-z\\u0900-\\u097F]/.test(t))continue;"
        + "var r=p.getBoundingClientRect();if(r.width===0&&r.height===0)continue;"
        + "nodes.push(n);out.push(t);if(out.length>=350)break}"
        + "window.__soraOrigNodes=nodes;"
        + "window.__soraOrigTexts=out.slice();"
        + "return JSON.stringify(out)})()";

    void translatePage(String targetRaw) {
        if (a.cur().home || a.cur().web == null) {
            a.uiToast("Open a page first, then Translate");
            return;
        }
        if (translated) { translateRevert(); return; }
        a.cur().web.evaluateJavascript(TRANSLATE_COLLECT_JS, v -> {
            String json = MainActivity.decodeJsString(v);
            if ("ALREADY".equals(json)) { translateRevert(); return; }
            JSONArray arr;
            try { arr = new JSONArray(json); }
            catch (Exception e) { arr = new JSONArray(); }
            if (arr.length() == 0) {
                a.uiToast("No text found to translate");
                return;
            }
            List<String> texts = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++)
                texts.add(arr.optString(i));
            String target = targetRaw == null ? "auto" : targetRaw;
            if ("auto".equals(target)) {
                target = hasDevanagari(texts) ? "en" : "hi";
            }
            final String tl = target;
            a.uiToast("Translating page to "
                + ("hi".equals(tl) ? "Hindi" : "English") + "…");
            a.bgPool.execute(() -> {
                List<String> done = translateChunks(texts, tl);
                a.runOnUiThread(() -> {
                    if (done == null) {
                        a.uiToast("Translate failed — check connection");
                        return;
                    }
                    JSONArray out = new JSONArray();
                    for (String s : done) out.put(s);
                    String js = "(function(texts){var nodes=window.__soraOrigNodes||[];"
                        + "for(var i=0;i<nodes.length&&i<texts.length;i++){"
                        + "if(texts[i])nodes[i].nodeValue=texts[i]}"
                        + "window.__soraTranslated=true;"
                        + "var old=document.getElementById('sora-translate-banner');"
                        + "if(old)old.remove();"
                        + "var b=document.createElement('div');"
                        + "b.id='sora-translate-banner';"
                        + "b.style.cssText='position:fixed;left:12px;right:12px;top:12px;"
                        + "z-index:2147483647;background:rgba(10,10,15,.92);color:#fff;"
                        + "border:1px solid rgba(255,255,255,.25);border-radius:99px;"
                        + "padding:9px 14px;font:13px sans-serif;display:flex;"
                        + "justify-content:space-between;align-items:center;"
                        + "box-shadow:0 8px 30px rgba(0,0,0,.45)';"
                        + "b.innerHTML='<span>Translated \\u2022 "
                        + ("hi".equals(tl) ? "Hindi" : "English") + "</span>';"
                        + "var btn=document.createElement('button');"
                        + "btn.textContent='Show Original';"
                        + "btn.style.cssText='background:#FFD84D;color:#000;border:0;"
                        + "border-radius:99px;padding:6px 12px;font-weight:600';"
                        + "btn.onclick=function(){var ns=window.__soraOrigNodes||[];"
                        + "var os=window.__soraOrigTexts||[];"
                        + "for(var i=0;i<ns.length;i++)ns[i].nodeValue=os[i];"
                        + "window.__soraTranslated=false;b.remove()};"
                        + "b.appendChild(btn);document.body.appendChild(b)})("
                        + out.toString() + ")";
                    if (a.cur().web != null)
                        a.cur().web.evaluateJavascript(js, null);
                    translated = true;
                    a.uiToast("Translated • Show Original banner on page");
                    a.sync();
                });
            });
        });
    }

    void translateRevert() {
        if (a.cur().web != null) a.cur().web.evaluateJavascript(
            "(function(){var ns=window.__soraOrigNodes||[];"
            + "var os=window.__soraOrigTexts||[];"
            + "for(var i=0;i<ns.length;i++)ns[i].nodeValue=os[i];"
            + "window.__soraTranslated=false;"
            + "var b=document.getElementById('sora-translate-banner');"
            + "if(b)b.remove()})()", null);
        translated = false;
        a.uiToast("Original page restored");
        a.sync();
    }

    static boolean hasDevanagari(List<String> texts) {
        int dev = 0, lat = 0;
        for (String t : texts) {
            for (int i = 0; i < t.length(); i++) {
                char c = t.charAt(i);
                if (c >= 0x0900 && c <= 0x097F) dev++;
                else if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) lat++;
            }
            if (dev + lat > 2000) break;
        }
        return dev > lat;
    }

    /** Batch text nodes into chunks; layout is preserved node by node. */
    List<String> translateChunks(List<String> texts, String tl) {
        List<String> out = new ArrayList<>(texts);
        List<Integer> batchIdx = new ArrayList<>();
        StringBuilder batch = new StringBuilder();
        for (int i = 0; i <= texts.size(); i++) {
            boolean flush = i == texts.size()
                || batch.length() + texts.get(i).length() > 1400;
            if (flush && !batchIdx.isEmpty()) {
                List<String> parts = translateBatch(batch.toString(), tl);
                if (parts == null) return null;
                for (int k = 0; k < batchIdx.size() && k < parts.size(); k++) {
                    String orig = texts.get(batchIdx.get(k));
                    String lead = orig.startsWith(" ") ? " " : "";
                    String trail = orig.endsWith(" ") ? " " : "";
                    out.set(batchIdx.get(k), lead + parts.get(k).trim() + trail);
                }
                batchIdx.clear();
                batch.setLength(0);
            }
            if (i < texts.size()) {
                if (!batchIdx.isEmpty()) batch.append("\n@@@\n");
                batch.append(texts.get(i).trim());
                batchIdx.add(i);
            }
        }
        return out;
    }

    List<String> translateBatch(String text, String tl) {
        String result = translateGtx(text, tl);
        if (result == null) result = translateMyMemory(text, tl);
        if (result == null) return null;
        List<String> parts = new ArrayList<>();
        for (String p : result.split("@@@")) parts.add(p);
        return parts;
    }

    String httpGet(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000);
            c.setReadTimeout(20000);
            c.setRequestProperty("User-Agent", "SoraBrowser/3.3");
            if (c.getResponseCode() != 200) return null;
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[65536];
                StringBuilder sb = new StringBuilder();
                int n;
                while ((n = in.read(buf)) > 0)
                    sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
                return sb.toString();
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    String translateGtx(String text, String tl) {
        try {
            String url = "https://translate.googleapis.com/translate_a/single"
                + "?client=gtx&sl=auto&tl=" + tl + "&dt=t&q="
                + URLEncoder.encode(text, "UTF-8");
            String body = httpGet(url);
            if (body == null) return null;
            JSONArray root = new JSONArray(body);
            JSONArray segs = root.optJSONArray(0);
            if (segs == null) return null;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < segs.length(); i++) {
                JSONArray seg = segs.optJSONArray(i);
                if (seg != null) sb.append(seg.optString(0));
            }
            return sb.length() == 0 ? null : sb.toString();
        } catch (Exception e) { return null; }
    }

    String translateMyMemory(String text, String tl) {
        try {
            String pair = "hi".equals(tl) ? "en|hi" : "hi|en";
            String url = "https://api.mymemory.translated.net/get?q="
                + URLEncoder.encode(text, "UTF-8") + "&langpair=" + pair;
            String body = httpGet(url);
            if (body == null) return null;
            JSONObject o = new JSONObject(body);
            JSONObject data = o.optJSONObject("responseData");
            return data == null ? null : data.optString("translatedText", null);
        } catch (Exception e) { return null; }
    }

    // ------------------------------------------------------------ Auto-archive tabs
    String autoArchive() {
        return a.prefs.getString("autoArchive", "7d");
    }

    long archiveThresholdMs() {
        String v = autoArchive();
        if ("24h".equals(v)) return 24L * 60 * 60 * 1000;
        if ("7d".equals(v)) return 7L * 24 * 60 * 60 * 1000;
        return -1;
    }

    JSONArray archivedJson() {
        try {
            return new JSONArray(a.prefs.getString("archivedTabs", "[]"));
        } catch (Exception e) { return new JSONArray(); }
    }

    void saveArchived(JSONArray arr) {
        a.prefs.edit().putString("archivedTabs", arr.toString()).apply();
    }

    void archiveCheck() {
        long threshold = archiveThresholdMs();
        if (threshold < 0 || a.tabs.size() <= 1) return;
        long now = System.currentTimeMillis();
        List<MainActivity.Tab> victims = new ArrayList<>();
        for (MainActivity.Tab t : a.tabs) {
            if (t == a.cur() || t.home || t.incognito || t.url == null)
                continue;
            if (now - t.lastActive > threshold) victims.add(t);
        }
        for (MainActivity.Tab t : victims) archiveTabInternal(t, false);
        if (!victims.isEmpty())
            a.uiToast(victims.size() + " old tab(s) archived");
    }

    void archiveTabById(long id) {
        MainActivity.Tab t = a.tabById(id);
        if (t == null || t.home || t.url == null) {
            a.uiToast("Open a page tab to archive");
            return;
        }
        if (t.incognito) {
            a.uiToast("Incognito tabs are never archived");
            return;
        }
        archiveTabInternal(t, true);
    }

    void archiveTabInternal(MainActivity.Tab t, boolean toast) {
        try {
            JSONArray arr = archivedJson();
            JSONObject o = new JSONObject();
            o.put("title", t.title);
            o.put("url", t.url);
            o.put("archivedAt", System.currentTimeMillis());
            JSONArray out = new JSONArray();
            out.put(o);
            for (int i = 0; i < arr.length() && out.length() < 100; i++)
                out.put(arr.get(i));
            saveArchived(out);
        } catch (Exception ignored) {}
        if (a.tabs.size() <= 1) {
            a.cur().home = true;
            a.screen = "home";
            a.navTab = 0;
            a.refreshTabVisibility();
        } else {
            a.closeTab(t);
        }
        if (toast) a.uiToast("Tab archived");
        a.sync();
    }

    void restoreArchived(int index) {
        JSONArray arr = archivedJson();
        JSONObject o = arr.optJSONObject(index);
        if (o == null) return;
        String url = o.optString("url", "");
        JSONArray kept = new JSONArray();
        for (int i = 0; i < arr.length(); i++)
            if (i != index) kept.put(arr.opt(i));
        saveArchived(kept);
        if (!url.isEmpty()) {
            MainActivity.Tab t = a.createTab(false);
            a.active = a.tabs.indexOf(t);
            a.loadIn(t, url);
        }
        a.sync();
    }

    void deleteArchived(int index) {
        JSONArray arr = archivedJson();
        JSONArray kept = new JSONArray();
        for (int i = 0; i < arr.length(); i++)
            if (i != index) kept.put(arr.opt(i));
        saveArchived(kept);
        a.sync();
    }

    // ------------------------------------------------------------ Offline Library
    static class OfflineDb extends SQLiteOpenHelper {
        OfflineDb(Context ctx) { super(ctx, "sora_offline.db", null, 1); }
        @Override public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE offline(id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "title TEXT,url TEXT,html TEXT,text TEXT,saved_at INTEGER)");
        }
        @Override public void onUpgrade(SQLiteDatabase db, int o, int n) {}
    }

    OfflineDb offlineDb;
    volatile JSONArray offlineCache = new JSONArray();

    OfflineDb db() {
        if (offlineDb == null) offlineDb = new OfflineDb(a);
        return offlineDb;
    }

    static final String OFFLINE_EXTRACT_JS =
        "(function(){var clone=document.body?document.body.cloneNode(true):null;"
        + "if(!clone)return '';"
        + "clone.querySelectorAll('script,style,nav,header,footer,aside,form,"
        + "iframe,button,[class*=\\\"ad-\\\"],[class*=\\\"advert\\\"],"
        + "[class*=\\\"cookie\\\"],[class*=\\\"newsletter\\\"],"
        + "[class*=\\\"popup\\\"]').forEach(function(e){e.remove()});"
        + "clone.querySelectorAll('*').forEach(function(e){"
        + "for(var i=e.attributes.length-1;i>=0;i--){var at=e.attributes[i];"
        + "if(/^on/i.test(at.name)||at.name==='href'&&/^javascript:/i.test(at.value))"
        + "e.removeAttribute(at.name)}});"
        + "var art=clone.querySelector('article')||clone.querySelector('main')||clone;"
        + "var text=(art.innerText||'').replace(/\\n{3,}/g,'\\n\\n').trim();"
        + "return JSON.stringify({title:document.title,url:location.href,"
        + "html:art.innerHTML.substring(0,400000),"
        + "text:text.substring(0,120000)})})()";

    void saveOffline() {
        if (a.cur().incognito) {
            a.uiToast("Incognito pages are not saved offline");
            return;
        }
        if (a.cur().home || a.cur().web == null) {
            a.uiToast("Open a page first, then Save Offline");
            return;
        }
        a.uiToast("Saving offline…");
        a.cur().web.evaluateJavascript(OFFLINE_EXTRACT_JS, v -> {
            String json = MainActivity.decodeJsString(v);
            a.bgPool.execute(() -> {
                boolean ok = false;
                try {
                    JSONObject o = new JSONObject(json);
                    if (!o.optString("text").trim().isEmpty()) {
                        SQLiteDatabase db = db().getWritableDatabase();
                        ContentValues cv = new ContentValues();
                        cv.put("title", o.optString("title", "Saved page"));
                        cv.put("url", o.optString("url", ""));
                        cv.put("html", o.optString("html", ""));
                        cv.put("text", o.optString("text", ""));
                        cv.put("saved_at", System.currentTimeMillis());
                        db.delete("offline", "url=?",
                            new String[]{o.optString("url", "")});
                        ok = db.insert("offline", null, cv) > 0;
                    }
                } catch (Exception ignored) {}
                refreshOfflineCache("");
                final boolean done = ok;
                a.runOnUiThread(() -> {
                    a.uiToast(done
                        ? "Saved offline — Bookmarks → Offline Library"
                        : "Could not save this page offline");
                    a.sync();
                });
            });
        });
    }

    void refreshOfflineCache(String query) {
        a.bgPool.execute(() -> {
            JSONArray arr = new JSONArray();
            try {
                SQLiteDatabase db = db().getReadableDatabase();
                String q = query == null ? "" : query.trim();
                Cursor c = q.isEmpty()
                    ? db.query("offline",
                        new String[]{"id", "title", "url", "saved_at"},
                        null, null, null, null, "saved_at DESC", "100")
                    : db.query("offline",
                        new String[]{"id", "title", "url", "saved_at"},
                        "title LIKE ? OR text LIKE ? OR url LIKE ?",
                        new String[]{"%" + q + "%", "%" + q + "%",
                            "%" + q + "%"},
                        null, null, "saved_at DESC", "100");
                while (c.moveToNext()) {
                    JSONObject o = new JSONObject();
                    o.put("id", c.getLong(0));
                    o.put("title", c.getString(1));
                    o.put("url", c.getString(2));
                    o.put("savedAt", c.getLong(3));
                    arr.put(o);
                }
                c.close();
            } catch (Exception ignored) {}
            offlineCache = arr;
            a.runOnUiThread(a::sync);
        });
    }

    void offlineOpen(long id) {
        a.bgPool.execute(() -> {
            String title = "", html = "", text = "";
            try {
                Cursor c = db().getReadableDatabase().query("offline",
                    new String[]{"title", "html", "text"}, "id=?",
                    new String[]{String.valueOf(id)}, null, null, null);
                if (c.moveToFirst()) {
                    title = c.getString(0);
                    html = c.getString(1);
                    text = c.getString(2);
                }
                c.close();
            } catch (Exception ignored) {}
            final String t = title, h = html, x = text;
            a.runOnUiThread(() -> {
                if (x.isEmpty() && h.isEmpty()) {
                    a.uiToast("Offline page not found");
                    return;
                }
                if (a.uiReady) a.evalUi(
                    "window.nativeOfflineOpen && nativeOfflineOpen("
                    + JSONObject.quote(t) + "," + JSONObject.quote(h) + ","
                    + JSONObject.quote(x) + ")");
            });
        });
    }

    void offlineDelete(long id) {
        a.bgPool.execute(() -> {
            try {
                db().getWritableDatabase().delete("offline", "id=?",
                    new String[]{String.valueOf(id)});
            } catch (Exception ignored) {}
            refreshOfflineCache("");
            a.runOnUiThread(() -> a.uiToast("Removed from Offline Library"));
        });
    }
}
