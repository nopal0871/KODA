# KODA

**Native Android Digital Audio Workstation**

KODA is an offline-first Android DAW project. The long-term goal is multitrack production with a native low-latency audio engine and separate FLP, FLM, and MIDI import pipelines.

## Stack
- Kotlin + Jetpack Compose
- C++ native layer (JNI); Oboe integration is planned
- Local project storage
- GitHub Actions builds Android APKs

## Current status
**v0.1.0 — Foundation scaffold.** The current app is only a buildable shell and native bridge. Audio playback, recording, instruments, effects, and project import are not implemented yet.

## Build
GitHub Actions builds the debug APK. No local Android SDK or Gradle installation is required on the developer's phone.

## Architecture
See [ARCHITECTURE.md](docs/ARCHITECTURE.md), [IMPORT_COMPATIBILITY.md](docs/IMPORT_COMPATIBILITY.md), and [ROADMAP.md](docs/ROADMAP.md).
