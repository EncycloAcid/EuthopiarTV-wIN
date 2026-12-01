# Euthopiar Android TV v0.5.2-Beta

## ✨ New Features
- Upgrade TV Connect v2, plugin reliability, anime tab, player & search
- Overhaul 0.5.0-Beta TV UI, D-pad focus memory, and structured plugin pipeline
- Optimize UI performance, hardware-accelerate clear logos, and remove left-edge black box artifact
- Release v0.4.2-Beta with Phone Companion ecosystem, cloud sync tombstones, Trakt PKCE, smart cache & P2P policy
- Redesign Media Details cinema experience and season/action dialogs

## 🐛 Bug Fixes & Stability
- Disable PiP, remove non-TV layouts, default to AMOLED Black & fix Search top-result scroll

## 🔧 Improvements & Polish
- Eliminate UI lag, startup/details stalls, and disk cache corruption while preserving full frosted-glass visuals
- Harden R8 proguard rules for TV Companion, Kotlinx Serialization, Room & QuickJS
- Baseline TV Elements 1-3 and Home focus memory before media-details-redesign
- Remove specific plugin manifest URL and generalize plugin architecture
- Update repository link in PRIVACY.md to Euthopiar
- Add Trakt disclaimer notice to README and fix repository URLs in PRIVACY.md
---

# Euthopiar Android TV v0.5.0-Beta

## ✨ New Features
- Overhaul 0.5.0-Beta TV UI, D-pad focus memory, and structured plugin pipeline
- Optimize UI performance, hardware-accelerate clear logos, and remove left-edge black box artifact
- Release v0.4.2-Beta with Phone Companion ecosystem, cloud sync tombstones, Trakt PKCE, smart cache & P2P policy
- Redesign Media Details cinema experience and season/action dialogs

## 🐛 Bug Fixes & Stability
- Disable PiP, remove non-TV layouts, default to AMOLED Black & fix Search top-result scroll

## 🔧 Improvements & Polish
- Eliminate UI lag, startup/details stalls, and disk cache corruption while preserving full frosted-glass visuals
- Harden R8 proguard rules for TV Companion, Kotlinx Serialization, Room & QuickJS
- Baseline TV Elements 1-3 and Home focus memory before media-details-redesign
- Remove specific plugin manifest URL and generalize plugin architecture
- Update repository link in PRIVACY.md to Euthopiar
- Add Trakt disclaimer notice to README and fix repository URLs in PRIVACY.md
---

### Euthopiar Android TV v0.4.8-Beta

#### 🚀 Performance & UI Fluidity Overhaul
- **Eliminated 60 FPS Haze Bottleneck:** Decoupled Haze blur on the TV Navigation Rail during content scrolling, freeing 100% of GPU fillrate bandwidth on budget TV chips (Mali-G31 / Amlogic S905X4) and achieving 97.88% on-budget 60 FPS frame adherence.
- **Left-Edge Dissolve Fix:** Replaced opaque color overlays with hardware-accelerated offscreen alpha masking (`BlendMode.DstIn`). Cards now dissolve cleanly to 0% opacity without occluding the ambient mood canvas.
- **Hardware-Accelerated Clear Logos:** Integrated downsampled `/w300` logo loading with GPU-trimmed transparency, cutting card logo decode memory overhead by >75%.
- **Edge Cache Optimization:** Integrated edge caching on Cloudflare Worker gateway with failover across multiple API keys, keeping daily quotas well within limits.
---

# Euthopiar TV v0.4.4-Beta (Build 13)

A focused stability, performance, and navigation polish update for **Android TV, Google TV, and Fire TV**.

### What's New & Fixed

- **AMOLED Pure Black Default & Automatic Update Switch**: AMOLED Pure Black (`#000000`) is now the default appearance on Euthopiar TV — including for existing installs updating from earlier versions — delivering snappier UI responsiveness and lower lag across Android TV boxes and sticks. You can still switch back to Ambient Dark anytime in **Settings → Appearance**.
- **Search Top-Result Scroll Fix**: Fixed a D-Pad navigation bug where scrolling down into **More Results** and pressing Up back to **Best Match** left the top match card clipped or off-screen. Returning to the top result now scrolls smoothly back into full view.
- **Picture-in-Picture (PiP) Disabled**: Completely removed Picture-in-Picture mode and background PiP prompts so video playback behaves cleanly on TV.
- **TV-Only App Cleanup**: Removed leftover phone and tablet layouts for a leaner, dedicated 10-foot experience.

### Upgrade & Install

1. Download **`Euthopiar-TV-v0.4.4-Beta.apk`** below (or update directly in **TV Settings → Updates**).
2. Install over your existing Euthopiar TV installation — your profiles, watch history, plugins, and addons remain intact.
---

# 📺 Euthopiar TV `v0.4.3-Beta` — Zero-Lag 10-Foot UI, Instant Startup & Disk Cache Overhaul

> **Dedicated Android TV, Google TV & Fire TV Edition (`v0.4.3-Beta` · Build `12`)**  
> Looking for the Android Smartphone & Tablet app? Download **[Euthopiar Mobile (`TheARCreactorGUY/Euthopiar`)](https://github.com/TheARCreactorGUY/Euthopiar/releases/latest)**.

---

## ✨ What's New & Fixed in `v0.4.3-Beta`

### ⚡ 1. Smooth, Zero-Lag 10-Foot UI with 100% Frosted Glass (`Haze`)
- **Restored Full Frosted-Glass Haze Scaling (`0.35x`)**: Tuned real-time backdrop blur across the floating navigation rail, top category notch (`All | Movies | TV Shows | Trending`), Hero action pills, Media Details, Search, Library, and Settings for silky frame pacing with full visual depth.
- **Full-Resolution GPU Ambient Glow & Seamless Hero Melts**: Replaced low-resolution stretched backdrop caches with native GPU radial chiaroscuro gradients and hardware-composited organic alpha feathers across Home Hero backdrops, left navigation clearance, Search Best Match cards, and Library banners.
- **Zero-Recomposition D-Pad Focus & Navigation**: Decoupled focus scale and border animations cleanly into graphics/draw phases, showed extra metadata & glow lift only on the actively focused card, disabled continuous 60fps Ken Burns motion on Hero backdrops, debounced color extraction (`280ms` on `48×48 RGB_565`), and switched trailer letterbox sampling to non-blocking async `PixelCopy`.
- **Android Baseline Profile + `profileinstaller`**: Added ahead-of-time startup and Compose scroll compilation rules so cold launch and fast D-Pad row scrolling run smoothly from first open.

### 🚀 2. Instant Cold Start, Sub-Second Repeat Launches & Fast Media Details
- **Eliminated the 20s Cold-Start Stall**: Fixed slow default addon probing at boot (`AddonRepository` timeout bounds + non-blocking Stremio catalog loading capped at 1.5s concurrently alongside TMDB) and prevented startup provider restore from cancelling in-flight Home catalog requests. Home rows now load in ~1.6s on cold launch and **~0.3s–0.7s** on repeat launches.
- **5x Faster Media Details (`<2.5s`)**: Streamlined TMDB, OMDb external rating lookups (`900ms` bounded + in-memory cache), and addon metadata resolution so opening any movie or series renders ClearLogos, ratings, cast, and recommendations within seconds instead of ~12s.

### 💾 3. Disk Cache Integrity, CloudFront Freshness & Low-RAM TV Box Stability
- **Protected Live `DiskLruCache` Stores & System Artifacts (`AppCacheManager`)**: Stopped direct file deletion inside Coil's `image_cache/` and OkHttp's `http_cache/` journals, restricted cleanup to explicit unmanaged cache directories (`updates/`, `seq_stream_*`, idle P2P & closed `stream_cache/`), protected Android/Room `.lck` and ART `oat_primary/` files, and added a 12-hour `SharedPreferences` fast-path gate.
- **Fixed Upstream CloudFront `Age` Cache Expiration (`DohDns`)**: Stripped upstream CDN `Age` and `Expires` headers in `ForceCacheInterceptor` across `api.themoviedb.org`, vault, and `v3-cinemeta.strem.io` so cached metadata stays valid for 30 minutes instead of expiring on arrival.
- **Single-Flight Zero-Reflection DNS-over-HTTPS**: Upgraded `DohDns` to zero-reflection `kotlinx.serialization.json` (100% R8-safe) with `CompletableFuture` in-flight coalescing, 15-minute TTL, dedicated non-throttled bootstrap dispatcher, and parallel boot prefetch.
- **Unblocked Startup & Preserved RAM Poster Cache**: Deferred automatic cache cleanup (20s post-launch) and cloud/tracker sync until Home hydrates, and changed `onTrimMemory()` to only wipe Coil's RAM bitmap cache on `TRIM_MEMORY_COMPLETE` so low-RAM TV sticks keep posters loaded while browsing.

---

## 📦 Installation (`Euthopiar-TV-v0.4.3-Beta.apk`)
1. Download **`Euthopiar-TV-v0.4.3-Beta.apk`** below (**R8-minified & resource-shrunk** production release).
2. Send it to your Android TV / Google TV / Fire TV Stick via **LocalSend**, **Send Files to TV**, **Downloader**, or `adb install -r Euthopiar-TV-v0.4.3-Beta.apk`.
3. Direct in-place upgrade over `v0.4.2-Beta` — all profiles, settings, watchlists, and addons are preserved.
---

# 📺 Euthopiar TV `v0.4.2-Beta` — Living-Room Cinema UI, Phone Companion Ecosystem & Cloud Sync Overhaul

> **Dedicated Android TV, Google TV & Fire TV Edition (`v0.4.2-Beta` · Build `11`)**  
> Looking for the Android Smartphone & Tablet app? Download **[Euthopiar Mobile (`TheARCreactorGUY/Euthopiar`)](https://github.com/TheARCreactorGUY/Euthopiar/releases/latest)**.

---

## ✨ What's New in `v0.4.2-Beta`

### 📲 1. Euthopiar Mobile ↔ Android TV Companion Ecosystem (`_euthopiar._tcp.`)
- **Zero-Config LAN Discovery**: Broadcasts `_euthopiar._tcp.` over mDNS on port `47831` so Euthopiar Mobile discovers your TV automatically on local Wi-Fi.
- **6-Digit PIN & Instant QR Code Pairing**: Pair your phone from **Settings → Phone Companion** with encrypted 256-bit Bearer token authentication and paired-device management.
- **Smart Hybrid Playback Handoff (`/api/v1/handoff`)**: Send any movie or episode playing on your phone directly to your TV with exact timestamp resume, HTTP headers, subtitle tracks, or seamless local provider resolution.
- **Live WebSocket Remote & Phone Keyboard (`/ws`)**: Control playback, seek, volume, and D-Pad navigation at 1-second live telemetry ticks — plus type directly on your phone's keyboard whenever a TV search bar or input field is focused.
- **One-Tap Config Sync (`/api/v1/config/push`)**: Push Provider Repo URLs, Stremio Addons, and Real-Debrid / AllDebrid / TorBox keys from Euthopiar Mobile to your TV in a single tap.

### 🛋️ 2. Redesigned 10-Foot Onboarding, Profile Studio & 2-Step PIN Lock
- **5-Step Spatial Split-Pane Onboarding**: Welcome Feature Showcase, Profile & Avatar Studio with 2-Step 4-Digit PIN Confirmation, Cloud Account & Tracker QR Pairing, Provider Plugins Setup, and Display & OLED Theme Selection.
- **Deterministic D-Pad Spatial Memory**: Seamless left-rail to master-detail focus handoff, auto-advancing PIN pads, and `0.96f` spring-physics focus cards.

### 🎬 3. Pre-Play Source Studio, Cinema Player HUD & Master-Detail TV Settings
- **Pre-Play Source Studio**: High-craft glass sheet with **4K UHD**, **HDR10+**, **Dolby Vision**, **HEVC**, **Atmos**, and **Debrid / P2P** quality filter pills.
- **Element-5 Cinema Player HUD**: Hardware `MediaCodec` badge, HDMI ARC/eARC Audio Passthrough toggle, live subtitle styling & sync offset steppers, Skip Intro/Outro pill, and episode switcher drawer.
- **Master-Detail TV Settings**: 2-pane 10-foot settings studio with live Subtitle Cinema Preview card, instant Settings Search, and QR code phone helpers.

### ☁️ 4. Google Cloud (Supabase), Trakt.tv (OAuth 2.0 PKCE) & Simkl Sync Overhaul
- **Soft-Delete Tombstones & Server-Timestamp Watermarks**: Watchlist, Playback History, Playlists, Profiles, and Addons now sync deletions reliably across TV and Mobile without clock-skew resurrection.
- **Trakt.tv Out-of-Maintenance (PKCE + Auto Token Refresh)**: Full OAuth 2.0 PKCE QR pairing on TV, automatic `401` token refresh persistence, debounced scrobbling (`85%` completion threshold), and monotonic progress reconciliation (`maxOf(local, remote)`).

### 🧹 5. Smart App Cache Manager & End-to-End P2P Stream Policy
- **Smart Storage Maintenance (`AppCacheManager`)**: Built for low-storage Android TV boxes and sticks — configurable Max Cache Limit (`250 MB` – `2 GB`), Retention Window (`3–30 days`), 4-category cache breakdown (`Image`, `HTTP`, `ExoPlayer`, `P2P`), and automatic P2P buffer wipe on app exit.
- **End-to-End P2P Stream Toggle (`P2pStreamPolicy`)**: Disable P2P / torrent streams across Playback, Pre-Play source loading, and Downloads whenever you want strictly HTTP / Debrid streams.

---

## 📦 Installation (`Euthopiar-TV-v0.4.2-Beta.apk`)
1. Download **`Euthopiar-TV-v0.4.2-Beta.apk`** below (R8-shrunk & obfuscated production release).
2. Install on your Android TV / Google TV / Fire TV Stick via **LocalSend**, **Send Files to TV**, **Downloader**, or `adb install -r Euthopiar-TV-v0.4.2-Beta.apk`.
---

# Changelog

