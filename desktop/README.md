# Euthopiar for Windows

The Windows app is the Android TV app running on the desktop. The UI is the same Compose code as
the TV build (`app/src/main` and `core/src/main`), compiled for the JVM with Compose
Multiplatform. This module adds two things around it:

- **`src/compat`**: the Android APIs the shared code calls, implemented for Windows. Examples:
  `Context`, SharedPreferences, services/jobs, notifications, WebView (JavaFX WebKit),
  audio effects, and Media3/ExoPlayer on libVLC.
- **`src/main`**: the window (`desktop/Main.kt`), the desktop `MainActivity`, and the few files
  that need a desktop version. A file at the same path as a shared file replaces it.

The shared sources are copied into `build/generated/shared` at build time. A small set of
source filters in `build.gradle.kts` adapts them where Compose Desktop differs only in type.
Nothing under `app/` or `core/` changes.

## Using it

| | |
|---|---|
| Move / select | Arrow keys + Enter, or mouse (hover focuses, click selects) |
| Back | Esc, Backspace, or the mouse back button |
| Fullscreen | F11 or Alt+Enter (the player goes fullscreen on its own) |
| Media keys | Play/pause, next, previous, volume |

Other desktop behaviour:

- **Picture-in-picture:** a small always-on-top window in the bottom-right corner.
- **Keep-awake:** the display stays on while playing.
- **Download notifications:** shown in the system tray.
- **Single window:** a second launch hands its arguments to the running window.
- **Sign-in callbacks:** the installed app registers `euthopiar://` for the current user, so
  Trakt and Simkl sign-in reopen the app.
- **Google sign-in:** uses the system browser with a loopback redirect
  (`http://127.0.0.1:53682/`). Add that URI to the Google web client's authorised redirects.

Data is stored in `%LOCALAPPDATA%\Euthopiar`, and UI errors are logged to
`%LOCALAPPDATA%\Euthopiar\logs\ui-errors.log`.

## Building

You need JDK 17. API keys come from `local.properties` or environment variables, the same as
the Android build.

```
./gradlew :desktop:run                          # run from source
./gradlew :desktop:packageMsi :desktop:packageExe   # installers (on Windows)
```

Playback uses libVLC. CI copies VLC's `libvlc.dll`, `libvlccore.dll` and `plugins/` into
`appResources/windows/vlc`, and the installer ships them; see `.github/workflows/windows.yml`.
When running from source, the app looks for libVLC in these places:

1. `-Deuthopiar.vlc.dir` or `EUTHOPIAR_VLC_DIR`
2. `appResources/windows/vlc`
3. An installed VLC under Program Files

`VlcExoPlayerPlaybackTest` plays a clip end to end through the proxy and libVLC. It runs when
`EUTHOPIAR_TEST_CLIP` points to a 10-second 320×180 mp4, for example one made with
`ffmpeg -f lavfi -i testsrc=size=320x180:rate=25 -t 10 clip.mp4`.

## Known differences from the TV build

- Voice search: there is no speech recogniser, so type instead.
- Device-credential unlock: not available. A PIN-locked profile still unlocks with its PIN.
- Haze: pinned to the 1.5 line, which matches Compose Multiplatform 1.7.
