# KODA Roadmap

This roadmap separates planned capabilities from implemented code. Items are checked only when the corresponding functionality and tests exist.

## 1. Foundation and native project

- [x] Initial repository and module layout
- [x] Compose application shell
- [x] JNI/C++ bridge scaffold
- [ ] Complete canonical project model (audio clips, assets, instrument state, mixer routing, automation)
- [ ] Versioned KODA project document
- [ ] Local project save/load and schema migration
- [ ] Native `.koda` package containing project data and referenced assets

## 2. Audio playback foundation

- [ ] Integrate Oboe and open a low-latency audio stream
- [ ] Implement real-time-safe audio callback and transport clock
- [ ] Implement sample voice playback
- [ ] Implement basic drum/sample instrument
- [ ] Implement basic synth fallback
- [ ] Schedule Pattern notes and Playlist Pattern Clips
- [ ] Implement basic instrument channels and Mixer routing
- [ ] Add playback tests on multiple Android devices

## 3. FL Studio Desktop (FLP)

- [ ] Collect and document real FLP test fixtures and supported versions
- [ ] Research FLP structure and implement parser
- [ ] Import tempo, time signature, Patterns, notes, and Playlist arrangement
- [ ] Resolve bundled and external sample references
- [ ] Map supported instruments and provide fallback/reporting for unsupported plugins
- [ ] Play imported FLP projects in KODA
- [ ] Implement FLP serializer/export
- [ ] Validate exported FLP files by reopening them in FL Studio Desktop

## 4. FL Studio Mobile (FLM)

- [ ] Collect and document real FLM test fixtures and supported versions
- [ ] Research FLM structure and implement a dedicated parser
- [ ] Import supported tracks, clips, notes, arrangement, and assets
- [ ] Play supported imported FLM projects in KODA
- [ ] Implement FLM serializer/export
- [ ] Validate exported FLM files by reopening them in FL Studio Mobile

## 5. ZIP and MIDI interchange

- [ ] Implement ZIP project inspector and candidate-project selection
- [ ] Implement safe asset extraction (path traversal, file count, and expanded-size limits)
- [ ] Resolve extracted assets while preserving relative folder structure
- [ ] Build ZIP export with the project file and referenced assets
- [ ] Implement MIDI import
- [ ] Implement MIDI export
- [ ] Test missing assets, multiple project candidates, and malformed archives

## 6. DAW workflow and production features

- [ ] Playlist editing for Pattern Clips, Audio Clips, and Automation Clips
- [ ] Piano Roll editing for the selected instrument within a shared Pattern
- [ ] Multi-instrument Pattern workflow and Instrument Rack
- [ ] Step sequencer
- [ ] Mixer, DSP, instruments, and effects
- [ ] Automation editing and playback
- [ ] Audio recording
- [ ] WAV export

## 7. Reliability and release readiness

- [ ] Compatibility reports for lossy import/export
- [ ] Preserve unsupported source metadata where possible
- [ ] Performance, memory, APK-size, and device compatibility tests
- [ ] Project recovery and corruption handling
- [ ] Validate round-trip behavior with multiple real projects per supported format

## Implementation notes

- FLP and FLM require independent format research, parsers, and serializers.
- ZIP is a container for project files and related assets; it does not replace the format-specific parser.
- KODA's `.koda` package is the native format and should preserve KODA-specific project data.
- Imported projects must be playable for the supported subset; parser success alone is not the completion criterion.
- Export is not complete until the generated file can be reopened and its supported content validated in the target application.
- Unsupported plugins, missing assets, and data that cannot be represented in the target format must be reported rather than silently discarded.
