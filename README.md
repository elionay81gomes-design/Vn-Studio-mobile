# VN Studio Mobile

An original Android music workstation prototype, built from scratch for phones.

> This is an independent DAW project. It is not an official FL Studio port and does not contain Image-Line code or assets.

## First milestone

- Landscape-first dark workstation interface
- Channel Rack with a 16-step pattern grid
- Piano Roll with a 12-note by 16-step grid
- Playlist clip-lane prototype
- Four-channel mixer controls
- Basic real-time synthesized audio engine
- GitHub Actions workflow that builds a debug APK

## Build

The project uses Android Gradle Plugin 9.5.3 with its built-in Kotlin support, Gradle 9.6.0, and JDK 17.

Run:

```bash
gradle :app:assembleDebug
```

The debug APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

A GitHub Actions workflow builds the APK on pushes to `main` and uploads it as an artifact.

## Current status

Early prototype. Project saving/loading, audio recording, sample import, effects, automation, MIDI file import/export, and low-latency native audio are not implemented yet.
