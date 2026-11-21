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

