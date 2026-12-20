# Sora Browser

Flagship Liquid Glass Android browser by Gyan. Hybrid architecture: pixel-perfect
HTML/CSS/JS UI (Nano Banana 3) rendered in a WebView over a native Java engine
(multi-tab WebViews, Sora Shield ad/tracker blocker, DownloadManager, biometric
incognito lock, background audio foreground service, PiP, video sniffer).

- Cosmic-eye looping home background video with blur/dim/glass controls; pick your own MP4.
- Ask Sora composer with Nano Banana 3 iridescent animation and keyboard-lock layout.
- Dock sits at the bottom edge (system inset respected, no gesture strip).
- Sora AI (Spark summary, Ask Sora, select-to-ask, Hindi/English translate)
  streams from your own Groq / Gemini / OpenRouter key with automatic failover
  and a zero-key Pollinations fallback. Keys are entered in Settings
  (API Keys & Engine) and stored encrypted in-app only.
- Package `com.gyan.sora`. Updates install over the top (stable signing).

## v3.1.0
- Default-browser registration (Origin Island Copy & Go), share-to-Sora,
  smart clipboard pill, Android 16 Live Updates download/media pills
  (island pickup depends on OriginOS version).
- 4-layer Sora Shield: 16k+ host blocklist derived from EasyList / EasyPrivacy
  (CC BY-SA 3.0 / GPLv3, easylist.to), AdGuard Filters (GPL-3.0) and the
  Peter Lowe ad server list; cosmetic MutationObserver cleanup, popup/redirect
  blocking, cookie auto-block, anti-adblock overlay cleanup, per-site whitelist.
  Private DNS (DoH) is set through Android settings because WebView uses the
  system DNS resolver.
- Universal video downloader: direct media, headless page sniffer, quality
  picker, 4-thread Range downloads with pause/resume, HLS segment merge/remux
  to Downloads/Sora (MediaStore indexed). DRM streams are refused with a message.
- Split-screen dual tabs, fullscreen video gestures (brightness/volume/seek/2x),
  Burn button, Save as PDF, theme-color tint, userscripts.

## v3.2.0 — Core Engine + multi-search
- Tab pool: max 4 hot WebViews, older tabs freeze (state/scroll/thumbnail)
  and restore on tap/swipe; renderer-crash recovery; offline cache fallback;
  speculative DNS/TCP pre-connect; Settings → Engine diagnostics
  (active/frozen tabs, RAM-saved estimate, cache size, Turbo Mode).
- Streaming AI failover (Groq → Gemini → OpenRouter → Pollinations;
  long summaries Gemini first), 12k-char readability extractor, Compare Tabs.
- Search registry: Google, DuckDuckGo, Brave, Bing, Startpage, Yahoo, YouTube
  (composer pill + Settings stay in sync, persisted). Smart URL router with
  UTF-8 encoding, live autocomplete (180ms debounce), clean mobile Chrome UA.
- AI answer card is OFF by default (Settings toggle); Spark/Ask Sora are explicit.
  With the toggle on, questions get live snippets (Tavily/Serper/Exa keys or
  DuckDuckGo) and a cited streaming answer card.

## v3.4.0 — Drop, Passwords, Notes, Mini-Browser
- Sora Drop: local Wi-Fi HTTP dashboard (PIN + QR) for phone↔PC tabs,
  clipboard and files; no cloud, no login, auto-stop on toggle off/exit.
- Encrypted password manager (AES-256-GCM, Android Keystore): login-form
  detection, biometric/PIN-gated autofill, save prompt (never in incognito),
  strong-password generator, Settings search/reveal/copy/delete.
- Floating mini-browser sheet for external links (Settings toggle),
  drag-down dismiss, Expand in Sora.
- Notes & web clipper (SQLite): selection clip, page clip with screenshot,
  manual notes, search, pin, .txt/.md export.
- Immersive scroll-hide bars, Android 13+ predictive back,
  anti-fingerprinting (canvas/WebGL noise, battery-API block,
  tracking-parameter stripping).
- Home widget (search/voice/QR/incognito), app shortcuts, per-site control
  sheet (shield/dark/desktop/JS/location/mic/camera/clear data), DevTools
  (console/source/network/JS eval), .sorabackup export/restore via SAF
  (passwords/API keys never included), battery-aware BG-video pause,
  120Hz display-mode request, lifecycle cleanup.
