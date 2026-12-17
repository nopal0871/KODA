# Import Compatibility

FLP and FLM are distinct formats and require separate parsers.

Compatibility is measured in levels:
1. Structure recognition.
2. Track, clip, note, and automation extraction.
3. Sample and asset resolution.
4. Instrument and effect parameter mapping.
5. Playback equivalence.

Successful parsing does not guarantee identical sound. Unsupported plugin state and unknown serialized chunks should be preserved where possible. Missing assets and unsupported plugins must be reported, not silently discarded. KODA cannot recreate proprietary plugin output without the plugin or a rendered audio bounce supplied by the user.
