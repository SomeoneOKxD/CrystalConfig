# Source TTF files

Put the raw TTF files for MSDF generation in this folder:

```text
regular.ttf
medium.ttf
semibold.ttf
fallback-symbols.ttf
media-brands.ttf
```

Recommended mapping:

```text
GoogleSans-Regular.ttf        -> regular.ttf
GoogleSans-Medium.ttf         -> medium.ttf
GoogleSans-SemiBold.ttf       -> semibold.ttf
NotoSansSymbols2-Regular.ttf  -> fallback-symbols.ttf
Simple Icons (matching existing code points) -> media-brands.ttf
```

All five TTFs are required for shared atlas generation. The supplied media font uses Simple Icons code points matching `MediaBrandIcons`; other icon fonts may use different mappings. Latin text is covered by the regular, medium, and semibold faces; no separate Latin fallback atlas is generated.

The generated PNG/JSON files are used at runtime. These TTF files are outside all runtime source sets and are not bundled in binary or sources jars.

The generator executable must be placed at project root:

```text
tools/msdf-atlas-gen/msdf-atlas-gen.exe
```

Install the build-only Python dependencies with `py -3 -m pip install -r tools/fonts/requirements.txt`.

Then run the IntelliJ Gradle task:

```text
:generateMsdfFonts
```

Generation writes `msdf/shared.json` and `textures/msdf/shared.png`. Or run `py -3 tools/regenerate_msdf_fonts.py` from the repository root. See `docs/MSDF_FONT_PIPELINE.md` for the standalone ZIP workflow.
