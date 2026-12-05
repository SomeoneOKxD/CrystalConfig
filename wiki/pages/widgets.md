---
layout: default
title: Widgets
description: CrystalConfig widget, annotation, and builder reference.
---

# Widgets

CrystalConfig widgets bind to `State<T>` values. In AutoConfig, fields may be `State<T>`, `MutableState<T>`, or `ConfigValue<T>`. In manual screens, pass the state object directly to `ConfigScreenBuilder` methods.

## State types

| Type | Purpose |
|---|---|
| `State<T>` | Common read/write interface used by widgets. |
| `MutableState<T>` | In-memory value with change listeners. |
| `Binding<T>` | Getter/setter wrapper around an existing config object. |
| `ConfigValue<T>` | State plus path, label, and description metadata. |
| `ConditionalState<T>` | State with hidden/disabled predicates attached. |

Example:

```java
MutableState<Boolean> enabled = new MutableState<>(true);

State<Boolean> existing = Binding.of(
        () -> ExistingConfig.enabled,
        value -> ExistingConfig.enabled = value
);

ConditionalState<Double> scale = ConditionalState
        .mutable(1.0d)
        .disabledWhen(() -> !enabled.get());
```

## Widget map

| Widget | AutoConfig annotation | Manual builder method | State type |
|---|---|---|---|
| Toggle switch | `@ConfigToggle` | `toggle(...)` | `Boolean` |
| Checkbox | `@ConfigCheckbox` | `checkbox(...)` | `Boolean` |
| Slider | `@ConfigSlider` | `slider(...)` | `Number` |
| Slider with value label | `@ConfigSliderLabel` | `sliderLabel(...)` | `Number` |
| Number input | `@ConfigNumber` | `number(...)` | `Number` |
| Text input | `@ConfigText` | `text(...)` | `String` |
| Color picker | `@ConfigColor` | `color(...)` | `ColorRGBA` |
| Keybind selector | `@ConfigKeybind` | `keybind(...)` | `Keybind` |
| Enum dropdown | `@ConfigDropdown` | `dropdown(...)` | enum |
| Searchable enum dropdown | `@ConfigSearchableDropdown` | `searchableDropdown(...)` | enum |
| Grouped dropdown | `@ConfigGroupedDropdown` | `groupedDropdown(...)` | any value from grouped map |
| Searchable grouped dropdown | `@ConfigSearchableGroupedDropdown` | `searchableGroupedDropdown(...)` | any value from grouped map |
| Multi-select enum dropdown | `@ConfigMultiSelectDropdown` | `multiSelectDropdown(...)` | `List<Enum>` |
| Searchable multi-select enum dropdown | `@ConfigSearchableMultiSelectDropdown` | `searchableMultiSelectDropdown(...)` | `List<Enum>` |
| Draggable enum list | `@ConfigDraggableList` | `draggableList(...)` | `List<Enum>` |
| Custom row inside normal option shell | `@ConfigCustom` | `custom(...)` / `customBelow(...)` | custom component |
| Full-width custom option | `@ConfigCustomOption` | `customOption(...)` / `component(...)` | custom component |
| User-created profile selector | `@ConfigProfile` | `profile(...)` | `ProfileConfig` |
| Custom persisted object list | `@ConfigCustomList` | `CustomListOption` through `custom(...)` or `customBelow(...)` | `List<T>` |
| Info row | `@ConfigInfo` | `info(...)` | none |
| Separator | `@ConfigSeparator` | `separator()` | none |
| Labeled separator | `@ConfigLabeledSeparator` | `labeledSeparator(...)` | none |
| Spacer | `@ConfigSpacer` | `spacer(...)` | none |
| Button | `@ConfigButton` | `button(...)` | `Runnable` action |
| Accordion | `@ConfigAccordion` | `accordion(...)` | groups following rows or nested builder body |

## Toggle and checkbox

AutoConfig:

```java
@ConfigToggle(key = "enabled", label = "Enabled", description = "Master switch.")
public static final MutableState<Boolean> enabled = new MutableState<>(true);

@ConfigCheckbox(key = "showDebug", label = "Show debug", description = "Display debug labels.")
public static final MutableState<Boolean> showDebug = new MutableState<>(false);
```

Manual:

```java
section.toggle("Enabled", enabled, "Master switch.")
       .checkbox("Show debug", showDebug, "Display debug labels.");
```

## Sliders and numbers

AutoConfig:

```java
@ConfigSlider(key = "scale", label = "Scale", min = 0.5, max = 2.0, step = 0.05)
public static final MutableState<Double> scale = new MutableState<>(1.0d);

@ConfigNumber(key = "limit", label = "Limit", min = 1, max = 100, step = 1)
public static final MutableState<Integer> limit = new MutableState<>(25);
```

Manual:

```java
section.slider("Scale", scale, 0.5, 2.0, 0.05, "UI scale.")
       .number("Limit", limit, Integer.class, 1, 100, 1, "Maximum entries.");
```

Use the overload with `numberType` when the state is not `Double`.

## Text input and sensitive text

`@ConfigText(regex = "...")` filters input with a full-value regex. Intermediate values are allowed when they can still become valid.

```java
@ConfigText(
        key = "uuid",
        label = "UUID",
        description = "Type or paste a UUID v4.",
        regex = "^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$"
)
public static final MutableState<String> uuid = new MutableState<>("");
```

Sensitive text changes rendering only; the saved value remains unchanged:

```java
@ConfigText(
        key = "token",
        label = "API token",
        sensitivity = ConfigTextSensitivity.VISIBLE_WHILE_EDITING
)
public static final MutableState<String> token = new MutableState<>("");
```

Manual:

```java
section.text("Profile", profileName, "Display profile name.", "[A-Za-z0-9_-]*")
       .password("API token", token, "Hidden secret value.");
```

## Color picker

```java
@ConfigColor(key = "accent", label = "Accent color", description = "Main UI accent.", allowAlpha = true)
public static final MutableState<ColorRGBA> accent = new MutableState<>(ColorRGBA.hex("#8b5cf6"));
```

Manual:

```java
section.color("Accent color", accent, true, "Main UI accent.");
```

`ColorRGBA` has helpers such as `rgb(r, g, b)`, `rgba(r, g, b, a)`, `hex("#RRGGBB")`, `fromArgb(int)`, and `fromRgba(int)`.

## Keybind selector

Mouse buttons are allowed by default. Set `allowMouseButtons = false` when an option must accept keyboard keys only. While listening, Escape clears the keybind unless `disallowNone = true` (in which case it only cancels). Left, middle, and right mouse buttons are assigned only while hovering the keybind button. Side mouse buttons can be assigned anywhere on the screen. Outside the button, left- or right-click cancels listening; middle-click is ignored.

```java
@ConfigKeybind(
    key = "openMenu",
    label = "Open menu",
    description = "Keyboard-only keybind.",
    disallowNone = true,
    allowMouseButtons = false
)
public static final MutableState<Keybind> openMenu = new MutableState<>(Keybind.none());
```

Manual:

```java
section.keybind(
    "Open menu",
    openMenu,
    "Keyboard-only keybind.",
    true,  // disallowNone
    false  // allowMouseButtons
);
```

Direct component configuration is also available:

```java
new KeybindSelector(openMenu)
    .disallowNone(true)
    .allowMouseButtons(false);
```

Mouse bindings are encoded separately from keyboard key codes. Never send `keybind.keyCode()` directly to `glfwGetKey`; use the typed accessors:

```java
Keybind bind = openMenu.get();
if (bind.isKeyboardKey()) {
    boolean pressed = GLFW.glfwGetKey(window, bind.glfwKey()) == GLFW.GLFW_PRESS;
} else if (bind.isMouseButton()) {
    boolean pressed = GLFW.glfwGetMouseButton(window, bind.glfwMouseButton()) == GLFW.GLFW_PRESS;
}
```

For event-driven input, use `bind.matchesKey(key)` or `bind.matchesMouse(button)` with stable GLFW-compatible codes. The null-safe `KeybindUtils.matchesKey(bind, key)` and `KeybindUtils.matchesMouse(bind, button)` helpers are also available. In Minecraft, convert native events with `MinecraftInputCompat.keyboardKey(event.key())` or `MinecraftInputCompat.mouseButton(event.buttonInfo().button())` first; 26.3 uses SDL codes. All stable mouse buttons 0-7 are supported.

`Keybind.UNBOUND` (`Integer.MIN_VALUE`) is distinct from `KeyCodes.UNKNOWN` (`-1`), which can be emitted by the platform for unsupported keys such as Fn. Use `bind.isNone()` rather than comparing to `-1`. Legacy saved `-1` bindings remain unbound. `keyCode()` returns `UNBOUND` for an unbound binding, and `glfwKey()` / `glfwMouseButton()` return `UNBOUND` when the binding is not of the requested type. Never poll a native input API with this sentinel. `MinecraftInputCompat.nativeKeyboardKey()` and `nativeMouseButton()` also return `UNBOUND` when no native mapping exists; check this before polling. On 26.3, use the native mapping for polling rather than passing stable codes directly to SDL.

## Dropdowns

Dropdowns use enum values by default. Override `toString()` for display labels.

```java
enum Mode {
    PERFORMANCE("Performance"), BALANCED("Balanced"), QUALITY("Quality");

    private final String label;

    Mode(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}

@ConfigSearchableDropdown(key = "mode", label = "Mode", description = "Runtime preset.")
public static final MutableState<Mode> mode = new MutableState<>(Mode.BALANCED);
```

Manual:

```java
section.searchableDropdown(
        "Mode",
        mode,
        Arrays.asList(Mode.values()),
        Mode::toString,
        "Runtime preset."
);
```

## Multi-select dropdown and draggable list

```java
enum Module { HUD, ALERTS, OVERLAY }

@ConfigSearchableMultiSelectDropdown(key = "modules", label = "Enabled modules")
public static final MutableState<List<Module>> modules = new MutableState<>(List.of(Module.HUD));

@ConfigDraggableList(key = "moduleOrder", label = "Module order", allowEmpty = false)
public static final MutableState<List<Module>> moduleOrder = new MutableState<>(List.of(Module.HUD, Module.ALERTS));
```

Manual:

```java
section.searchableMultiSelectDropdown(
        "Enabled modules",
        modules,
        Arrays.asList(Module.values()),
        Module::toString,
        "Choose active modules."
);

section.draggableList(
        "Module order",
        moduleOrder,
        Module.class,
        Module::toString,
        false,
        true,
        "Drag to reorder."
);
```

## Info, separators, buttons, and accordions

AutoConfig declaration order controls the row order:

```java
@ConfigInfo(title = "HUD", description = "Options that affect the overlay.")
public static final ConfigMarker hudInfo = ConfigMarker.marker();

@ConfigLabeledSeparator("Display")
public static final ConfigMarker displaySeparator = ConfigMarker.marker();

@ConfigButton(label = "Cache", buttonText = "Clear", description = "Clear cached data.")
public static final Runnable clearCache = MyRuntime::clearCache;
```

Manual:

```java
section.info("HUD", "Options that affect the overlay.")
       .labeledSeparator("Display")
       .button("Cache", "Clear", MyRuntime::clearCache, "Clear cached data.")
       .accordion("Advanced", advanced -> advanced
               .toggle("Debug", debug, "Extra logging."));
```
