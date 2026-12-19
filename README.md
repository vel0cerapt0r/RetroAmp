# RetroAmp

A native Android music player inspired by classic desktop audio players. RetroAmp is an independent project and is not affiliated with or endorsed by Winamp.

## Implemented

- Kotlin + Jetpack Compose Android application
- Local audio discovery through Android MediaStore
- Add music folders with Android's system folder picker; selected folders are remembered
- Add individual audio files with Android's multi-file picker; selected files are remembered
- Recursive folder scan with a depth and track-count limit
- Playback using AndroidX Media3 ExoPlayer: play, pause, stop, previous and next
- Background playback through a foreground MediaSession service, with notification and lock-screen media controls
- Persisted playback session, queue order, volume, balance, shuffle and repeat state
- 10-band PCM16 equalizer DSP with preamp, enable/bypass and live response-curve UI
- Live 16-band spectrum analyzer and PCM waveform display
- Playlist queue editing: add, remove and reorder tracks while preserving playback state
- Search across track title, artist and album; elapsed/remaining time display
- Five original built-in themes: Classic Silver, Dark Retro, Neon, Minimal and Tube Lamps
- Live skin switching, persistent selected skin and saved user themes
- Custom skin editor with HEX colors
- Import foundation for classic .wsz ZIP skin packages, including archive size and path validation
- Create, rename, delete and select named playlists; custom playlists retain their saved track list
- Save music libraries that always resolve against the latest scanned catalog
- Saved music libraries resolve against the latest scanned catalog, so newly discovered tracks appear automatically
- Original generated RetroAmp app icon
- Android 8.0 (API 26) and newer

## Skin compatibility notes

Built-in themes are original RetroAmp designs. Tube Lamps is a warm vintage theme inspired by glowing vacuum tubes and walnut audio equipment. The Classic Silver theme is an original interpretation of the classic silver/blue desktop-player aesthetic.

The .wsz importer validates and stores compatible ZIP packages. When present, supported classic bitmap assets (main window, transport, seek, volume, balance and numeric sprites) are loaded by the player. The Equalizer window background is cropped from `eqmain.bmp`; the Playlist Editor header is assembled from the active corner, centered titlebar and repeated filler sprites in `pledit.bmp`. Sprite regions are bounds-checked, and incomplete sheets fall back to the original RetroAmp chrome instead of being stretched. Full pixel-perfect mapping of every classic skin window and control is not yet implemented.

User-created themes and music collection metadata are stored locally. Imported skin packages remain in private app storage. Music files are not uploaded by RetroAmp.

## Current limitations / next milestones

- Complete pixel-perfect `.wsz` rendering for every classic window and control, including playlist borders, footer controls and EQ control sprites
- EQ presets, bass boost and virtualizer (device capability dependent)
- Album art, artist/album/genre views, audio streaming and sleep timer
- Import/export playlists and RetroAmp skin packs
- Import/export playlists and RetroAmp skin packs

## Build

Open the project in Android Studio (JDK 17, Android SDK 35) and sync Gradle.

```bash
gradle testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions runs unit tests on pushes and pull requests. Once permanent signing secrets are configured, every successful push to `main` also builds a signed release APK and publishes a GitHub Release tagged `v0.1.N` (where N is the workflow run number), with generated release notes and the APK attached. Pull requests and unsigned setup runs publish a temporary debug artifact instead.

## Signed releases and update compatibility

RetroAmp release APKs use a dedicated PKCS#12 upload keystore. Never commit the keystore or passwords to this repository. Configure these four repository Actions secrets to enable automatic signed releases:

- `RETROAMP_KEYSTORE_BASE64` — the keystore file encoded as one Base64 string
- `RETROAMP_KEYSTORE_PASSWORD` — keystore password
- `RETROAMP_KEY_ALIAS` — key alias
- `RETROAMP_KEY_PASSWORD` — private-key password

Create a separate key for RetroAmp; do not reuse another app's signing key. Keep a secure offline backup: losing the key prevents future APKs from updating installations signed with it. The first signed release cannot update an earlier debug-signed installation; uninstall that debug build once before installing the first signed release. After that, subsequent releases use the same signature and can update in place.

## Permissions and privacy

The app requests audio-library permission for MediaStore and uses Android's Storage Access Framework for user-selected folders and files. It keeps persistent read access only to sources the user explicitly selects. Audio files and collection metadata are not uploaded.

## Intellectual property

RetroAmp is an independent project and is not affiliated with or endorsed by Winamp. The project bundles original artwork and themes; third-party assets will only be included when their licenses permit redistribution. Users are responsible for ensuring they have rights to import and use third-party skin packages.

## License

No license has been selected yet. Until one is added, the source is publicly visible but reuse and redistribution are not automatically granted.
