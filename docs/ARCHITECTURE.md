# KODA Architecture

- `app`: Android entry point and Compose UI.
- `core:model`: canonical project and track model.
- `core:project`: project validation and operations.
- `core:timeline`: musical timeline calculations.
- `core:midi`: MIDI domain model.
- `audio:engine`: audio engine contract; native rendering is not implemented yet.
- `importer:flp`, `importer:flm`, `importer:midi`: separate import pipelines.
- `storage`: local project persistence contract.

The UI must not perform real-time audio rendering. The KODA project model is the canonical internal format. Unknown source chunks and unsupported plugin state should be retained where possible.
