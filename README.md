# KODA

**Native Android Digital Audio Workstation**

KODA is an offline-first, native Android DAW designed for multitrack music production. Its project model is the canonical internal representation, with separate import and export pipelines for FL Studio Desktop (FLP), FL Studio Mobile (FLM), MIDI, ZIP project bundles, and KODA's native project format.

## Product direction

- Native Android workspace inspired by a traditional DAW workflow.
- Playlist arrangement with Pattern Clips, Audio Clips, and Automation Clips.
- One Pattern can contain note data for multiple instruments; the Piano Roll edits the selected instrument within that Pattern.
- Instrument channels route independently to the Mixer.
- Local project and asset storage; no server is required for core workflows.
- Import and export should report compatibility losses instead of silently dropping unsupported content.

## Technology

- Kotlin + Jetpack Compose for the Android application and UI.
- C++ through JNI for the audio engine; Oboe integration is planned.
- Local storage using Android's Storage Access Framework (SAF) and app-managed project assets.
- GitHub Actions builds Android APKs.

## Current status

**v0.1.0 — Foundation scaffold.** The repository contains the initial app shell, project-domain foundations, and a minimal JNI/C++ bridge. The DAW is not yet a functional audio workstation: playback, recording, instruments, effects, real project persistence, and FLP/FLM/MIDI/ZIP import or export are not implemented.

## Project and file formats

Planned file workflows:

- **Open/import:** `.koda`, `.flp`, `.flm`, `.mid` / `.midi`, and supported ZIP bundles.
- **Save/export:** `.koda`, `.flp`, `.flm`, `.mid` / `.midi`, and ZIP project bundles.
- FLP and FLM use separate parsers and serializers; they are not treated as interchangeable formats.
- ZIP is a container for a project file and its related assets, not a replacement for the FLP or FLM parser.
- `.koda` is the native project package and is intended to preserve KODA-specific data and referenced assets.

Compatibility depends on the source format/version, available samples, and supported instruments or plugins. See [IMPORT_COMPATIBILITY.md](docs/IMPORT_COMPATIBILITY.md).

## Build

GitHub Actions builds the debug APK. The intended developer workflow does not require installing the Android SDK or Gradle on the developer's phone.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Import and export compatibility](docs/IMPORT_COMPATIBILITY.md)
- [Roadmap](docs/ROADMAP.md)
