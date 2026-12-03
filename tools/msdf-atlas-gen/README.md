# Local msdf-atlas-gen executable

The Windows generator is stored at `tools/msdf-atlas-gen/msdf-atlas-gen.exe`.
On Linux, supply a compatible native `msdf-atlas-gen` binary alongside it (or
pass `--generator /path/to/msdf-atlas-gen`).

Use `py -3 tools/regenerate_msdf_fonts.py` or the root Gradle task
`:generateMsdfFonts`; do not run the executable directly for normal generation.
The script handles all five faces, OpenType kerning, packing selection,
lossless PNG compression and verification. See `docs/MSDF_FONT_PIPELINE.md`.
