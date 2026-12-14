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
- **Skin system:** several original built-in themes, including a silver/blue classic 2000s look inspired by the reference screenshot, plus dark, neon and minimal variants
- Skin picker with live preview and persistent selection
- Import of user-provided compatible skin packs where technically feasible; imported files remain user-managed and are not redistributed by the project
- A documented skin-pack format for community-created themes
- 10-band equalizer, presets, bass boost and virtualizer (device capability dependent)
- Seek bar, elapsed/remaining time, volume and repeat/shuffle modes
- Album art, artist/album/folder library views and playlist management
- Background playback with MediaSession, notification and lock-screen controls
- Audio visualizations, sleep timer, headset and Bluetooth controls
- Import/export playlists and playback history

## Skins and intellectual property

RetroAmp will use original artwork, icons, typography choices and layouts created for this project or assets whose licenses explicitly permit the intended use and redistribution. The classic Winamp-inspired appearance is a design reference; the project will not bundle Winamp's logo, proprietary artwork, or third-party skins without permission or a suitable license.

Users may import their own skin files for personal use. Import support does not grant permission to redistribute those files. Community skins included in releases must have a documented license that permits redistribution, with attribution and notices preserved where required.

The .wsz extension identifies a classic Winamp skin package format; the format itself should not be confused with permission to copy or redistribute the images and other creative assets inside a skin.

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

Early development. Background playback, equalizer, persistent playlists, the skin system and full Winamp-style skinning are not implemented yet.

## License

No license has been selected yet. Until one is added, the source is publicly visible but reuse and redistribution are not automatically granted.
