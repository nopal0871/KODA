# Import and Export Compatibility

## Supported format goals

KODA is intended to support both opening projects from other DAWs and exporting projects for use elsewhere.

| Format | Import/open | Export/save | Purpose |
|---|---|---|---|
| KODA (`.koda`) | Planned | Planned | Native project package; preserves KODA project data and assets |
| FL Studio Desktop (`.flp`) | Planned | Planned | Desktop project interchange |
| FL Studio Mobile (`.flm`) | Planned | Planned | Mobile project interchange |
| MIDI (`.mid`, `.midi`) | Planned | Planned | Interchange of supported musical event data |
| ZIP bundle | Planned | Planned | Container for a project file and related assets |

These are product goals. The current repository does not yet contain working FLP, FLM, MIDI, ZIP, or KODA package import/export implementations.

## Separate FLP and FLM pipelines

FLP and FLM are distinct formats. KODA must not assume that their binary structures, serialization rules, instrument models, or asset references are interchangeable.

Each format needs its own:

- Parser and version/structure detection.
- Mapping from source tracks, patterns, clips, notes, automation, and supported parameters into the KODA project model.
- Asset-reference resolution.
- Serializer for exporting KODA project data back to that format.
- Test fixtures from real projects and validation by reopening exported files in the corresponding FL Studio application.

A successful parse only proves that some structure was read. It does not prove that the project will sound or behave identically.

## ZIP bundles and assets

ZIP is a container, not a project-format parser. A bundle may contain an FLP, FLM, KODA project, and associated sample or asset folders.

Planned behavior:

- Inspect the archive and identify supported project files.
- If multiple candidate projects are present, ask the user which one to open.
- Extract assets into app-managed storage while preserving relative paths where possible.
- Resolve project references against extracted assets.
- Report missing or unsupported assets.
- Leave the original archive unchanged.

Extraction must prevent ZIP Slip/path traversal and enforce limits for expanded size, file count, and suspicious compression ratios. Exported ZIP bundles should include the selected project file and the assets it actually references, not unrelated files.

## KODA native package

The `.koda` format is the canonical KODA project package. It is planned as a container holding a versioned project document plus referenced assets. The package format should support schema/version migration and preserve KODA-specific information that may not exist in FLP, FLM, or MIDI.

## Compatibility levels

Compatibility is evaluated separately for import and export:

1. **Container and structure recognition** — identify the file type, version, and readable structure.
2. **Arrangement and event conversion** — tracks, Patterns, Playlist clips, notes, velocity, timing, and supported automation.
3. **Asset resolution** — locate and retain referenced samples and other supported media.
4. **Instrument and effect mapping** — translate supported parameters and channel routing.
5. **Playback behavior** — reproduce supported timing, arrangement, and sound in KODA.
6. **Export validation** — open the generated file in the target application and compare the supported project content.

A higher level does not imply perfect compatibility for every project or plugin.

## Loss reporting and preservation

- Never silently discard unsupported tracks, clips, notes, automation, or assets.
- Preserve unknown source chunks or metadata where technically possible.
- Report missing samples and unavailable external assets.
- Report unsupported instruments, effects, and plugin state.
- If a target format cannot represent a KODA feature, explain what will be omitted or simplified before export.
- Keep the source project/archive unchanged during import.
- Do not claim that proprietary plugin output can be recreated without the plugin or a rendered audio bounce supplied by the user.

MIDI is intended for supported musical event interchange; it is not a full-fidelity container for audio clips, plugin state, mixer effects, or DAW-specific arrangement features.

## Test strategy

Use multiple real-world fixtures for each format and version. Tests should cover:

- File and version recognition.
- Tempo and time signature.
- Pattern and Playlist arrangement.
- Multi-instrument note data, pitch, duration, and velocity.
- Sample references and missing assets.
- Supported automation and parameter mapping.
- Preservation/reporting of unsupported data.
- Export followed by reopening in the target FL Studio application.
- ZIP archives with nested folders, multiple project candidates, missing assets, and malicious or oversized entries.

Do not treat a file being written successfully as proof that export is valid. Round-trip tests must compare the supported musical and arrangement data after reopening the exported project.
