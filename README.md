# RetroAmp

A native Android music player inspired by the classic Winamp desktop player. RetroAmp is an independent project and is not affiliated with or endorsed by Winamp.

## Implemented

- Kotlin + Jetpack Compose Android application
- Local audio library scan through Android MediaStore
- Track selection and playback using AndroidX Media3 ExoPlayer
- Play, pause, stop, previous and next controls
- Four built-in original color themes: Classic Silver, Dark Retro, Neon and Minimal
- Live skin switching without restarting the app
- Persistent selected skin and saved user themes
- Custom skin editor with HEX colors for background, player panel, accent and text
- Import of classic .wsz ZIP skin packages with archive validation and size/path limits
- Android 8.0 (API 26) and newer

## Skin compatibility notes

Built-in skins are original RetroAmp themes. The Classic Silver theme is an original implementation inspired by the silver/blue desktop-player aesthetic in the project's reference image; it does not bundle Winamp logos or proprietary artwork.

The current .wsz importer validates and stores compatible-looking ZIP packages and adds them to the skin list using the Classic Silver palette as a preview. It does **not yet render the original bitmap assets as a pixel-perfect Winamp skin**. Full mapping of classic skin bitmaps and controls is a future compatibility milestone.

User-created themes are stored locally on the device. Imported skin packages are kept in the app's private storage and are not uploaded or redistributed by RetroAmp.

## Planned

- Classic Winamp-inspired main window, equalizer and playlist panels
- Full rendering of classic .wsz bitmap assets where practical
- Skin pack format and export/share support for original RetroAmp themes
- 10-band equalizer, presets, bass boost and virtualizer (device capability dependent)
- Seek bar, elapsed/remaining time, volume and repeat/shuffle modes
- Album art, artist/album/folder library views and playlist management
- Background playback with MediaSession, notification and lock-screen controls
- Audio visualizations, sleep timer, headset and Bluetooth controls
- Import/export playlists and playback history

## Build

Open the project in Android Studio (JDK 17, Android SDK 35) and sync Gradle.

To build a debug APK from a machine with Gradle 8.9 installed:

```bash
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Permissions and privacy

The app requests access to audio files on the device to build the local music library. Music files, library contents and imported skin packages are not uploaded by the app.

## Project status

Early development. The skin catalog, theme persistence, custom theme editor and .wsz archive import foundation are implemented. The equalizer, full classic bitmap rendering and background media session are not implemented yet.

## Intellectual property

RetroAmp is an independent project and is not affiliated with or endorsed by Winamp. The project will only bundle original artwork or third-party assets whose licenses permit redistribution. Users are responsible for ensuring they have the rights to import and use third-party skin packages.

## License

No license has been selected yet. Until one is added, the source is publicly visible but reuse and redistribution are not automatically granted.
