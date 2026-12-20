# Sora Browser

Flagship Liquid Glass Android browser by Gyan. Hybrid architecture: pixel-perfect
HTML/CSS/JS UI (Nano Banana 3) rendered in a WebView over a native Java engine
(multi-tab WebViews, Sora Shield ad/tracker blocker, DownloadManager, biometric
incognito lock, background audio foreground service, PiP, video sniffer).

- Cosmic-eye looping home background video with blur/dim/glass controls; pick your own MP4.
- Ask Sora composer with Nano Banana 3 iridescent animation and keyboard-lock layout.
- Dock sits at the bottom edge (system inset respected, no gesture strip).
- Sora AI (Spark summary, Ask Sora, instant answers, select-to-ask, Hindi/English
  translate) uses your own Gemini / Groq / OpenRouter key, entered in Settings and
  stored encrypted in-app only. Without a key it shows NOT CONFIGURED.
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
