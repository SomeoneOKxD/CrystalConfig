# MSDF charset files

`text.charset` is used for the main faces:

```text
regular.ttf
medium.ttf
semibold.ttf
```

It generates Basic Latin, Latin-1 Supplement, supported Latin Extended-A and Greek letters, common typography, arrows, currency, fractions, math symbols, and the replacement glyph. The requested code points are supported by all three supplied Google Sans faces.

`symbols.charset` is used only for:

```text
fallback-symbols.ttf
```

It contains a curated selection of monochrome Unicode symbols from Noto Sans Symbols 2: hearts, stars, arrows, shapes, checkmarks, warning symbols, tools, UI controls and pictograms.

`media-brands.charset` is used only for:

```text
media-brands.ttf
```

It is intended for the supplied Simple Icons font. Its Private Use Area code
points correspond to the constants in `MediaBrandIcons.java`; a different
font build or icon font may use different mappings.

The supplied Noto Sans Symbols 2 font does not contain `U+2699` (gear) or `U+2694` (crossed swords); adding those code points to a charset cannot create missing outlines. See `docs/MSDF_FONT_PIPELINE.md` for generation and verification instructions.

Discord, Patreon, GitHub, Twitter/X, and similar icons should go in `media-brands.charset`, not `symbols.charset`. Keep `symbols.charset` for normal Unicode UI symbols only.
