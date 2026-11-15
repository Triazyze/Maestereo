# Maestereo

Maestereo is a local-first Android music player built with Kotlin and Jetpack Compose.

It scans music stored on the device, lets you browse and manage local playlists, and plays audio through Android's normal media routes and controls, including Bluetooth devices.

## Current features

- Local music-library discovery through Android MediaStore
- Fast search across titles, artists, albums, filenames, and folders
- Fuzzy active search that plays the best available match
- User-triggered on-device voice search through Android's `SpeechRecognizer`
- Local playlists
- Playback queue, shuffle, repeat, seeking, background playback, and system media controls

## Requirements

- Android 10 (API 29) or later
- JDK 17
- Android SDK

## Development

On Windows, the included Makefile provides common commands:

```powershell
make test
make apk
```

The debug APK is produced at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Status

Maestereo is an in-progress local music-player MVP. Voice search currently relies on the phone's on-device recognition service when available; it does not include a wake word, continuous listening, or an embedded speech model.
