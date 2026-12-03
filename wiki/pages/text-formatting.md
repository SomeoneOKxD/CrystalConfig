---
layout: default
title: Text formatting
description: Minecraft legacy formatting codes, Unicode symbols, and MSDF glyph coverage for CrystalConfig text.
---

# Text formatting

Developer-provided display strings support legacy Minecraft formatting codes. This applies to labels, descriptions, category text, section text, button text, dropdown/list labels, tooltips, and other non-editable UI text.

Editable text inputs intentionally render and store typed formatting codes as plain text.

## Example

```java
@ConfigToggle(
        key = "enabled",
        label = "§aEnabled",
        description = "§7Turns the §bHUD §7on or off."
)
public static final MutableState<Boolean> enabled = new MutableState<>(true);
```

Manual builder:

```java
section.toggle(
        "§aEnabled",
        enabled,
        "§7Turns the §bHUD §7on or off."
);
```

## Unicode and icons

CrystalConfig's custom MSDF renderer supports an expanded set of Latin and Greek characters, typography, currencies, mathematical symbols, arrows, and monochrome UI icons. Symbols are resolved automatically through the bundled font faces; no special font selection is needed for common hearts or SkyBlock-style symbols.

| Category | Examples |
|---|---|
| Hearts | `♡` `♥` `❤` |
| SkyBlock-style symbols | `✦` `✧` `✯` `☠` `❈` `❁` `☣` `☘` `⚡` `❂` |
| Arrows and status indicators | `←` `↑` `→` `↓` `✓` `✔` `⚠` |
| Mathematics and currencies | `∞` `≈` `≠` `≤` `≥` `±` `√` `€` `£` `¥` |
| Other icons | `🛡` `🗡` `🔒` `🏆` `💰` |

Combine Unicode symbols with legacy formatting just like normal text:

```java
String health = "§a69.42M/240M§c❤";

// Inside a MinecraftUiRenderUtils render callback:
draw.text(health, 12, 12);
```

The numbers render in green and the heart in red. Use `draw.text(...)` for formatting-aware text and `draw.plainText(...)` when formatting codes should remain literal. See [Custom screen rendering utils]({{ '/pages/render-utils/' | relative_url }}) for the full rendering API.

Variation selectors are ignored during MSDF layout, so `❤` (`U+2764`) and `❤️` (`U+2764 U+FE0F`) render as the same single heart. Supported icons, including supplementary Unicode characters, use the current text color rather than full-color emoji artwork.

### Coverage and limitations

The bundled atlas is a pre-generated subset, not a complete Unicode font. Unsupported characters use a replacement glyph (normally `U+FFFD`). There is no fallback to Minecraft's vanilla font. For example, the current atlas does not include `⚙` (`U+2699`) or `⚔` (`U+2694`). Full-color emoji, contextual shaping, ligatures, bidirectional layout, and complex-script shaping are not supported.

The dedicated media/brand icons use font-specific Private Use Area code points. Use the constants in `dev.someoneok.crystalconfig.icons.MediaBrandIcons` instead of assuming those code points have the same meaning in another font.

If supported symbols such as `❤` appear as `?` or a replacement glyph, first check that your runtime or shaded mod jar actually contains the updated CrystalConfig assets. See [Checking bundled font assets]({{ '/pages/distribution/' | relative_url }}#checking-bundled-font-assets).

## Colors

| Code | Color |
|---|---|
| `§0` | Black |
| `§1` | Dark blue |
| `§2` | Dark green |
| `§3` | Dark aqua |
| `§4` | Dark red |
| `§5` | Dark purple |
| `§6` | Gold |
| `§7` | Gray |
| `§8` | Dark gray |
| `§9` | Blue |
| `§a` | Green |
| `§b` | Aqua |
| `§c` | Red |
| `§d` | Light purple |
| `§e` | Yellow |
| `§f` | White |

## Styles

| Code | Style |
|---|---|
| `§l` | Bold |
| `§n` | Underline |
| `§m` | Strikethrough |
| `§r` | Reset to theme color and normal style |

## Search behavior

Formatting codes are ignored by config search and filtering, so searching for `enabled` still matches `§aEnabled`.

## Showing the section sign literally

Escape a formatting code with a backslash when you want to display it literally in developer-provided text:

```java
section.info("Formatting", "Use \\§a to show the green color code literally.");
```

## Links to config options

Descriptions on normal options, info rows, and accordions can link to another config option by its key.

Use the target option label automatically:

```java
@ConfigToggle(
        key = "showDetails",
        label = "Show details",
        description = "Requires [[enabled]] to be turned on."
)
```

Or provide custom link text:

```java
description = "Enable [the master switch](config:enabled) first."
```

AutoConfig registers annotation keys automatically. Manual builders assign a key to the previously added entry with `optionKey(...)`:

```java
section.toggle("Enabled", enabled, "Master switch.")
        .optionKey("enabled")
        .slider("Opacity", opacity, 0.0, 1.0, 0.05, "Used while [[enabled]] is active.")
        .optionKey("opacity");
```

A full generated key or a unique final key segment may be used. Clicking a same-page link smoothly scrolls to its option. Clicking a link to another page switches pages and jumps directly to the option. Enclosing accordions open automatically.
