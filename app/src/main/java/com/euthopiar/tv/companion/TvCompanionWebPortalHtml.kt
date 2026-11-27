package com.euthopiar.tv.companion

/**
 * Self-contained mobile-first LAN companion web portal styled to match Euthopiar's
 * monochrome obsidian frosted-glass design language (zero external CDN requests).
 *
 * Security & Craft guarantees:
 * - Zero innerHTML interpolation of dynamic or remote strings (DOM created strictly via textContent).
 * - Staged draft queue with diff preview, Discard, and explicit Commit -> TV Confirmation flow.
 * - Inline per-item validation errors without losing valid staged items.
 * - Supports Plugins/Repos, Stremio Addons, Debrid API keys, Trakt/Simkl OAuth/token,
 *   Google Cloud Sync session pairing, TV Profile Avatar customization, Backup Export/Import,
 *   and instant TV Search keyboard mode.
 */
object TvCompanionWebPortalHtml {

    fun buildPage(sessionToken: String, initialSection: String): String {
        val safeToken = sessionToken.filter { it.isLetterOrDigit() }
        val safeSection = initialSection.filter { it.isLetterOrDigit() }
        return HTML_TEMPLATE
            .replace("__SESSION_TOKEN__", safeToken)
            .replace("__INITIAL_SECTION__", safeSection)
    }

    private val HTML_TEMPLATE = """
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="theme-color" content="#000000">
<title>Euthopiar TV · Companion</title>
<style>
:root{
  --bg:#000000;--bg-elev:#09090D;--surface:rgba(255,255,255,.055);--surface-hi:rgba(255,255,255,.09);
  --surface-card:rgba(15,16,22,.90);--border:rgba(255,255,255,.14);--border-hi:rgba(255,255,255,.32);
  --divider:rgba(255,255,255,.10);--ink:#FFFFFF;--ink-2:rgba(255,255,255,.68);
  --ink-3:rgba(255,255,255,.48);--ink-dark:#0B0B0F;--ok:#34D399;--warn:#FBBF24;--danger:#F87171;
  --ease:cubic-bezier(.23,1,.32,1);
}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html,body{margin:0;padding:0;background:var(--bg);color:var(--ink);
  font-family:-apple-system,BlinkMacSystemFont,'Inter','SF Pro Text','Segoe UI',Roboto,sans-serif;
  -webkit-font-smoothing:antialiased;min-height:100dvh;overflow-x:hidden}
.shell{position:relative;z-index:1;max-width:680px;margin:0 auto;padding:16px 16px 132px}
.topbar{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:10px 0 18px}
.brand{display:flex;align-items:center;gap:12px}
.emblem{width:40px;height:40px;border-radius:12px;display:grid;place-items:center;
  background:rgba(255,255,255,.08);border:1px solid var(--border);font-weight:700;font-size:18px;letter-spacing:-.02em}
.brand-name{font-size:15px;font-weight:600;letter-spacing:.10em;text-transform:uppercase}
.brand-sub{font-size:12px;color:var(--ink-3);margin-top:2px;font-variant-numeric:tabular-nums}
.status-pill{display:inline-flex;align-items:center;gap:7px;padding:7px 12px;border-radius:999px;
  background:var(--surface);border:1px solid var(--border);font-size:12px;font-weight:500;color:var(--ink-2)}
.dot{width:7px;height:7px;border-radius:50%;background:var(--ok)}
.dot.offline{background:var(--danger)}
.tabs{display:flex;gap:8px;overflow-x:auto;padding:4px 0 16px;scrollbar-width:none}
.tabs::-webkit-scrollbar{display:none}
.tab{flex:0 0 auto;border:1px solid var(--border);background:var(--surface);color:var(--ink-2);
  padding:10px 16px;border-radius:999px;font-size:13.5px;font-weight:500;cursor:pointer;
  transition:transform 150ms var(--ease),background 180ms ease,color 180ms ease,border-color 180ms ease}
.tab:active,.btn:active{transform:scale(.97)}
.tab.active{background:#fff;color:var(--ink-dark);border-color:#fff;font-weight:600}
.banner{display:none;padding:13px 15px;border-radius:14px;margin-bottom:14px;font-size:13px;line-height:1.45;
  border:1px solid rgba(248,113,113,.38);background:rgba(248,113,113,.12);color:#FFE4E6}
.banner.show{display:block}
.banner.info{border-color:var(--border-hi);background:rgba(255,255,255,.07);color:#fff}
.section{display:none;flex-direction:column;gap:14px}
.section.active{display:flex}
.panel{background:var(--surface-card);backdrop-filter:blur(22px);-webkit-backdrop-filter:blur(22px);
  border:1px solid var(--border);border-radius:18px;padding:18px}
.panel-title{margin:0 0 4px;font-size:17px;font-weight:600;letter-spacing:-.02em}
.panel-desc{margin:0 0 14px;font-size:13px;line-height:1.45;color:var(--ink-2)}
.field-row{display:flex;gap:8px;align-items:center}
.input{width:100%;min-height:46px;padding:11px 14px;border-radius:12px;border:1px solid var(--border);
  background:rgba(255,255,255,.05);color:#fff;font-size:14.5px;outline:none;transition:border-color 150ms ease}
.input::placeholder{color:var(--ink-3)}
.input:focus{border-color:var(--border-hi);background:rgba(255,255,255,.075)}
.btn{border:1px solid var(--border);background:var(--surface);color:#fff;min-height:44px;padding:0 16px;
  border-radius:999px;font-size:13.5px;font-weight:600;cursor:pointer;display:inline-flex;
  align-items:center;justify-content:center;gap:7px;white-space:nowrap;
  transition:transform 150ms var(--ease),background 160ms ease,opacity 160ms ease}
.btn.primary{background:#fff;color:var(--ink-dark);border-color:#fff}
.btn.danger{border-color:rgba(248,113,113,.38);background:rgba(248,113,113,.12);color:#FCA5A5}
.btn.sm{min-height:36px;padding:0 13px;font-size:12.5px}
.btn:disabled{opacity:.42;cursor:not-allowed}
.list{display:flex;flex-direction:column}
.row{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:13px 0;
  border-top:1px solid var(--divider)}
.row:first-child{border-top:none;padding-top:4px}
.row:last-child{padding-bottom:2px}
.row.staged-add{background:rgba(52,211,153,.07);margin:0 -10px;padding:12px 10px;border-radius:12px;border-top:none}
.row.staged-remove{opacity:.52}
.row.staged-remove .row-title{text-decoration:line-through}
.row-meta{flex:1;min-width:0}
.row-title{font-size:14.5px;font-weight:500;color:#fff;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.row-sub{font-size:12.5px;color:var(--ink-3);margin-top:3px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-variant-numeric:tabular-nums}
.row-actions{display:flex;align-items:center;gap:8px;flex-shrink:0}
.chip{display:inline-flex;align-items:center;padding:3px 8px;border-radius:7px;font-size:11px;font-weight:600;
  background:rgba(255,255,255,.08);border:1px solid var(--border);color:var(--ink-2)}
.chip.add{background:rgba(52,211,153,.14);border-color:rgba(52,211,153,.35);color:#6EE7B7}
.chip.rem{background:rgba(248,113,113,.14);border-color:rgba(248,113,113,.35);color:#FCA5A5}
.chip.upd{background:rgba(255,255,255,.14);border-color:rgba(255,255,255,.32);color:#fff}
.switch{position:relative;width:48px;height:28px;border-radius:999px;background:rgba(255,255,255,.10);
  border:1px solid var(--border);cursor:pointer;transition:background 180ms ease;flex-shrink:0}
.switch::after{content:'';position:absolute;top:3px;left:3px;width:20px;height:20px;border-radius:50%;
  background:rgba(255,255,255,.62);transition:transform 200ms var(--ease),background 180ms ease}
.switch.on{background:#fff;border-color:#fff}
.switch.on::after{transform:translateX(20px);background:var(--ink-dark)}
.seg{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;margin-top:6px}
.seg-btn{min-height:40px;border-radius:12px;border:1px solid var(--border);background:var(--surface);
  color:var(--ink-2);font-size:13px;font-weight:500;cursor:pointer;transition:transform 150ms var(--ease)}
.seg-btn.active{background:#fff;color:var(--ink-dark);border-color:#fff;font-weight:600}
.empty{padding:20px 8px;text-align:center;font-size:13px;color:var(--ink-3)}
.dock{position:fixed;left:0;right:0;bottom:0;z-index:20;padding:12px 16px calc(14px + env(safe-area-inset-bottom));
  background:rgba(9,9,13,.94);backdrop-filter:blur(24px);-webkit-backdrop-filter:blur(24px);
  border-top:1px solid var(--border);transform:translateY(115%);opacity:0;pointer-events:none;
  transition:transform 220ms var(--ease),opacity 180ms ease}
.dock.show{transform:translateY(0);opacity:1;pointer-events:auto}
.dock-inner{max-width:680px;margin:0 auto;display:flex;align-items:center;justify-content:space-between;gap:10px}
.dock-info{font-size:13.5px;font-weight:600;font-variant-numeric:tabular-nums}
.dock-sub{font-size:12px;color:var(--ink-3);margin-top:2px}
.dock-actions{display:flex;gap:8px;align-items:center}
.overlay{position:fixed;inset:0;z-index:40;background:rgba(0,0,0,.76);backdrop-filter:blur(12px);
  display:none;align-items:center;justify-content:center;padding:20px}
.overlay.show{display:flex}
.modal{width:100%;max-width:440px;background:#0D0E14;border:1px solid var(--border-hi);border-radius:24px;
  padding:24px;display:flex;flex-direction:column;gap:14px}
.modal h2{margin:0;font-size:19px;font-weight:600;letter-spacing:-.02em}
.modal p{margin:0;font-size:13.5px;line-height:1.5;color:var(--ink-2)}
.diff-list{max-height:240px;overflow-y:auto;display:flex;flex-direction:column;gap:8px}
.diff-item{display:flex;align-items:flex-start;gap:10px;padding:10px 12px;border-radius:12px;
  background:rgba(255,255,255,.04);border:1px solid var(--divider);font-size:13px}
.spinner{width:22px;height:22px;border:2.5px solid rgba(255,255,255,.22);border-top-color:#fff;
  border-radius:50%;animation:spin .7s linear infinite}
@keyframes spin{to{transform:rotate(360deg)}}
.file-drop{display:block;border:1px dashed var(--border-hi);border-radius:14px;padding:18px;text-align:center;
  background:rgba(255,255,255,.03);cursor:pointer}
.err-list{display:flex;flex-direction:column;gap:6px;margin-top:6px}
.err-item{font-size:12.5px;color:#FCA5A5;background:rgba(248,113,113,.10);border:1px solid rgba(248,113,113,.28);
  padding:8px 11px;border-radius:10px}
.search-hero{display:flex;flex-direction:column;gap:14px}
.profile-chips{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:14px}
.profile-chip{display:inline-flex;align-items:center;gap:8px;padding:7px 12px;border-radius:999px;
  border:1px solid var(--border);background:var(--surface);color:var(--ink-2);font-size:13px;font-weight:500;cursor:pointer}
.profile-chip.active{background:#fff;color:var(--ink-dark);border-color:#fff;font-weight:600}
.profile-chip img{width:24px;height:24px;border-radius:50%;object-fit:cover;background:#16171F}
.avatar-grid{display:grid;grid-template-columns:repeat(4,1fr);gap:10px}
.avatar-tile{display:flex;flex-direction:column;align-items:center;gap:6px;padding:10px 6px;border-radius:14px;
  border:1px solid var(--border);background:rgba(255,255,255,.035);cursor:pointer;color:var(--ink-2);font-size:11.5px}
.avatar-tile.active{border-color:#fff;background:rgba(255,255,255,.14);color:#fff;font-weight:600}
.avatar-tile img{width:56px;height:56px;border-radius:50%;object-fit:cover;background:#16171F}
.avatar-preview-row{display:flex;align-items:center;gap:14px;margin-top:12px}
.avatar-preview-img{width:64px;height:64px;border-radius:50%;object-fit:cover;border:1px solid var(--border-hi);background:#16171F}
</style>
</head>
<body>
<div class="shell">
  <header class="topbar">
    <div class="brand">
      <div class="emblem">E</div>
      <div>
        <div class="brand-name">Euthopiar TV</div>
        <div class="brand-sub" id="deviceSubtitle">Connecting to TV...</div>
      </div>
    </div>
    <div class="status-pill"><span class="dot" id="statusDot"></span><span id="statusText">Connected</span></div>
  </header>

  <div class="banner" id="globalBanner"></div>

  <nav class="tabs" id="tabBar"></nav>

  <section class="section" id="sec-search">
    <div class="panel search-hero">
      <h2 class="panel-title">Type on TV Search</h2>
      <p class="panel-desc">Type or paste any movie, series, or anime title below. It mirrors instantly to your TV search bar.</p>
      <div class="field-row">
        <input class="input" id="tvSearchInput" type="search" placeholder="Search movies, series, anime..." autocomplete="off">
        <button class="btn primary" id="tvSearchSendBtn" type="button">Search</button>
      </div>
      <div class="field-row">
        <button class="btn sm" id="tvSearchClearBtn" type="button">Clear TV Search</button>
      </div>
    </div>
  </section>

  <section class="section" id="sec-plugins">
    <div class="panel">
      <h2 class="panel-title">Add Plugin Repository</h2>
      <p class="panel-desc">Paste a manifest JSON URL to stage a new scraper repository. URLs are verified before TV confirmation.</p>
      <div class="field-row">
        <input class="input" id="repoUrlInput" type="url" placeholder="https://example.com/manifest.json" autocomplete="off">
        <button class="btn primary" id="stageRepoBtn" type="button">Stage</button>
      </div>
      <div class="row" style="margin-top:12px">
        <div class="row-meta">
          <div class="row-title">Sync official repositories</div>
          <div class="row-sub">Stage an official community repository refresh on commit</div>
        </div>
        <button class="switch" id="syncOfficialSwitch" type="button" aria-label="Sync official repositories"></button>
      </div>
    </div>
    <div class="panel">
      <h2 class="panel-title">Repositories</h2>
      <div class="list" id="repoList"></div>
    </div>
    <div class="panel">
      <h2 class="panel-title">Installed Scrapers</h2>
      <div class="field-row" style="margin-bottom:10px">
        <input class="input" id="scraperFilterInput" type="search" placeholder="Filter scrapers..." autocomplete="off">
      </div>
      <div class="list" id="scraperList"></div>
    </div>
  </section>

  <section class="section" id="sec-addons">
    <div class="panel">
      <h2 class="panel-title">Install Stremio Addon</h2>
      <p class="panel-desc">Paste an HTTPS or stremio:// manifest URL. Manifest structure is checked live before saving.</p>
      <div class="field-row">
        <input class="input" id="addonUrlInput" type="url" placeholder="https://addon.example.com/manifest.json" autocomplete="off">
        <button class="btn primary" id="stageAddonBtn" type="button">Stage</button>
      </div>
    </div>
    <div class="panel">
      <h2 class="panel-title">Installed Addons</h2>
      <div class="list" id="addonList"></div>
    </div>
  </section>

  <section class="section" id="sec-debrid">
    <div class="panel">
      <h2 class="panel-title">Debrid Cloud Services</h2>
      <p class="panel-desc">Existing keys stay masked for security. Leave a key blank to keep it unchanged, or stage a new key.</p>
      <div class="row">
        <div class="row-meta">
          <div class="row-title">Enable Debrid Services</div>
          <div class="row-sub">Resolve cached high-bitrate streams directly from cloud servers</div>
        </div>
        <button class="switch" id="debridEnabledSwitch" type="button" aria-label="Enable Debrid"></button>
      </div>
      <div style="margin-top:12px">
        <div class="row-sub" style="margin-bottom:6px">ACTIVE PROVIDER</div>
        <div class="seg" id="debridProviderSeg"></div>
      </div>
    </div>
    <div class="panel" id="debridKeysPanel"></div>
  </section>

  <section class="section" id="sec-trakt">
    <div class="panel">
      <h2 class="panel-title">Trakt.tv Tracking</h2>
      <p class="panel-desc" id="traktStatusCopy">Authorize on Trakt.tv in your phone browser, then paste the redirect link or authorization code below.</p>
      <div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:14px">
        <button class="btn primary" id="traktAuthBtn" type="button">Authorize on Trakt.tv</button>
        <button class="btn danger sm" id="traktDisconnectBtn" type="button" style="display:none">Stage Disconnect</button>
      </div>
      <div class="field-row">
        <input class="input" id="traktCodeInput" type="text" placeholder="Paste Trakt redirect URL or code..." autocomplete="off">
        <button class="btn primary" id="stageTraktTokenBtn" type="button">Stage</button>
      </div>
      <div class="list" id="traktTogglesList" style="margin-top:12px"></div>
    </div>
  </section>

  <section class="section" id="sec-simkl">
    <div class="panel">
      <h2 class="panel-title">Simkl Watchlist &amp; History</h2>
      <p class="panel-desc" id="simklStatusCopy">Authorize on Simkl in your phone browser, then paste the redirect link or token below.</p>
      <div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:14px">
        <button class="btn primary" id="simklAuthBtn" type="button">Authorize on Simkl.com</button>
        <button class="btn danger sm" id="simklDisconnectBtn" type="button" style="display:none">Stage Disconnect</button>
      </div>
      <div class="field-row">
        <input class="input" id="simklCodeInput" type="text" placeholder="Paste Simkl redirect URL, code, or token..." autocomplete="off">
        <button class="btn primary" id="stageSimklTokenBtn" type="button">Stage</button>
      </div>
      <div class="list" id="simklTogglesList" style="margin-top:12px"></div>
    </div>
  </section>

  <section class="section" id="sec-google">
    <div class="panel">
      <h2 class="panel-title">Google Cloud Sync</h2>
      <p class="panel-desc" id="googleStatusCopy">Sign in with Google on your phone browser, copy the resulting redirect link (or Supabase refresh token), and paste below to sync your TV.</p>
      <div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:14px">
        <button class="btn primary" id="googleAuthBtn" type="button">Continue with Google</button>
        <button class="btn danger sm" id="googleSignOutBtn" type="button" style="display:none">Stage Sign Out</button>
      </div>
      <div class="field-row">
        <input class="input" id="googleTokenInput" type="text" placeholder="Paste redirect URL, refresh_token, or session JSON..." autocomplete="off">
        <button class="btn primary" id="stageGoogleTokenBtn" type="button">Stage</button>
      </div>
      <div class="list" id="googleTogglesList" style="margin-top:12px"></div>
    </div>
  </section>

  <section class="section" id="sec-avatar">
    <div class="panel">
      <h2 class="panel-title">Profile Avatar</h2>
      <p class="panel-desc">Choose a TV profile, pick a preset avatar, or upload a custom PNG/JPEG photo from your phone.</p>
      <div class="profile-chips" id="avatarProfileRow"></div>
      <div class="avatar-grid" id="avatarPresetGrid"></div>
    </div>
    <div class="panel">
      <h2 class="panel-title">Upload Custom Photo</h2>
      <p class="panel-desc">Automatically cropped to a crisp circular avatar (PNG/JPEG, 512 KB max) and saved directly on your TV.</p>
      <label class="file-drop" for="avatarFileInput" id="avatarDropLabel">
        <div style="font-weight:600;font-size:14px">Tap to choose a PNG or JPEG photo</div>
        <div class="row-sub" id="avatarFileStatus" style="margin-top:4px">Maximum size 512 KB after optimization</div>
      </label>
      <input type="file" id="avatarFileInput" accept="image/png,image/jpeg" style="display:none">
      <div class="avatar-preview-row" id="avatarPreviewRow" style="display:none">
        <img class="avatar-preview-img" id="avatarCustomPreview" alt="Custom avatar preview">
        <div class="row-meta">
          <div class="row-title" id="avatarCustomTitle">Custom photo staged</div>
          <div class="row-sub" id="avatarCustomSub">Ready to commit to TV</div>
        </div>
        <button class="btn sm" id="avatarCustomClearBtn" type="button">Undo</button>
      </div>
    </div>
  </section>

  <section class="section" id="sec-backup">
    <div class="panel">
      <h2 class="panel-title">Download TV Backup</h2>
      <p class="panel-desc">Save a portable JSON backup of your TV preferences, repositories, addons, playlists, and watchlist to your phone.</p>
      <div class="row">
        <div class="row-meta">
          <div class="row-title">Current TV Snapshot</div>
          <div class="row-sub" id="backupStatsText">Loading...</div>
        </div>
        <button class="btn primary" id="exportBackupBtn" type="button">Download JSON</button>
      </div>
    </div>
    <div class="panel">
      <h2 class="panel-title">Restore Backup to TV</h2>
      <p class="panel-desc">Choose a previously exported Euthopiar .json backup file from your phone. Contents are validated before staging.</p>
      <label class="file-drop" for="backupFileInput" id="backupDropLabel">
        <div style="font-weight:600;font-size:14px">Tap to choose a .json backup file</div>
        <div class="row-sub" id="backupFileStatus" style="margin-top:4px">Maximum size 15 MB</div>
      </label>
      <input type="file" id="backupFileInput" accept=".json,application/json" style="display:none">
    </div>
  </section>
</div>

<div class="dock" id="commitDock">
  <div class="dock-inner">
    <div>
      <div class="dock-info" id="dockCountText">0 pending changes</div>
      <div class="dock-sub">Confirm on TV after tapping Commit</div>
    </div>
    <div class="dock-actions">
      <button class="btn sm" id="discardBtn" type="button">Discard</button>
      <button class="btn primary sm" id="commitBtn" type="button">Commit to TV</button>
    </div>
  </div>
</div>

<div class="overlay" id="commitOverlay">
  <div class="modal">
    <div style="display:flex;align-items:center;gap:12px">
      <div class="spinner" id="modalSpinner"></div>
      <h2 id="modalTitle">Validating changes...</h2>
    </div>
    <p id="modalBody">Checking URLs and credentials on your TV.</p>
    <div class="diff-list" id="modalDiffList"></div>
    <div class="err-list" id="modalErrList"></div>
    <div style="display:flex;justify-content:flex-end;gap:8px;margin-top:4px">
      <button class="btn primary sm" id="modalCloseBtn" type="button" style="display:none">Done</button>
    </div>
  </div>
</div>

<script>
(function(){
  const TOKEN = "__SESSION_TOKEN__";
  const INITIAL_SECTION = "__INITIAL_SECTION__" || "plugins";
  const HEADERS = {"Content-Type":"application/json","X-Session-Token":TOKEN};

  let tvState = null;
  let activeTab = INITIAL_SECTION === "profiles" ? "avatar" : INITIAL_SECTION;
  let pollTimer = null;
  let searchDebounce = null;

  const draft = {
    reposAdd: [],
    reposRemove: new Set(),
    syncOfficial: false,
    addonsAdd: [],
    addonsRemove: new Set(),
    addonToggles: {},
    scraperToggles: {},
    scrapersUninstall: new Set(),
    debridEnabled: null,
    debridProvider: null,
    debridKeys: { realDebridKey: null, allDebridKey: null, torBoxKey: null },
    traktCode: null,
    traktDisconnect: false,
    traktToggles: {},
    simklCode: null,
    simklDisconnect: false,
    simklToggles: {},
    googleToken: null,
    googleSignOut: false,
    googleToggles: {},
    avatarProfileId: null,
    avatarPresetId: null,
    avatarCustomBase64: null,
    avatarCustomSizeKb: 0,
    backupJson: null,
    backupSummary: null
  };

  function el(tag, cls, txt){
    const n = document.createElement(tag);
    if(cls) n.className = cls;
    if(txt !== undefined && txt !== null) n.textContent = String(txt);
    return n;
  }

  function clearNode(node){ while(node.firstChild) node.removeChild(node.firstChild); }

  function showBanner(msg, isInfo){
    const b = document.getElementById("globalBanner");
    if(!msg){ b.className = "banner"; b.textContent = ""; return; }
    b.className = isInfo ? "banner info show" : "banner show";
    b.textContent = msg;
  }

  function resetDraft(){
    draft.reposAdd = [];
    draft.reposRemove.clear();
    draft.syncOfficial = false;
    draft.addonsAdd = [];
    draft.addonsRemove.clear();
    draft.addonToggles = {};
    draft.scraperToggles = {};
    draft.scrapersUninstall.clear();
    draft.debridEnabled = null;
    draft.debridProvider = null;
    draft.debridKeys = { realDebridKey: null, allDebridKey: null, torBoxKey: null };
    draft.traktCode = null;
    draft.traktDisconnect = false;
    draft.traktToggles = {};
    draft.simklCode = null;
    draft.simklDisconnect = false;
    draft.simklToggles = {};
    draft.googleToken = null;
    draft.googleSignOut = false;
    draft.googleToggles = {};
    draft.avatarPresetId = null;
    draft.avatarCustomBase64 = null;
    draft.avatarCustomSizeKb = 0;
    draft.backupJson = null;
    draft.backupSummary = null;
    document.getElementById("backupFileStatus").textContent = "Maximum size 15 MB";
    document.getElementById("simklCodeInput").value = "";
    document.getElementById("traktCodeInput").value = "";
    document.getElementById("googleTokenInput").value = "";
    document.getElementById("avatarFileStatus").textContent = "Maximum size 512 KB after optimization";
    document.getElementById("avatarPreviewRow").style.display = "none";
  }

  function countPendingChanges(){
    if(!tvState) return 0;
    let c = 0;
    c += draft.reposAdd.length + draft.reposRemove.size + (draft.syncOfficial ? 1 : 0);
    c += draft.addonsAdd.length + draft.addonsRemove.size + Object.keys(draft.addonToggles).length;
    c += Object.keys(draft.scraperToggles).length + draft.scrapersUninstall.size;
    if(draft.debridEnabled !== null && draft.debridEnabled !== tvState.debrid.enabled) c++;
    if(draft.debridProvider !== null && draft.debridProvider !== tvState.debrid.activeProvider) c++;
    ["realDebridKey","allDebridKey","torBoxKey"].forEach(k => { if(draft.debridKeys[k] !== null) c++; });
    if(tvState.trakt){
      if(draft.traktDisconnect && tvState.trakt.connected) c++;
      if(draft.traktCode) c++;
      Object.keys(draft.traktToggles).forEach(k => {
        if(draft.traktToggles[k] !== tvState.trakt[k]) c++;
      });
    }
    if(draft.simklDisconnect && tvState.simkl.connected) c++;
    if(draft.simklCode) c++;
    Object.keys(draft.simklToggles).forEach(k => {
      if(draft.simklToggles[k] !== tvState.simkl[k]) c++;
    });
    if(tvState.google){
      if(draft.googleSignOut && tvState.google.connected) c++;
      if(draft.googleToken) c++;
      Object.keys(draft.googleToggles).forEach(k => {
        if(draft.googleToggles[k] !== tvState.google[k]) c++;
      });
    }
    if(draft.avatarCustomBase64 || draft.avatarPresetId) c++;
    if(draft.backupJson) c++;
    return c;
  }

  function updateDock(){
    const count = countPendingChanges();
    const dock = document.getElementById("commitDock");
    if(count > 0 && activeTab !== "search"){
      dock.classList.add("show");
      document.getElementById("dockCountText").textContent = count + (count === 1 ? " pending change" : " pending changes");
    } else {
      dock.classList.remove("show");
    }
  }

  function buildTabs(){
    const baseTabs = [
      {id:"plugins",label:"Plugins"},
      {id:"addons",label:"Addons"},
      {id:"debrid",label:"Debrid"},
      {id:"trakt",label:"Trakt"},
      {id:"simkl",label:"Simkl"},
      {id:"google",label:"Cloud Sync"},
      {id:"avatar",label:"Avatar"},
      {id:"backup",label:"Backup"}
    ];
    const tabs = activeTab === "search"
      ? [{id:"search",label:"TV Search"}].concat(baseTabs)
      : baseTabs;
    const bar = document.getElementById("tabBar");
    clearNode(bar);
    tabs.forEach(t => {
      const b = el("button", "tab" + (activeTab === t.id ? " active" : ""), t.label);
      b.type = "button";
      b.onclick = () => switchTab(t.id);
      bar.appendChild(b);
    });
    document.querySelectorAll(".section").forEach(s => s.classList.remove("active"));
    const target = document.getElementById("sec-" + activeTab);
    if(target) target.classList.add("active");
    updateDock();
  }

  function switchTab(id){
    activeTab = id;
    buildTabs();
  }

  function renderAll(){
    if(!tvState) return;
    document.getElementById("deviceSubtitle").textContent = tvState.tvDeviceName + " · v" + tvState.appVersion;
    renderPlugins();
    renderAddons();
    renderDebrid();
    renderTrakt();
    renderSimkl();
    renderGoogle();
    renderAvatar();
    renderBackup();
    updateDock();
  }

  function renderPlugins(){
    const syncSw = document.getElementById("syncOfficialSwitch");
    syncSw.className = "switch" + (draft.syncOfficial ? " on" : "");

    const repoList = document.getElementById("repoList");
    clearNode(repoList);
    draft.reposAdd.forEach((url, idx) => {
      const r = el("div", "row staged-add");
      const meta = el("div", "row-meta");
      meta.appendChild(el("div", "row-title", url));
      meta.appendChild(el("div", "row-sub", "Staged to add on commit"));
      const act = el("div", "row-actions");
      act.appendChild(el("span", "chip add", "NEW"));
      const rm = el("button", "btn sm", "Undo");
      rm.type = "button";
      rm.onclick = () => { draft.reposAdd.splice(idx, 1); renderPlugins(); updateDock(); };
      act.appendChild(rm);
      r.appendChild(meta); r.appendChild(act);
      repoList.appendChild(r);
    });

    if(tvState.repositories.length === 0 && draft.reposAdd.length === 0){
      repoList.appendChild(el("div", "empty", "No repositories installed yet. Stage a URL above or sync official repositories."));
    } else {
      tvState.repositories.forEach(repo => {
        const isRem = draft.reposRemove.has(repo.url);
        const r = el("div", "row" + (isRem ? " staged-remove" : ""));
        const meta = el("div", "row-meta");
        meta.appendChild(el("div", "row-title", repo.name));
        meta.appendChild(el("div", "row-sub", repo.scraperCount + " scrapers · " + repo.url));
        const act = el("div", "row-actions");
        if(isRem) act.appendChild(el("span", "chip rem", "REMOVING"));
        const btn = el("button", "btn sm " + (isRem ? "" : "danger"), isRem ? "Undo" : "Remove");
        btn.type = "button";
        btn.onclick = () => {
          if(isRem) draft.reposRemove.delete(repo.url); else draft.reposRemove.add(repo.url);
          renderPlugins(); updateDock();
        };
        act.appendChild(btn);
        r.appendChild(meta); r.appendChild(act);
        repoList.appendChild(r);
      });
    }

    const filter = (document.getElementById("scraperFilterInput").value || "").trim().toLowerCase();
    const scraperList = document.getElementById("scraperList");
    clearNode(scraperList);
    const items = tvState.scrapers.filter(s => !filter || s.name.toLowerCase().includes(filter) || s.description.toLowerCase().includes(filter));
    if(items.length === 0){
      scraperList.appendChild(el("div", "empty", tvState.scrapers.length === 0 ? "No scrapers installed." : "No matching scrapers."));
    } else {
      items.forEach(s => {
        const isDel = draft.scrapersUninstall.has(s.id);
        const curEnabled = draft.scraperToggles[s.id] !== undefined ? draft.scraperToggles[s.id] : s.enabled;
        const r = el("div", "row" + (isDel ? " staged-remove" : ""));
        const meta = el("div", "row-meta");
        meta.appendChild(el("div", "row-title", s.name + " · v" + s.version));
        meta.appendChild(el("div", "row-sub", s.description || "Streaming provider"));
        const act = el("div", "row-actions");
        if(!isDel){
          const sw = el("button", "switch" + (curEnabled ? " on" : ""));
          sw.type = "button";
          sw.onclick = () => {
            const next = !curEnabled;
            if(next === s.enabled) delete draft.scraperToggles[s.id]; else draft.scraperToggles[s.id] = next;
            renderPlugins(); updateDock();
          };
          act.appendChild(sw);
        }
        if(!s.isBuiltIn){
          const del = el("button", "btn sm " + (isDel ? "" : "danger"), isDel ? "Undo" : "Delete");
          del.type = "button";
          del.onclick = () => {
            if(isDel) draft.scrapersUninstall.delete(s.id); else draft.scrapersUninstall.add(s.id);
            renderPlugins(); updateDock();
          };
          act.appendChild(del);
        }
        r.appendChild(meta); r.appendChild(act);
        scraperList.appendChild(r);
      });
    }
  }

  function renderAddons(){
    const list = document.getElementById("addonList");
    clearNode(list);
    draft.addonsAdd.forEach((url, idx) => {
      const r = el("div", "row staged-add");
      const meta = el("div", "row-meta");
      meta.appendChild(el("div", "row-title", url));
      meta.appendChild(el("div", "row-sub", "Staged Stremio addon"));
      const act = el("div", "row-actions");
      act.appendChild(el("span", "chip add", "NEW"));
      const undo = el("button", "btn sm", "Undo");
      undo.type = "button";
      undo.onclick = () => { draft.addonsAdd.splice(idx, 1); renderAddons(); updateDock(); };
      act.appendChild(undo);
      r.appendChild(meta); r.appendChild(act);
      list.appendChild(r);
    });

    if(tvState.addons.length === 0 && draft.addonsAdd.length === 0){
      list.appendChild(el("div", "empty", "No Stremio addons installed."));
      return;
    }

    tvState.addons.forEach(a => {
      const isRem = draft.addonsRemove.has(a.manifestUrl);
      const curEn = draft.addonToggles[a.manifestUrl] !== undefined ? draft.addonToggles[a.manifestUrl] : a.enabled;
      const r = el("div", "row" + (isRem ? " staged-remove" : ""));
      const meta = el("div", "row-meta");
      meta.appendChild(el("div", "row-title", a.title + " · v" + a.version));
      meta.appendChild(el("div", "row-sub", a.description || a.manifestUrl));
      const act = el("div", "row-actions");
      if(a.configurable && a.configureUrl && !isRem){
        const cfg = el("a", "btn sm", "Configure");
        cfg.href = a.configureUrl;
        cfg.target = "_blank";
        cfg.rel = "noopener noreferrer";
        act.appendChild(cfg);
      }
      if(!isRem){
        const sw = el("button", "switch" + (curEn ? " on" : ""));
        sw.type = "button";
        sw.onclick = () => {
          const next = !curEn;
          if(next === a.enabled) delete draft.addonToggles[a.manifestUrl]; else draft.addonToggles[a.manifestUrl] = next;
          renderAddons(); updateDock();
        };
        act.appendChild(sw);
      }
      const del = el("button", "btn sm " + (isRem ? "" : "danger"), isRem ? "Undo" : "Remove");
      del.type = "button";
      del.onclick = () => {
        if(isRem) draft.addonsRemove.delete(a.manifestUrl); else draft.addonsRemove.add(a.manifestUrl);
        renderAddons(); updateDock();
      };
      act.appendChild(del);
      r.appendChild(meta); r.appendChild(act);
      list.appendChild(r);
    });
  }

  function renderDebrid(){
    const enabled = draft.debridEnabled !== null ? draft.debridEnabled : tvState.debrid.enabled;
    const provider = draft.debridProvider !== null ? draft.debridProvider : tvState.debrid.activeProvider;
    document.getElementById("debridEnabledSwitch").className = "switch" + (enabled ? " on" : "");

    const seg = document.getElementById("debridProviderSeg");
    clearNode(seg);
    [{id:"realdebrid",label:"Real-Debrid"},{id:"alldebrid",label:"AllDebrid"},{id:"torbox",label:"TorBox"}].forEach(p => {
      const b = el("button", "seg-btn" + (provider === p.id ? " active" : ""), p.label);
      b.type = "button";
      b.onclick = () => {
        draft.debridProvider = (p.id === tvState.debrid.activeProvider) ? null : p.id;
        renderDebrid(); updateDock();
      };
      seg.appendChild(b);
    });

    const panel = document.getElementById("debridKeysPanel");
    clearNode(panel);
    panel.appendChild(el("h2", "panel-title", "API Tokens"));
    const rows = [
      {key:"realDebridKey", label:"Real-Debrid", configured:tvState.debrid.realDebridConfigured, hint:tvState.debrid.realDebridHint},
      {key:"allDebridKey", label:"AllDebrid", configured:tvState.debrid.allDebridConfigured, hint:tvState.debrid.allDebridHint},
      {key:"torBoxKey", label:"TorBox", configured:tvState.debrid.torBoxConfigured, hint:tvState.debrid.torBoxHint}
    ];
    rows.forEach(item => {
      const staged = draft.debridKeys[item.key];
      const block = el("div", "row");
      block.style.flexDirection = "column";
      block.style.alignItems = "stretch";
      const top = el("div", "");
      top.style.display = "flex";
      top.style.justifyContent = "space-between";
      top.style.alignItems = "center";
      top.style.marginBottom = "8px";
      const left = el("div", "row-meta");
      left.appendChild(el("div", "row-title", item.label + " API Key"));
      const subText = staged === "" ? "Staged to clear key" : (staged ? "New key staged" : item.hint);
      left.appendChild(el("div", "row-sub", subText));
      top.appendChild(left);
      if(staged !== null){
        const u = el("button", "btn sm", "Undo");
        u.type = "button";
        u.onclick = () => { draft.debridKeys[item.key] = null; renderDebrid(); updateDock(); };
        top.appendChild(u);
      } else if(item.configured){
        const clr = el("button", "btn sm danger", "Clear Key");
        clr.type = "button";
        clr.onclick = () => { draft.debridKeys[item.key] = ""; renderDebrid(); updateDock(); };
        top.appendChild(clr);
      }
      block.appendChild(top);
      const inpRow = el("div", "field-row");
      const inp = el("input", "input");
      inp.type = "password";
      inp.placeholder = item.configured ? "Paste replacement key..." : "Paste " + item.label + " secret token...";
      inp.value = staged && staged.length > 0 ? staged : "";
      inp.oninput = () => {
        const v = inp.value.trim();
        draft.debridKeys[item.key] = v.length > 0 ? v : null;
        updateDock();
      };
      inpRow.appendChild(inp);
      block.appendChild(inpRow);
      panel.appendChild(block);
    });
  }

  function renderTrakt(){
    if(!tvState.trakt) return;
    const connected = tvState.trakt.connected && !draft.traktDisconnect;
    const uname = tvState.trakt.username || "Trakt User";
    document.getElementById("traktStatusCopy").textContent = draft.traktDisconnect
      ? "Staged to disconnect Trakt.tv on commit."
      : draft.traktCode
        ? "New Trakt code/token staged. Tap Commit to verify and link on TV."
        : connected
          ? "Linked to " + uname + " on your TV. Adjust sync toggles below or disconnect."
          : "Tap Authorize to sign in on Trakt.tv in your phone browser, then paste the redirect link or code below.";

    const discBtn = document.getElementById("traktDisconnectBtn");
    discBtn.style.display = tvState.trakt.connected ? "inline-flex" : "none";
    discBtn.textContent = draft.traktDisconnect ? "Undo Disconnect" : "Stage Disconnect";

    const list = document.getElementById("traktTogglesList");
    clearNode(list);
    if(connected || draft.traktCode){
      [
        {k:"scrobbleEnabled", t:"Auto-scrobble playback", d:"Broadcast live playback and 85% completion to Trakt"},
        {k:"syncWatchlist", t:"Sync watchlist", d:"Keep Trakt watchlist aligned with Library"},
        {k:"syncPlayback", t:"Sync playback progress", d:"Resume movies and episodes across Trakt apps"},
        {k:"syncHistory", t:"Sync watched history", d:"Import & export completed movies and episodes"}
      ].forEach(item => {
        const cur = draft.traktToggles[item.k] !== undefined ? draft.traktToggles[item.k] : tvState.trakt[item.k];
        const r = el("div", "row");
        const m = el("div", "row-meta");
        m.appendChild(el("div", "row-title", item.t));
        m.appendChild(el("div", "row-sub", item.d));
        const sw = el("button", "switch" + (cur ? " on" : ""));
        sw.type = "button";
        sw.onclick = () => {
          const next = !cur;
          if(next === tvState.trakt[item.k]) delete draft.traktToggles[item.k]; else draft.traktToggles[item.k] = next;
          renderTrakt(); updateDock();
        };
        r.appendChild(m); r.appendChild(sw);
        list.appendChild(r);
      });
    }
  }

  function renderSimkl(){
    const connected = tvState.simkl.connected && !draft.simklDisconnect;
    document.getElementById("simklStatusCopy").textContent = draft.simklDisconnect
      ? "Staged to disconnect Simkl on commit."
      : draft.simklCode
        ? "New Simkl code/token staged. Tap Commit to verify and link on TV."
        : connected
          ? "Simkl is linked on your TV. Adjust sync toggles below or disconnect."
          : "Tap Authorize to sign in on Simkl in your phone browser, then paste the redirect URL or code below.";

    const discBtn = document.getElementById("simklDisconnectBtn");
    discBtn.style.display = tvState.simkl.connected ? "inline-flex" : "none";
    discBtn.textContent = draft.simklDisconnect ? "Undo Disconnect" : "Stage Disconnect";

    const list = document.getElementById("simklTogglesList");
    clearNode(list);
    if(connected || draft.simklCode){
      [
        {k:"scrobbleEnabled", t:"Live scrobbling", d:"Mark watched automatically at 80% playback"},
        {k:"syncWatchlist", t:"Plan to Watch", d:"Two-way watchlist sync with Simkl"},
        {k:"syncHistory", t:"Watch history", d:"Import & export watched episodes and movies"}
      ].forEach(item => {
        const cur = draft.simklToggles[item.k] !== undefined ? draft.simklToggles[item.k] : tvState.simkl[item.k];
        const r = el("div", "row");
        const m = el("div", "row-meta");
        m.appendChild(el("div", "row-title", item.t));
        m.appendChild(el("div", "row-sub", item.d));
        const sw = el("button", "switch" + (cur ? " on" : ""));
        sw.type = "button";
        sw.onclick = () => {
          const next = !cur;
          if(next === tvState.simkl[item.k]) delete draft.simklToggles[item.k]; else draft.simklToggles[item.k] = next;
          renderSimkl(); updateDock();
        };
        r.appendChild(m); r.appendChild(sw);
        list.appendChild(r);
      });
    }
  }

  function renderGoogle(){
    if(!tvState.google) return;
    const connected = tvState.google.connected && !draft.googleSignOut;
    const label = tvState.google.email || tvState.google.displayName || "Cloud Account";
    document.getElementById("googleStatusCopy").textContent = draft.googleSignOut
      ? "Staged to sign out of Google Cloud Sync on commit."
      : draft.googleToken
        ? "Cloud credential staged. Tap Commit to verify and restore your cloud sync on TV."
        : connected
          ? "Signed in as " + label + ". Toggle synced categories below or sign out."
          : "Tap Continue with Google on your phone browser, then copy the resulting redirect link (or paste a Supabase refresh token) below.";

    const authBtn = document.getElementById("googleAuthBtn");
    authBtn.disabled = !tvState.google.oauthConfigured;
    const outBtn = document.getElementById("googleSignOutBtn");
    outBtn.style.display = tvState.google.connected ? "inline-flex" : "none";
    outBtn.textContent = draft.googleSignOut ? "Undo Sign Out" : "Stage Sign Out";

    const list = document.getElementById("googleTogglesList");
    clearNode(list);
    if(connected || draft.googleToken){
      [
        {k:"syncPlayback", t:"Watch progress & history", d:"Sync Continue Watching across Mobile & TV"},
        {k:"syncWatchlist", t:"Watchlist & bookmarks", d:"Keep saved movies and shows synced"},
        {k:"syncPlaylists", t:"Custom playlists", d:"Sync custom collections across devices"},
        {k:"syncSettings", t:"Preferences", d:"Sync subtitle styling, quality, and display settings"},
        {k:"syncAddons", t:"Repos & Stremio addons", d:"Keep sources synchronized across devices"}
      ].forEach(item => {
        const cur = draft.googleToggles[item.k] !== undefined ? draft.googleToggles[item.k] : tvState.google[item.k];
        const r = el("div", "row");
        const m = el("div", "row-meta");
        m.appendChild(el("div", "row-title", item.t));
        m.appendChild(el("div", "row-sub", item.d));
        const sw = el("button", "switch" + (cur ? " on" : ""));
        sw.type = "button";
        sw.onclick = () => {
          const next = !cur;
          if(next === tvState.google[item.k]) delete draft.googleToggles[item.k]; else draft.googleToggles[item.k] = next;
          renderGoogle(); updateDock();
        };
        r.appendChild(m); r.appendChild(sw);
        list.appendChild(r);
      });
    }
  }

  function avatarImageUrl(avatarId){
    return "/api/avatar/image?id=" + encodeURIComponent(avatarId) + "&token=" + encodeURIComponent(TOKEN);
  }

  function renderAvatar(){
    if(!tvState.avatar) return;
    const av = tvState.avatar;
    if(!draft.avatarProfileId || !av.profiles.some(p => p.id === draft.avatarProfileId)){
      draft.avatarProfileId = av.targetProfileId || av.activeProfileId;
    }

    const profRow = document.getElementById("avatarProfileRow");
    clearNode(profRow);
    av.profiles.forEach(p => {
      const chip = el("button", "profile-chip" + (draft.avatarProfileId === p.id ? " active" : ""));
      chip.type = "button";
      const img = document.createElement("img");
      img.src = avatarImageUrl(p.avatarId);
      img.alt = p.name;
      chip.appendChild(img);
      chip.appendChild(el("span", "", p.name));
      chip.onclick = () => {
        draft.avatarProfileId = p.id;
        renderAvatar();
      };
      profRow.appendChild(chip);
    });

    const activeProf = av.profiles.find(p => p.id === draft.avatarProfileId);
    const currentId = draft.avatarPresetId || (activeProf ? activeProf.avatarId : "");

    const grid = document.getElementById("avatarPresetGrid");
    clearNode(grid);
    const options = av.presets.concat(
      (av.recentCustomAvatars || []).map((cid, idx) => ({ id: cid, label: "Recent " + (idx + 1) }))
    );
    options.forEach(opt => {
      const selected = !draft.avatarCustomBase64 && currentId === opt.id;
      const tile = el("button", "avatar-tile" + (selected ? " active" : ""));
      tile.type = "button";
      const img = document.createElement("img");
      img.src = avatarImageUrl(opt.id);
      img.alt = opt.label;
      tile.appendChild(img);
      tile.appendChild(el("span", "", opt.label));
      tile.onclick = () => {
        draft.avatarCustomBase64 = null;
        draft.avatarCustomSizeKb = 0;
        document.getElementById("avatarPreviewRow").style.display = "none";
        draft.avatarPresetId = (activeProf && opt.id === activeProf.avatarId) ? null : opt.id;
        renderAvatar(); updateDock();
      };
      grid.appendChild(tile);
    });
  }

  function renderBackup(){
    const s = tvState.backupStats;
    document.getElementById("backupStatsText").textContent =
      s.repositoriesCount + " repos · " + s.addonsCount + " addons · " + s.scrapersCount + " scrapers · " + s.profilesCount + " profiles";
  }

  async function apiFetch(path, opts){
    const res = await fetch(path, Object.assign({headers: HEADERS}, opts || {}));
    if(res.status === 401){
      document.getElementById("statusDot").classList.add("offline");
      document.getElementById("statusText").textContent = "Ended";
      showBanner("TV session closed or expired. Scan a fresh QR code on your TV to reconnect.", false);
      throw new Error("Session expired");
    }
    if(res.status === 429){
      const errBody = await res.json().catch(() => ({}));
      const msg = errBody.error || "Too many attempts. Wait 60s and reopen the QR portal on your TV.";
      showBanner(msg, false);
      throw new Error(msg);
    }
    return res;
  }

  async function loadState(){
    try{
      const res = await apiFetch("/api/state");
      tvState = await res.json();
      document.getElementById("statusDot").classList.remove("offline");
      document.getElementById("statusText").textContent = "Connected";
      renderAll();
      if(tvState.pendingCommit && tvState.pendingCommit.status === "AWAITING_TV_CONFIRMATION"){
        showPendingModal(tvState.pendingCommit, []);
        startStatusPolling();
      }
    }catch(e){
      document.getElementById("statusDot").classList.add("offline");
      document.getElementById("statusText").textContent = "Offline";
      showBanner("Cannot reach TV on local network. Make sure phone and TV share the same Wi-Fi.", false);
    }
  }

  function showPendingModal(commit, validations){
    const ov = document.getElementById("commitOverlay");
    ov.classList.add("show");
    const spin = document.getElementById("modalSpinner");
    const title = document.getElementById("modalTitle");
    const body = document.getElementById("modalBody");
    const closeBtn = document.getElementById("modalCloseBtn");
    const diffList = document.getElementById("modalDiffList");
    const errList = document.getElementById("modalErrList");
    clearNode(diffList);
    clearNode(errList);

    if(!commit){
      spin.style.display = "none";
      title.textContent = "Validation Failed";
      body.textContent = "Fix the highlighted issues below and try again.";
      closeBtn.style.display = "inline-flex";
    } else if(commit.status === "AWAITING_TV_CONFIRMATION"){
      spin.style.display = "block";
      title.textContent = "Confirm on Your TV";
      body.textContent = "Review the confirmation dialog on your TV screen and press Apply Changes.";
      closeBtn.style.display = "none";
    } else if(commit.status === "APPLYING"){
      spin.style.display = "block";
      title.textContent = "Applying Changes...";
      body.textContent = "Saving validated changes to Euthopiar TV.";
      closeBtn.style.display = "none";
    } else if(commit.status === "APPLIED"){
      spin.style.display = "none";
      title.textContent = "Committed to TV";
      body.textContent = commit.resultMessage || "All approved changes are live on your TV.";
      closeBtn.style.display = "inline-flex";
    } else {
      spin.style.display = "none";
      title.textContent = commit.status === "REJECTED_ON_TV" ? "Rejected on TV" : "Commit Failed";
      body.textContent = commit.resultMessage || "Changes were not applied. Your staged edits remain intact.";
      closeBtn.style.display = "inline-flex";
    }

    if(commit && commit.summary){
      commit.summary.forEach(item => {
        const row = el("div", "diff-item");
        const badgeCls = item.operation === "REMOVE" ? "chip rem" : (item.operation === "ADD" ? "chip add" : "chip upd");
        row.appendChild(el("span", badgeCls, item.operation));
        const txt = el("div", "row-meta");
        txt.appendChild(el("div", "row-title", item.title));
        if(item.detail) txt.appendChild(el("div", "row-sub", item.detail));
        row.appendChild(txt);
        diffList.appendChild(row);
      });
    }

    const errors = (validations || []).filter(v => !v.valid).map(v => v.label + ": " + (v.errorMessage || "Invalid"));
    if(commit && commit.warnings){
      commit.warnings.forEach(w => { if(!errors.includes(w)) errors.push(w); });
    }
    errors.forEach(msg => errList.appendChild(el("div", "err-item", msg)));
  }

  function startStatusPolling(){
    if(pollTimer) clearInterval(pollTimer);
    pollTimer = setInterval(async () => {
      try{
        const res = await apiFetch("/api/commit/status");
        const data = await res.json();
        if(!data.commit) return;
        showPendingModal(data.commit, []);
        if(data.commit.status === "APPLIED"){
          clearInterval(pollTimer); pollTimer = null;
          resetDraft();
          await loadState();
        } else if(data.commit.status === "REJECTED_ON_TV" || data.commit.status === "FAILED"){
          clearInterval(pollTimer); pollTimer = null;
        }
      }catch(_){
        clearInterval(pollTimer); pollTimer = null;
      }
    }, 900);
  }

  async function submitCommit(){
    showBanner("", false);
    const ov = document.getElementById("commitOverlay");
    ov.classList.add("show");
    document.getElementById("modalSpinner").style.display = "block";
    document.getElementById("modalTitle").textContent = "Validating changes...";
    document.getElementById("modalBody").textContent = "Checking URLs, manifests, and tokens on TV.";
    document.getElementById("modalCloseBtn").style.display = "none";
    clearNode(document.getElementById("modalDiffList"));
    clearNode(document.getElementById("modalErrList"));

    const debridHasDiff = (draft.debridEnabled !== null && draft.debridEnabled !== tvState.debrid.enabled)
      || (draft.debridProvider !== null && draft.debridProvider !== tvState.debrid.activeProvider)
      || draft.debridKeys.realDebridKey !== null
      || draft.debridKeys.allDebridKey !== null
      || draft.debridKeys.torBoxKey !== null;

    const traktHasDiff = !!tvState.trakt && (draft.traktDisconnect || !!draft.traktCode || Object.keys(draft.traktToggles).length > 0);
    const simklHasDiff = draft.simklDisconnect || !!draft.simklCode || Object.keys(draft.simklToggles).length > 0;
    const googleHasDiff = !!tvState.google && (draft.googleSignOut || !!draft.googleToken || Object.keys(draft.googleToggles).length > 0);
    const avatarHasDiff = !!(draft.avatarCustomBase64 || draft.avatarPresetId);

    const payload = {
      repositoriesToAdd: draft.reposAdd,
      repositoriesToRemove: Array.from(draft.reposRemove),
      syncOfficialRepos: draft.syncOfficial,
      addonsToAdd: draft.addonsAdd,
      addonsToRemove: Array.from(draft.addonsRemove),
      addonToggleChanges: draft.addonToggles,
      scraperToggleChanges: draft.scraperToggles,
      scrapersToUninstall: Array.from(draft.scrapersUninstall),
      debridChanges: debridHasDiff ? {
        enabled: draft.debridEnabled,
        activeProvider: draft.debridProvider,
        realDebridKey: draft.debridKeys.realDebridKey,
        allDebridKey: draft.debridKeys.allDebridKey,
        torBoxKey: draft.debridKeys.torBoxKey
      } : null,
      traktChanges: traktHasDiff ? {
        codeOrToken: draft.traktCode,
        disconnect: draft.traktDisconnect,
        scrobbleEnabled: draft.traktToggles.scrobbleEnabled ?? null,
        syncWatchlist: draft.traktToggles.syncWatchlist ?? null,
        syncPlayback: draft.traktToggles.syncPlayback ?? null,
        syncHistory: draft.traktToggles.syncHistory ?? null
      } : null,
      simklChanges: simklHasDiff ? {
        codeOrToken: draft.simklCode,
        disconnect: draft.simklDisconnect,
        scrobbleEnabled: draft.simklToggles.scrobbleEnabled ?? null,
        syncWatchlist: draft.simklToggles.syncWatchlist ?? null,
        syncHistory: draft.simklToggles.syncHistory ?? null
      } : null,
      googleChanges: googleHasDiff ? {
        tokenOrRedirectUrl: draft.googleToken,
        signOut: draft.googleSignOut,
        syncPlayback: draft.googleToggles.syncPlayback ?? null,
        syncWatchlist: draft.googleToggles.syncWatchlist ?? null,
        syncPlaylists: draft.googleToggles.syncPlaylists ?? null,
        syncSettings: draft.googleToggles.syncSettings ?? null,
        syncAddons: draft.googleToggles.syncAddons ?? null
      } : null,
      avatarChanges: avatarHasDiff ? {
        profileId: draft.avatarProfileId,
        presetOrRecentAvatarId: draft.avatarCustomBase64 ? null : draft.avatarPresetId,
        customImageBase64: draft.avatarCustomBase64
      } : null,
      backupRestoreJson: draft.backupJson
    };

    try{
      const res = await apiFetch("/api/commit", {method:"POST", body:JSON.stringify(payload)});
      const data = await res.json();
      if(data.accepted && data.commit){
        showPendingModal(data.commit, data.validationResults || []);
        startStatusPolling();
      } else {
        showPendingModal(null, data.validationResults || [{valid:false, label:"Commit", errorMessage:data.message || "Validation failed"}]);
      }
    }catch(e){
      showPendingModal(null, [{valid:false, label:"Connection", errorMessage:e.message || "Could not reach TV"}]);
    }
  }

  function encodeImageForAvatar(file){
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onerror = () => reject(new Error("Could not read image file"));
      reader.onload = () => {
        const img = new Image();
        img.onerror = () => reject(new Error("Unsupported or corrupt image"));
        img.onload = () => {
          const size = 256;
          const canvas = document.createElement("canvas");
          canvas.width = size;
          canvas.height = size;
          const ctx = canvas.getContext("2d");
          const minSide = Math.min(img.width, img.height);
          const sx = (img.width - minSide) / 2;
          const sy = (img.height - minSide) / 2;
          ctx.drawImage(img, sx, sy, minSide, minSide, 0, 0, size, size);
          let dataUrl = canvas.toDataURL("image/png");
          if(dataUrl.length > 680000){
            dataUrl = canvas.toDataURL("image/jpeg", 0.90);
          }
          const b64Len = Math.floor((dataUrl.split(",")[1] || "").length * 0.75);
          if(b64Len > 512 * 1024){
            dataUrl = canvas.toDataURL("image/jpeg", 0.76);
          }
          const finalBytes = Math.floor((dataUrl.split(",")[1] || "").length * 0.75);
          if(finalBytes > 512 * 1024){
            reject(new Error("Image remains over 512 KB after optimization"));
            return;
          }
          resolve({ dataUrl, kb: Math.max(1, Math.round(finalBytes / 1024)) });
        };
        img.src = reader.result;
      };
      reader.readAsDataURL(file);
    });
  }

  function wireEvents(){
    document.getElementById("repoUrlInput").onkeydown = (e) => {
      if(e.key === "Enter"){ e.preventDefault(); document.getElementById("stageRepoBtn").click(); }
    };
    document.getElementById("addonUrlInput").onkeydown = (e) => {
      if(e.key === "Enter"){ e.preventDefault(); document.getElementById("stageAddonBtn").click(); }
    };
    document.getElementById("traktCodeInput").onkeydown = (e) => {
      if(e.key === "Enter"){ e.preventDefault(); document.getElementById("stageTraktTokenBtn").click(); }
    };
    document.getElementById("simklCodeInput").onkeydown = (e) => {
      if(e.key === "Enter"){ e.preventDefault(); document.getElementById("stageSimklTokenBtn").click(); }
    };
    document.getElementById("googleTokenInput").onkeydown = (e) => {
      if(e.key === "Enter"){ e.preventDefault(); document.getElementById("stageGoogleTokenBtn").click(); }
    };

    document.getElementById("stageRepoBtn").onclick = () => {
      const inp = document.getElementById("repoUrlInput");
      const val = inp.value.trim();
      if(!val){ showBanner("Enter a repository manifest URL first.", false); return; }
      if(!/^https?:\/\//i.test(val)){ showBanner("Repository URL must start with http:// or https://", false); return; }
      if(!draft.reposAdd.includes(val)) draft.reposAdd.push(val);
      inp.value = "";
      showBanner("", false);
      renderPlugins(); updateDock();
    };
    document.getElementById("syncOfficialSwitch").onclick = () => {
      draft.syncOfficial = !draft.syncOfficial;
      renderPlugins(); updateDock();
    };
    document.getElementById("scraperFilterInput").oninput = () => renderPlugins();

    document.getElementById("stageAddonBtn").onclick = () => {
      const inp = document.getElementById("addonUrlInput");
      const val = inp.value.trim();
      if(!val){ showBanner("Enter a Stremio addon manifest URL first.", false); return; }
      if(!/^(https?|stremio):\/\//i.test(val)){ showBanner("Addon URL must start with https:// or stremio://", false); return; }
      if(!draft.addonsAdd.includes(val)) draft.addonsAdd.push(val);
      inp.value = "";
      showBanner("", false);
      renderAddons(); updateDock();
    };

    document.getElementById("debridEnabledSwitch").onclick = () => {
      const cur = draft.debridEnabled !== null ? draft.debridEnabled : tvState.debrid.enabled;
      const next = !cur;
      draft.debridEnabled = (next === tvState.debrid.enabled) ? null : next;
      renderDebrid(); updateDock();
    };

    document.getElementById("traktAuthBtn").onclick = async () => {
      try{
        const res = await apiFetch("/api/trakt-auth");
        const data = await res.json();
        if(data.authUrl) window.open(data.authUrl, "_blank", "noopener");
      }catch(e){ showBanner("Could not start Trakt authorization: " + e.message, false); }
    };
    document.getElementById("stageTraktTokenBtn").onclick = () => {
      const val = document.getElementById("traktCodeInput").value.trim();
      if(!val){ showBanner("Paste the Trakt redirect URL or authorization code first.", false); return; }
      draft.traktCode = val;
      draft.traktDisconnect = false;
      showBanner("", false);
      renderTrakt(); updateDock();
    };
    document.getElementById("traktDisconnectBtn").onclick = () => {
      draft.traktDisconnect = !draft.traktDisconnect;
      if(draft.traktDisconnect) draft.traktCode = null;
      renderTrakt(); updateDock();
    };

    document.getElementById("simklAuthBtn").onclick = async () => {
      try{
        const res = await apiFetch("/api/simkl/auth-url");
        const data = await res.json();
        if(data.authUrl) window.open(data.authUrl, "_blank", "noopener");
      }catch(e){ showBanner("Could not start Simkl authorization: " + e.message, false); }
    };
    document.getElementById("stageSimklTokenBtn").onclick = () => {
      const val = document.getElementById("simklCodeInput").value.trim();
      if(!val){ showBanner("Paste the Simkl redirect URL, code, or token first.", false); return; }
      draft.simklCode = val;
      draft.simklDisconnect = false;
      showBanner("", false);
      renderSimkl(); updateDock();
    };
    document.getElementById("simklDisconnectBtn").onclick = () => {
      draft.simklDisconnect = !draft.simklDisconnect;
      if(draft.simklDisconnect) draft.simklCode = null;
      renderSimkl(); updateDock();
    };

    document.getElementById("googleAuthBtn").onclick = async () => {
      try{
        const res = await apiFetch("/api/google/auth-url");
        const data = await res.json();
        if(data.configured && data.authUrl){
          window.open(data.authUrl, "_blank", "noopener");
        } else {
          showBanner("Supabase Cloud Sync is not configured in this build.", false);
        }
      }catch(e){ showBanner("Could not start Google Cloud sign-in: " + e.message, false); }
    };
    document.getElementById("stageGoogleTokenBtn").onclick = () => {
      const val = document.getElementById("googleTokenInput").value.trim();
      if(!val){ showBanner("Paste your Google/Supabase redirect URL or refresh token first.", false); return; }
      draft.googleToken = val;
      draft.googleSignOut = false;
      showBanner("", false);
      renderGoogle(); updateDock();
    };
    document.getElementById("googleSignOutBtn").onclick = () => {
      draft.googleSignOut = !draft.googleSignOut;
      if(draft.googleSignOut) draft.googleToken = null;
      renderGoogle(); updateDock();
    };

    document.getElementById("avatarFileInput").onchange = async (ev) => {
      const file = ev.target.files && ev.target.files[0];
      if(!file) return;
      if(!/^image\/(png|jpeg|jpg)$/i.test(file.type)){
        showBanner("Please choose a PNG or JPEG image.", false); return;
      }
      try{
        const result = await encodeImageForAvatar(file);
        draft.avatarCustomBase64 = result.dataUrl;
        draft.avatarCustomSizeKb = result.kb;
        draft.avatarPresetId = null;
        document.getElementById("avatarCustomPreview").src = result.dataUrl;
        document.getElementById("avatarCustomTitle").textContent = file.name;
        document.getElementById("avatarCustomSub").textContent = result.kb + " KB PNG/JPEG staged · Tap Commit";
        document.getElementById("avatarPreviewRow").style.display = "flex";
        document.getElementById("avatarFileStatus").textContent = file.name + " (" + result.kb + " KB)";
        showBanner("", false);
        renderAvatar(); updateDock();
      }catch(e){
        showBanner(e.message || "Could not process selected photo.", false);
      }
    };
    document.getElementById("avatarCustomClearBtn").onclick = () => {
      draft.avatarCustomBase64 = null;
      draft.avatarCustomSizeKb = 0;
      document.getElementById("avatarPreviewRow").style.display = "none";
      document.getElementById("avatarFileStatus").textContent = "Maximum size 512 KB after optimization";
      renderAvatar(); updateDock();
    };

    document.getElementById("exportBackupBtn").onclick = () => {
      window.location.href = "/api/backup/export?token=" + encodeURIComponent(TOKEN);
    };
    document.getElementById("backupFileInput").onchange = async (ev) => {
      const file = ev.target.files && ev.target.files[0];
      if(!file) return;
      if(file.size > 15 * 1024 * 1024){
        showBanner("Backup file exceeds the 15 MB limit.", false); return;
      }
      const text = await file.text();
      try{
        const res = await apiFetch("/api/backup/inspect", {method:"POST", body:JSON.stringify({rawJson:text})});
        const info = await res.json();
        if(!info.valid){
          showBanner(info.errorMessage || "Invalid Euthopiar backup file.", false);
          draft.backupJson = null;
          document.getElementById("backupFileStatus").textContent = "Invalid file";
        } else {
          draft.backupJson = text;
          draft.backupSummary = info;
          showBanner("Backup verified and staged. Tap Commit to confirm restore on TV.", true);
          document.getElementById("backupFileStatus").textContent =
            file.name + " · " + info.preferencesCount + " settings · " + info.repositoriesCount + " repos · " + info.addonsCount + " addons";
        }
        updateDock();
      }catch(e){
        showBanner("Failed to inspect backup: " + e.message, false);
      }
    };

    const searchInp = document.getElementById("tvSearchInput");
    searchInp.oninput = () => {
      clearTimeout(searchDebounce);
      searchDebounce = setTimeout(() => {
        apiFetch("/api/search/push", {method:"POST", body:JSON.stringify({query:searchInp.value, submit:false})}).catch(()=>{});
      }, 180);
    };
    searchInp.onkeydown = (e) => {
      if(e.key === "Enter"){
        e.preventDefault();
        apiFetch("/api/search/push", {method:"POST", body:JSON.stringify({query:searchInp.value, submit:true})}).catch(()=>{});
      }
    };
    document.getElementById("tvSearchSendBtn").onclick = () => {
      apiFetch("/api/search/push", {method:"POST", body:JSON.stringify({query:searchInp.value, submit:true})}).catch(()=>{});
    };
    document.getElementById("tvSearchClearBtn").onclick = () => {
      searchInp.value = "";
      apiFetch("/api/search/push", {method:"POST", body:JSON.stringify({query:"", submit:false})}).catch(()=>{});
    };

    document.getElementById("discardBtn").onclick = () => { resetDraft(); renderAll(); showBanner("", false); };
    document.getElementById("commitBtn").onclick = () => submitCommit();
    document.getElementById("modalCloseBtn").onclick = () => {
      document.getElementById("commitOverlay").classList.remove("show");
    };
  }

  buildTabs();
  wireEvents();
  loadState();
})();
</script>
</body>
</html>
""".trimIndent()
}
