# Development tools

Run these from the repository root. None of these tools are shipped in the mod.

## Fonts

- `regenerate_msdf_fonts.py`: single font pipeline for generation, OpenType
  kerning, compact metadata, lossless PNG compression and validation.
- `fonts/`: source TTFs, charsets and `requirements.txt` (development only).
- `msdf-atlas-gen/`: native generator called by the Python script.

```powershell
py -3 -m pip install -r tools/fonts/requirements.txt
py -3 tools/regenerate_msdf_fonts.py
py -3 tools/regenerate_msdf_fonts.py --verify-only
```

`--optimize-only` optimizes the existing atlas without the native generator;
`--verify-only` is dependency-free. The root Gradle tasks `generateMsdfFonts`
and `verifyMsdfFonts` invoke the same script. Regular builds use the committed
assets and do not regenerate them. See `docs/MSDF_FONT_PIPELINE.md`.

## Verification

The following checks are intentionally separate: their dependencies and purposes
are different, and existing CI can invoke them independently.

- `verify_release_artifacts.py`: validate binary/source JARs, font inventory,
  byte-for-byte resources, shaded classes and optional JitPack publications.
- `validate_active_stonecutter.py`: check the checked-in Java conditional branches.
- `validate_gradle_task_wiring.py`: check version aggregation and publication wiring.
- `validate_shader_sources.py`: compile/link shaders with `glslangValidator`.
- `test_sdl_input_translation.py`: standalone input compatibility tests with `javac`.
- `config-tester/tools/verify_source.py`: consumer/test-mod source and asset checks.

The source checks do not replace a real Java 25 Gradle build or in-game testing.
