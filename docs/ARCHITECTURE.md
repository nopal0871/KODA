# KODA Architecture

## Core principles

- KODA's internal project model is the canonical representation used by the UI, audio engine, persistence layer, and format converters.
- Importers and exporters are separate from playback. A file being parseable does not mean its instruments or sound can be reproduced.
- FLP and FLM are distinct formats and must have independent parsers and serializers.
- The core workflow is local and offline. Network access is not required to open, edit, play, or save a local project.
- Unsupported data must be reported. Preserve unknown source data where possible rather than silently discarding it.

## Main modules

- `app`: Android entry point, Compose workspace, Android file picker integration, and user-facing compatibility reports.
- `core:model`: canonical project data, including instruments, Patterns, notes, tracks, and arrangement clips.
- `core:project`: project validation, editing operations, and conversion-facing project rules.
- `core:timeline`: musical time, beat, bar, and tick calculations.
- `core:midi`: MIDI domain model and MIDI import/export support.
- `audio:engine`: audio engine contract and scheduling; native rendering is not implemented yet.
- `storage`: local project persistence and managed asset references.
- `importer:flp`: FL Studio Desktop project parser.
- `importer:flm`: FL Studio Mobile project parser.
- `importer:midi`: MIDI file parser.
- Planned format/export components: FLP serializer, FLM serializer, MIDI writer, ZIP package inspector/builder, and native KODA package reader/writer.

## Project model

A Playlist Pattern Clip references a Pattern rather than owning an isolated set of notes. A Pattern can contain note sequences for multiple instrument channels. Each note identifies its target instrument; the Piano Roll edits the currently selected instrument's notes within the shared Pattern.

The arrangement is expected to support:

- **Pattern Clips** referencing shared Patterns.
- **Audio Clips** referencing locally managed audio assets.
- **Automation Clips** targeting supported project parameters.
- Independent instrument channels with explicit Mixer routing.

The model must grow to represent audio clips, sample/asset references, instrument parameters, mixer channels and routing, automation, and format-specific metadata. These capabilities are design requirements, not claims about the current implementation.

## File access and project packaging

Android file access should use the Storage Access Framework (SAF). The app receives content URIs from the system picker and reads or writes through Android content resolvers; it should not assume that a selected file has a normal filesystem path.

Planned open/import flow:

1. Select a file or ZIP bundle through SAF.
2. Inspect the input and identify its container and project format.
3. If a ZIP contains more than one supported project file (for example, both FLP and FLM), ask which project to import.
4. Parse the selected format using its dedicated importer.
5. Extract and resolve referenced assets into app-managed storage.
6. Convert supported content into the canonical KODA project model.
7. Show missing assets, unsupported plugins, and conversion limitations before or after opening.

Planned save/export flow:

1. Validate the current KODA project.
2. Select the target format.
3. Convert supported project data using the target format's dedicated serializer.
4. Produce a compatibility report for unsupported or lossy data.
5. Write the output through SAF.
6. For ZIP export, include the project file and the required referenced assets while preserving their relative folder structure.

The native `.koda` format is a packaged project intended to contain a KODA project document and its assets. ZIP is also supported as a transport/container workflow for compatible FLP, FLM, or KODA projects and their assets.

ZIP extraction must defend against path traversal (ZIP Slip), excessive file counts, oversized expanded data, and suspicious compression ratios. The original source archive should remain unchanged. Missing samples must be reported rather than silently replaced.

## Audio engine boundary

The Compose UI and project model must not perform real-time audio rendering. The audio engine owns playback scheduling, voices, mixing, and the real-time output callback. The real-time callback must avoid blocking operations, file I/O, and avoidable memory allocation.

The planned first playback milestone is deliberately limited: transport and clock, sample playback, a basic drum/sample channel, a basic synth fallback, Pattern scheduling, and basic channel mixing. Complex effects and third-party plugin compatibility come later.

## Compatibility and data preservation

Import/export is a conversion process, not a promise of perfect round-tripping. FLP and FLM versions may differ, plugin state may be proprietary, and external samples may be unavailable. Preserve unknown chunks or metadata where practical, and produce explicit reports whenever data cannot be represented in the target format.

See [IMPORT_COMPATIBILITY.md](IMPORT_COMPATIBILITY.md) for the compatibility policy and [ROADMAP.md](ROADMAP.md) for implementation order.
