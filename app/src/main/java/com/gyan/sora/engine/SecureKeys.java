package com.gyan.sora.engine;

import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * API keys entered by the user inside Sora Settings only.
 * Each key is AES-GCM encrypted with an Android KeyStore key before it
 * touches SharedPreferences. Values are never synced back to the UI,
 * never logged and never leave the phone except to their own provider.
 */
public class SecureKeys {
    public static final String GROQ = "groq";
    public static final String GEMINI = "gemini";
    public static final String OPENROUTER = "openrouter";
    public static final String TAVILY = "tavily";
    public static final String SERPER = "serper";
    public static final String EXA = "exa";
    public static final String[] PROVIDERS =
        {GROQ, GEMINI, OPENROUTER, TAVILY, SERPER, EXA};

    private static final String ALIAS = "sora_ai_key";
    private final SharedPreferences prefs;

    public SecureKeys(SharedPreferences prefs) {
        this.prefs = prefs;
        try { migrateLegacy(); } catch (Throwable ignored) {}
    }

    /** Old single-key slot (aiKeyEnc) moves into its provider slot once. */
    private void migrateLegacy() {
        if (!prefs.contains("aiKeyEnc")) return;
        String legacy = decrypt("aiKeyEnc", "aiKeyIv");
        if (legacy == null || legacy.isEmpty()) return;
        String provider = legacy.startsWith("gsk_") ? GROQ
            : legacy.startsWith("sk-or") ? OPENROUTER : GEMINI;
        if (!has(provider)) save(provider, legacy);
        prefs.edit().remove("aiKeyEnc").remove("aiKeyIv").apply();
    }

    private SecretKey secretKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS))
            return ((KeyStore.SecretKeyEntry) ks.getEntry(ALIAS, null)).getSecretKey();
        KeyGenerator gen = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build());
        return gen.generateKey();
    }

    public boolean save(String provider, String key) {
        String k = key == null ? "" : key.trim();
        if (k.isEmpty() || !isProvider(provider)) return false;
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey());
            byte[] enc = cipher.doFinal(k.getBytes(StandardCharsets.UTF_8));
            prefs.edit()
                .putString(encName(provider), Base64.encodeToString(enc, Base64.NO_WRAP))
                .putString(ivName(provider),
                    Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                .apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String decrypt(String encPref, String ivPref) {
        try {
            String enc = prefs.getString(encPref, null);
            String iv = prefs.getString(ivPref, null);
            if (enc == null || iv == null) return null;
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey(),
                new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(enc, Base64.NO_WRAP)),
                StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    /** Decrypted key for one provider, or null. Never log the result. */
    public String get(String provider) {
        if (!isProvider(provider)) return null;
        return decrypt(encName(provider), ivName(provider));
    }

    public boolean has(String provider) {
        return isProvider(provider) && prefs.contains(encName(provider));
    }

    public boolean hasAnyAi() {
        return has(GROQ) || has(GEMINI) || has(OPENROUTER);
    }

    public void clearAll() {
        SharedPreferences.Editor e = prefs.edit();
        for (String p : PROVIDERS) e.remove(encName(p)).remove(ivName(p));
        e.remove("aiKeyEnc").remove("aiKeyIv").apply();
    }

    /** Booleans only — safe to sync to the UI. */
    public JSONObject configuredJson() {
        JSONObject o = new JSONObject();
        try {
            for (String p : PROVIDERS) o.put(p, has(p));
        } catch (Exception ignored) {}
        return o;
    }

    static boolean isProvider(String p) {
        if (p == null) return false;
        for (String x : PROVIDERS) if (x.equals(p)) return true;
        return false;
    }

    private static String encName(String p) { return "key_" + p + "_enc"; }
    private static String ivName(String p) { return "key_" + p + "_iv"; }
}
