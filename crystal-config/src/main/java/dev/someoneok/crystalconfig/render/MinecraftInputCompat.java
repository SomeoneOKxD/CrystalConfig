package dev.someoneok.crystalconfig.render;

import com.mojang.blaze3d.platform.InputConstants;
import dev.someoneok.crystalconfig.components.Keybind;
import dev.someoneok.crystalconfig.components.KeybindUtils;
import dev.someoneok.crystalconfig.input.KeyCodes;
import dev.someoneok.crystalconfig.input.Modifiers;
//? if >=26.3 {
/*import java.util.HashMap;
import java.util.Map;
*///?}

public final class MinecraftInputCompat {
    private MinecraftInputCompat() { }

    //? if >=26.3 {
    /*private static final Map<Integer, Integer> NATIVE_TO_KEY = new HashMap<>();
    private static final Map<Integer, Integer> KEY_TO_NATIVE = new HashMap<>();

    private static void register(int nativeKey, int stableKey) {
        if (NATIVE_TO_KEY.putIfAbsent(nativeKey, stableKey) != null
                || KEY_TO_NATIVE.putIfAbsent(stableKey, nativeKey) != null) {
            throw new IllegalStateException("Duplicate SDL-to-keybind mapping: " + nativeKey + " -> " + stableKey);
        }
    }

    static {
        register(InputConstants.KEY_A, KeyCodes.KEY_A);
        register(InputConstants.KEY_B, KeyCodes.KEY_B);
        register(InputConstants.KEY_C, KeyCodes.KEY_C);
        register(InputConstants.KEY_D, KeyCodes.KEY_D);
        register(InputConstants.KEY_E, KeyCodes.KEY_E);
        register(InputConstants.KEY_F, KeyCodes.KEY_F);
        register(InputConstants.KEY_G, KeyCodes.KEY_G);
        register(InputConstants.KEY_H, KeyCodes.KEY_H);
        register(InputConstants.KEY_I, KeyCodes.KEY_I);
        register(InputConstants.KEY_J, KeyCodes.KEY_J);
        register(InputConstants.KEY_K, KeyCodes.KEY_K);
        register(InputConstants.KEY_L, KeyCodes.KEY_L);
        register(InputConstants.KEY_M, KeyCodes.KEY_M);
        register(InputConstants.KEY_N, KeyCodes.KEY_N);
        register(InputConstants.KEY_O, KeyCodes.KEY_O);
        register(InputConstants.KEY_P, KeyCodes.KEY_P);
        register(InputConstants.KEY_Q, KeyCodes.KEY_Q);
        register(InputConstants.KEY_R, KeyCodes.KEY_R);
        register(InputConstants.KEY_S, KeyCodes.KEY_S);
        register(InputConstants.KEY_T, KeyCodes.KEY_T);
        register(InputConstants.KEY_U, KeyCodes.KEY_U);
        register(InputConstants.KEY_V, KeyCodes.KEY_V);
        register(InputConstants.KEY_W, KeyCodes.KEY_W);
        register(InputConstants.KEY_X, KeyCodes.KEY_X);
        register(InputConstants.KEY_Y, KeyCodes.KEY_Y);
        register(InputConstants.KEY_Z, KeyCodes.KEY_Z);
        register(InputConstants.KEY_0, KeyCodes.KEY_0);
        register(InputConstants.KEY_1, KeyCodes.KEY_1);
        register(InputConstants.KEY_2, KeyCodes.KEY_2);
        register(InputConstants.KEY_3, KeyCodes.KEY_3);
        register(InputConstants.KEY_4, KeyCodes.KEY_4);
        register(InputConstants.KEY_5, KeyCodes.KEY_5);
        register(InputConstants.KEY_6, KeyCodes.KEY_6);
        register(InputConstants.KEY_7, KeyCodes.KEY_7);
        register(InputConstants.KEY_8, KeyCodes.KEY_8);
        register(InputConstants.KEY_9, KeyCodes.KEY_9);
        register(InputConstants.KEY_F1, KeyCodes.F1);
        register(InputConstants.KEY_F2, KeyCodes.F2);
        register(InputConstants.KEY_F3, KeyCodes.F3);
        register(InputConstants.KEY_F4, KeyCodes.F4);
        register(InputConstants.KEY_F5, KeyCodes.F5);
        register(InputConstants.KEY_F6, KeyCodes.F6);
        register(InputConstants.KEY_F7, KeyCodes.F7);
        register(InputConstants.KEY_F8, KeyCodes.F8);
        register(InputConstants.KEY_F9, KeyCodes.F9);
        register(InputConstants.KEY_F10, KeyCodes.F10);
        register(InputConstants.KEY_F11, KeyCodes.F11);
        register(InputConstants.KEY_F12, KeyCodes.F12);
        register(InputConstants.KEY_F13, KeyCodes.F13);
        register(InputConstants.KEY_F14, KeyCodes.F14);
        register(InputConstants.KEY_F15, KeyCodes.F15);
        register(InputConstants.KEY_F16, KeyCodes.F16);
        register(InputConstants.KEY_F17, KeyCodes.F17);
        register(InputConstants.KEY_F18, KeyCodes.F18);
        register(InputConstants.KEY_F19, KeyCodes.F19);
        register(InputConstants.KEY_F20, KeyCodes.F20);
        register(InputConstants.KEY_F21, KeyCodes.F21);
        register(InputConstants.KEY_F22, KeyCodes.F22);
        register(InputConstants.KEY_F23, KeyCodes.F23);
        register(InputConstants.KEY_F24, KeyCodes.F24);
        register(InputConstants.KEY_NUMPAD0, KeyCodes.KP_0);
        register(InputConstants.KEY_NUMPAD1, KeyCodes.KP_1);
        register(InputConstants.KEY_NUMPAD2, KeyCodes.KP_2);
        register(InputConstants.KEY_NUMPAD3, KeyCodes.KP_3);
        register(InputConstants.KEY_NUMPAD4, KeyCodes.KP_4);
        register(InputConstants.KEY_NUMPAD5, KeyCodes.KP_5);
        register(InputConstants.KEY_NUMPAD6, KeyCodes.KP_6);
        register(InputConstants.KEY_NUMPAD7, KeyCodes.KP_7);
        register(InputConstants.KEY_NUMPAD8, KeyCodes.KP_8);
        register(InputConstants.KEY_NUMPAD9, KeyCodes.KP_9);
        register(InputConstants.KEY_SPACE, KeyCodes.SPACE);
        register(InputConstants.KEY_APOSTROPHE, KeyCodes.APOSTROPHE);
        register(InputConstants.KEY_COMMA, KeyCodes.COMMA);
        register(InputConstants.KEY_MINUS, KeyCodes.MINUS);
        register(InputConstants.KEY_PERIOD, KeyCodes.PERIOD);
        register(InputConstants.KEY_SLASH, KeyCodes.SLASH);
        register(InputConstants.KEY_SEMICOLON, KeyCodes.SEMICOLON);
        register(InputConstants.KEY_EQUALS, KeyCodes.EQUAL);
        register(InputConstants.KEY_LBRACKET, KeyCodes.LEFT_BRACKET);
        register(InputConstants.KEY_BACKSLASH, KeyCodes.BACKSLASH);
        register(InputConstants.KEY_RBRACKET, KeyCodes.RIGHT_BRACKET);
        register(InputConstants.KEY_GRAVE, KeyCodes.GRAVE_ACCENT);
        register(InputConstants.KEY_ESCAPE, KeyCodes.ESCAPE);
        register(InputConstants.KEY_RETURN, KeyCodes.ENTER);
        register(InputConstants.KEY_TAB, KeyCodes.TAB);
        register(InputConstants.KEY_BACKSPACE, KeyCodes.BACKSPACE);
        register(InputConstants.KEY_INSERT, KeyCodes.INSERT);
        register(InputConstants.KEY_DELETE, KeyCodes.DELETE);
        register(InputConstants.KEY_RIGHT, KeyCodes.RIGHT);
        register(InputConstants.KEY_LEFT, KeyCodes.LEFT);
        register(InputConstants.KEY_DOWN, KeyCodes.DOWN);
        register(InputConstants.KEY_UP, KeyCodes.UP);
        register(InputConstants.KEY_PAGEUP, KeyCodes.PAGE_UP);
        register(InputConstants.KEY_PAGEDOWN, KeyCodes.PAGE_DOWN);
        register(InputConstants.KEY_HOME, KeyCodes.HOME);
        register(InputConstants.KEY_END, KeyCodes.END);
        register(InputConstants.KEY_CAPSLOCK, KeyCodes.CAPS_LOCK);
        register(InputConstants.KEY_SCROLLLOCK, KeyCodes.SCROLL_LOCK);
        register(InputConstants.KEY_NUMLOCK, KeyCodes.NUM_LOCK);
        register(InputConstants.KEY_PRINTSCREEN, KeyCodes.PRINT_SCREEN);
        register(InputConstants.KEY_PAUSE, KeyCodes.PAUSE);
        register(84, KeyCodes.KP_DIVIDE);
        register(InputConstants.KEY_MULTIPLY, KeyCodes.KP_MULTIPLY);
        register(86, KeyCodes.KP_SUBTRACT);
        register(99, KeyCodes.KP_DECIMAL);
        register(InputConstants.KEY_NUMPADENTER, KeyCodes.KP_ENTER);
        register(InputConstants.KEY_NUMPADEQUALS, KeyCodes.KP_EQUAL);
        register(InputConstants.KEY_LSHIFT, KeyCodes.LEFT_SHIFT);
        register(InputConstants.KEY_LCONTROL, KeyCodes.LEFT_CONTROL);
        register(InputConstants.KEY_LALT, KeyCodes.LEFT_ALT);
        register(InputConstants.KEY_LGUI, KeyCodes.LEFT_SUPER);
        register(InputConstants.KEY_RSHIFT, KeyCodes.RIGHT_SHIFT);
        register(InputConstants.KEY_RCONTROL, KeyCodes.RIGHT_CONTROL);
        register(InputConstants.KEY_RALT, KeyCodes.RIGHT_ALT);
        register(InputConstants.KEY_RGUI, KeyCodes.RIGHT_SUPER);
        register(InputConstants.KEY_ADD, KeyCodes.KP_ADD);
    }
    *///?}

    public static int keyboardKey(int nativePhysicalKey) {
        //? if >=26.3 {
        /*return NATIVE_TO_KEY.getOrDefault(nativePhysicalKey, KeyCodes.UNKNOWN);
        *///?} else {
        return KeybindUtils.isKey(nativePhysicalKey) ? nativePhysicalKey : KeyCodes.UNKNOWN;
        //?}
    }

    /** Native keyboard code, or Keybind.UNBOUND if there is no corresponding native key. */
    public static int nativeKeyboardKey(int stableKey) {
        //? if >=26.3 {
        /*return KEY_TO_NATIVE.getOrDefault(stableKey, Keybind.UNBOUND);
        *///?} else {
        return KeybindUtils.isKey(stableKey) ? stableKey : Keybind.UNBOUND;
        //?}
    }

    public static int textShortcutKey(int nativePhysicalKey, int nativeVirtualKey) {
        //? if >=26.3 {
        /*if (nativeVirtualKey >= 'a' && nativeVirtualKey <= 'z') {
            return KeyCodes.KEY_A + nativeVirtualKey - 'a';
        }
        if (nativeVirtualKey >= 'A' && nativeVirtualKey <= 'Z') {
            return KeyCodes.KEY_A + nativeVirtualKey - 'A';
        }
        *///?}
        return keyboardKey(nativePhysicalKey);
    }

    public static int mouseButton(int nativeButton) {
        //? if >=26.3 {
        /*return switch (nativeButton) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 0;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
            case InputConstants.MOUSE_BUTTON_4 -> 3;
            case InputConstants.MOUSE_BUTTON_5 -> 4;
            case InputConstants.MOUSE_BUTTON_6 -> 5;
            case InputConstants.MOUSE_BUTTON_7 -> 6;
            case InputConstants.MOUSE_BUTTON_8 -> 7;
            default -> -1;
        };
        *///?} else {
        return KeybindUtils.isMouseButton(nativeButton) ? nativeButton : -1;
        //?}
    }

    /** Native mouse button, or Keybind.UNBOUND if there is no corresponding native button. */
    public static int nativeMouseButton(int stableButton) {
        //? if >=26.3 {
        /*return switch (stableButton) {
            case 0 -> InputConstants.MOUSE_BUTTON_LEFT;
            case 1 -> InputConstants.MOUSE_BUTTON_RIGHT;
            case 2 -> InputConstants.MOUSE_BUTTON_MIDDLE;
            case 3 -> InputConstants.MOUSE_BUTTON_4;
            case 4 -> InputConstants.MOUSE_BUTTON_5;
            case 5 -> InputConstants.MOUSE_BUTTON_6;
            case 6 -> InputConstants.MOUSE_BUTTON_7;
            case 7 -> InputConstants.MOUSE_BUTTON_8;
            default -> Keybind.UNBOUND;
        };
        *///?} else {
        return KeybindUtils.isMouseButton(stableButton) ? stableButton : Keybind.UNBOUND;
        //?}
    }

    public static int modifiers(int nativeModifiers) {
        //? if >=26.3 {
        /*int result = 0;
        if ((nativeModifiers & InputConstants.MOD_SHIFT) != 0) result |= Modifiers.SHIFT;
        if ((nativeModifiers & InputConstants.MOD_CONTROL) != 0) result |= Modifiers.CTRL;
        if ((nativeModifiers & InputConstants.MOD_ALT) != 0) result |= Modifiers.ALT;
        if ((nativeModifiers & InputConstants.MOD_SUPER) != 0) result |= Modifiers.SUPER;
        if ((nativeModifiers & InputConstants.MOD_CAPS_LOCK) != 0) result |= Modifiers.CAPS_LOCK;
        if ((nativeModifiers & InputConstants.MOD_NUM_LOCK) != 0) result |= Modifiers.NUM_LOCK;
        return result;
        *///?} else {
        return nativeModifiers;
        //?}
    }
}
