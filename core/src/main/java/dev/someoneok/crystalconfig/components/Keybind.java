package dev.someoneok.crystalconfig.components;

import java.util.Objects;

public final class Keybind {
    public static final int UNBOUND = Integer.MIN_VALUE;

    private final int keyCode;
    private final String displayName;
    private final boolean mouse;

    public Keybind(int keyCode, String displayName) {
        this(keyCode, displayName, false);
    }

    public Keybind(int keyCode, String displayName, boolean mouse) {
        boolean valid = mouse ? KeybindUtils.isMouseButton(keyCode) : KeybindUtils.isKey(keyCode);
        this.keyCode = valid ? keyCode : UNBOUND;
        this.mouse = valid && mouse;
        this.displayName = !valid ? "None" : mouse
                ? KeybindUtils.mouseButtonDisplayName(keyCode)
                : KeybindUtils.keyDisplayName(keyCode, displayName);
    }

    public static Keybind none() {
        return new Keybind(UNBOUND, "None", false);
    }

    public static Keybind glfwKey(int keyCode) {
        boolean mouse = KeybindUtils.isMouseButton(keyCode);
        String displayName = mouse
                ? KeybindUtils.mouseButtonDisplayName(keyCode)
                : KeybindUtils.glfwKeyDisplayName(keyCode);
        return new Keybind(keyCode, displayName, mouse);
    }

    public static Keybind glfwKey(int keyCode, String displayName) {
        boolean mouse = KeybindUtils.isMouseButton(keyCode);
        return new Keybind(keyCode, displayName, mouse);
    }

    public int keyCode() {
        return isNone() ? UNBOUND : keyCode;
    }

    public String displayName() {
        return isNone() ? "None" : displayName;
    }

    public int glfwKey() {
        return isKeyboardKey() ? keyCode : UNBOUND;
    }

    public int glfwMouseButton() {
        return isMouseButton() ? keyCode : UNBOUND;
    }

    public boolean isKeyboardKey() {
        return !mouse && KeybindUtils.isKey(keyCode);
    }

    public boolean isMouseButton() {
        return mouse && KeybindUtils.isMouseButton(keyCode);
    }

    public boolean isNone() {
        return !isKeyboardKey() && !isMouseButton();
    }

    public boolean matchesKey(int key) {
        return isKeyboardKey() && keyCode == key;
    }

    public boolean matchesMouse(int button) {
        return isMouseButton() && keyCode == button;
    }

    public String display() {
        return displayName();
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof Keybind other)) return false;
        return keyCode() == other.keyCode() && isMouseButton() == other.isMouseButton()
                && Objects.equals(displayName(), other.displayName());
    }

    @Override
    public int hashCode() {
        return Objects.hash(keyCode(), displayName(), isMouseButton());
    }

    @Override
    public String toString() {
        return "Keybind[keyCode=" + keyCode() + ", displayName=" + displayName() + ", mouse=" + isMouseButton() + ']';
    }
}
