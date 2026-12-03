# CrystalConfig MSDF font pipeline

CrystalConfig keeps its custom `MsdfTextRenderer`. Font replacement is handled at build/dev time by generating MSDF PNG/JSON atlases from raw TTF files.

## Required local tool

Place the Windows executable here:

```text
tools/msdf-atlas-gen/msdf-atlas-gen.exe
```

The generator must support multiple fonts (`-and`, `-fontname`), as the supplied
msdf-atlas-gen 1.3.1 does. Install Python 3 and the generation-only dependencies:

```powershell
py -3 -m pip install -r tools/fonts/requirements.txt
```

On Linux, use a compatible native generator named `msdf-atlas-gen` in the same
folder and run `python3 -m pip install -r tools/fonts/requirements.txt`. Gradle uses `python` on Windows and
`python3` elsewhere; override it with `-PmsdfPython=/path/to/python` if needed.

## Source fonts

Place raw TTF files here:

```text
tools/fonts/source/regular.ttf
tools/fonts/source/medium.ttf
tools/fonts/source/semibold.ttf
tools/fonts/source/fallback-symbols.ttf
tools/fonts/source/media-brands.ttf
```

Recommended mapping:

```text
GoogleSans-Regular.ttf              -> regular.ttf
GoogleSans-Medium.ttf               -> medium.ttf
GoogleSans-SemiBold.ttf             -> semibold.ttf
NotoSansSymbols2-Regular.ttf        -> fallback-symbols.ttf
Simple Icons (matching existing code points) -> media-brands.ttf
```

`media-brands.ttf` is the dedicated social/media icon font. The supplied source is Simple Icons; its code points match the built-in icon constants. Do not put brand icons into the normal text or fallback-symbols font.

## Generate the shared atlas

The recommended command from the repository root is:

```powershell
py -3 tools/regenerate_msdf_fonts.py
```

Or use the root IntelliJ Gradle task (no per-version or per-face aliases):

```text
:generateMsdfFonts
```

This produces one PNG and one JSON containing five logical font faces:

```text
crystal-config/src/main/resources/assets/crystalconfig/msdf/shared.json
crystal-config/src/main/resources/assets/crystalconfig/textures/msdf/shared.png
```

All five TTFs are required. Generation compares power-of-two rectangular
(`-potr`) and tightly packed square (`-square4`) layouts, losslessly optimizes
both PNGs, and selects the smallest estimated DEFLATE-compressed JAR payload
(texture area breaks ties). For faster development, pass `--packing potr` or
`--packing square4` to generate just one layout. Run generation once for all
Minecraft versions. `:verifyMsdfFonts` checks the committed result.

The standalone script also accepts the supplied source ZIP directly:

```powershell
py -3 tools/regenerate_msdf_fonts.py --source-zip "C:\path\to\source.zip"
py -3 tools/regenerate_msdf_fonts.py --verify-only
```

Omit `--source-zip` to use the standard source folder, or pass `--source-dir`.
The script validates the named variants, exact glyph coverage, bounds, PNG
chunk CRCs, dimensions and kerning pairs before replacing either shared asset.
The legacy per-face assets are no longer generated or shipped. Keep the two
shared assets together and do not generate while Gradle is copying resources.

To optimize an existing shared atlas without repacking or source fonts:

```powershell
py -3 tools/regenerate_msdf_fonts.py --optimize-only
```

This mode preserves atlas coordinates, decoded RGBA pixels and all nonzero
kerning adjustments. It requires Pillow and Zopfli, but not FontTools or the
native executable. The `--verify-only` mode uses only Python's standard library
and reports the estimated compressed atlas payload. Ordinary builds and JitPack
use the committed generated assets; they need no Python packages or generator.

## Charset files

The charset files are already in the exact `msdf-atlas-gen -charset` syntax:

```text
tools/fonts/charset/text.charset
tools/fonts/charset/symbols.charset
tools/fonts/charset/media-brands.charset
```

Do not write comments or `U+XXXX` lines in these files. `msdf-atlas-gen` rejects that. Use only entries like:

```text
[0x0020, 0x007E]
0xFFFD
```

## Unicode text and UI symbol glyphs

`text.charset` includes Basic Latin, Latin-1, the supported Latin Extended-A
and Greek letters, common typography, arrows, numeric and math symbols, and
currencies. `symbols.charset` contains the monochrome fallback icons from
Noto Sans Symbols 2, including hearts (`U+2661`, `U+2665`, `U+2763`–`U+2765`),
stars, weather, shapes, controls, tools, locks, trophies and other UI symbols.

The selected charsets contain only code points present in the supplied Google
Sans and Noto Sans Symbols 2 fonts. The current Noto Sans Symbols 2 font does
not contain the settings gear `U+2699`, crossed swords `U+2694`, or colored
heart emoji. For those, use an additional outline font with the desired glyphs
(e.g. Noto Sans Symbols, not Symbols 2, for the gear and swords), then add its
atlas to the runtime fallback chain. The existing renderer treats variation
selectors as zero-width modifiers, so `U+2764 U+FE0F` draws a single,
text-colored heart; it does not support full-color emoji or complex shaping.

After changing any charset, regenerate the shared atlas. All faces are packed
again, so always keep the new PNG and JSON together.

Generation preserves the 24 px/em, symmetric 2 px distance-range contract. Do
not change the distance range without updating the MSDF shader. FontTools extracts
pair advance adjustments from the default OpenType GPOS kerning features (or the
legacy kern table when no GPOS kerning feature applies). These are stored in em
units for each logical face. Generated `kerningGroups` records use
`[advance, [left code points], [right code points]]`: each left/right combination
gets the same exact adjustment. The runtime expands them into primitive maps on
resource load; no grouping or rounding occurs in the render loop. Contextual
positioning, mark attachment, ligatures,
bidi and complex-script shaping are not implemented; no native font library is
needed at runtime.

## Media / brand icon glyphs

The brand icon atlas is generated from:

```text
tools/fonts/charset/media-brands.charset
```

Use this source font name:

```text
tools/fonts/source/media-brands.ttf
```

The supplied source is Simple Icons. Its Private Use Area mappings must match the built-in Java constants in:

```text
dev.someoneok.crystalconfig.icons.MediaBrandIcons
```

Example usage from rendering code:

```java
context.text(
        MediaBrandIcons.DISCORD,
        x,
        y,
        13.0f,
        MediaBrandIcons.FONT_FACE,
        theme.palette().text(),
        z
);
```

The current code points are defined in `MediaBrandIcons.java` and
`media-brands.charset`. They include Discord, GitHub, Modrinth, CurseForge,
Reddit, X/Twitter, YouTube, Twitch, Patreon, Ko-fi, and other creator/payment
platforms. These are font-specific Private Use Area mappings, not universal
Unicode icon assignments. Do not switch to Font Awesome or a different
Simple Icons font build without checking the code point mappings.

## Runtime fallback chain

`MsdfTextRenderer` loads the five named variants from `shared.json` and uses
`shared.png` for all of them. Every drawable line submits one run per pass.
The legacy per-face fallback is removed; a missing or invalid shared atlas fails
with a descriptive error. Resource packs replacing a shared atlas must supply
both files in the same pack. Older *shared* JSON using the `kerning` pair array
is still readable, but new generated assets use compact `kerningGroups`.

When a glyph is missing from the selected face, the renderer checks:

1. selected/preferred face
2. regular
3. medium
4. semibold
5. media-brands, if present
6. fallback-symbols
7. replacement glyph (`U+FFFD` from the preferred or regular face, with a fallback if unavailable)

No Minecraft text rendering fallback is used.

## Layout and resource reloads

The renderer builds a resolved lookup for each selectable face, with direct ASCII
lookup and a primitive Unicode map. Measurement and rendering share immutable
em-space layouts with precomputed texture runs and bounds. Kerning is applied only
between glyphs from the same logical face, even when their texture is shared.
Foreground and shadow reuse the same geometry. The LRU layout cache is bounded
by 512 entries and 32,768 UTF-16 code units; strings longer than 256 code units
are not retained. The shared atlas lets mixed-face text use one texture run per
pass. Resource reload completion invalidates layouts, glyph tables, texture setups
and recorded UI frames; font metadata is rebuilt lazily on the render thread.

## Production jar

The raw TTFs, charsets, generator and Python packages are development-only inputs
under `tools/`. The binary JAR includes exactly `shared.png` and `shared.json` as
font assets; the sources JAR omits generated atlas data as well as TTFs and
charsets. The release verifier checks the inventory and exact asset bytes, and
reports their compressed size. No lossy compression, lower resolution, changed
distance range, or removed glyphs are used.
