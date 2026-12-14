# RetroAmp

A native Android music player inspired by the classic Winamp desktop player. RetroAmp is an independent project and is not affiliated with or endorsed by Winamp.

## Current milestone

The repository currently contains the first playable app foundation:

- Kotlin + Jetpack Compose interface with a retro dark/blue player panel
- Local audio library scan through Android MediaStore
- Track selection and playback using AndroidX Media3 ExoPlayer
- Play, pause, stop, previous and next controls
- Android 8.0 (API 26) and newer

## Planned

- Classic Winamp-inspired main window, equalizer and playlist panels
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

## Permissions

The app requests access to audio files on the device to build the local music library. It does not upload music or library data.

## Project status

Early development. Background playback, equalizer, persistent playlists and full Winamp-style skinning are not implemented yet.

## License

No license has been selected yet. Until one is added, the source is publicly visible but reuse and redistribution are not automatically granted.
