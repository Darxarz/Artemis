package com.limelight.binding.input;

import android.view.InputDevice;
import android.view.KeyEvent;

import com.limelight.R;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public enum SPenAirActions {
    CLICK(KeyEvent.KEYCODE_BUTTON_1, "spen_click", R.string.spen_click),
    DOUBLE_CLICK(KeyEvent.KEYCODE_BUTTON_2, "spen_double_click", R.string.spen_double_click),
    SWIPE_LEFT(KeyEvent.KEYCODE_BUTTON_3, "spen_swipe_left", R.string.spen_swipe_left),
    SWIPE_RIGHT(KeyEvent.KEYCODE_BUTTON_4, "spen_swipe_right", R.string.spen_swipe_right),
    SWIPE_UP(KeyEvent.KEYCODE_BUTTON_5, "spen_swipe_up", R.string.spen_swipe_up),
    SWIPE_DOWN(KeyEvent.KEYCODE_BUTTON_6, "spen_swipe_down", R.string.spen_swipe_down),
    CIRCLE_CW(KeyEvent.KEYCODE_BUTTON_7, "spen_circle_cw", R.string.spen_circle_cw),
    CIRCLE_CCW(KeyEvent.KEYCODE_BUTTON_8, "spen_circle_ccw", R.string.spen_circle_ccw);

    private final int triggerKey;
    public final String preferenceKey;
    public final int label;

    SPenAirActions(int triggerKey, String preferenceKey, int label) {
        this.triggerKey = triggerKey;
        this.preferenceKey = preferenceKey;
        this.label = label;
    }

    public static SPenAirActions fromKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();
        if (keyCode < KeyEvent.KEYCODE_BUTTON_1 || keyCode > KeyEvent.KEYCODE_BUTTON_8 ||
                event.getScanCode() != 0 || event.isFromSource(InputDevice.SOURCE_GAMEPAD)) {
            return null;
        }
        for (SPenAirActions gesture : values()) {
            if (gesture.triggerKey == keyCode) {
                return gesture;
            }
        }
        return null;
    }

    /** Returns Windows virtual keys, with modifiers first, or null for an invalid shortcut. */
    public static short[] parseShortcut(String shortcut) {
        if (shortcut == null || shortcut.trim().isEmpty()) {
            return new short[0];
        }

        Set<Short> modifiers = new LinkedHashSet<>();
        Set<Short> keys = new LinkedHashSet<>();
        for (String part : shortcut.split("\\+", -1)) {
            int androidKey = keyCodeForShortcutToken(part);
            short key = (short) KeyboardTranslator.translateRawKeyCode(androidKey);
            if (key == 0) {
                return null;
            }
            (KeyEvent.isModifierKey(androidKey) ? modifiers : keys).add(key);
        }

        short[] shortcutKeys = new short[modifiers.size() + keys.size()];
        int index = 0;
        for (short key : modifiers) {
            shortcutKeys[index++] = key;
        }
        for (short key : keys) {
            shortcutKeys[index++] = key;
        }
        return shortcutKeys;
    }

    public static int keyCodeForShortcutToken(String token) {
        String name = token.trim().toUpperCase(Locale.ROOT);
        switch (name) {
            case "CTRL": name = "CTRL_LEFT"; break;
            case "SHIFT": name = "SHIFT_LEFT"; break;
            case "ALT": name = "ALT_LEFT"; break;
            case "WIN": case "META": name = "META_LEFT"; break;
            case "ESC": name = "ESCAPE"; break;
            case "LEFT": case "RIGHT": case "UP": case "DOWN": name = "DPAD_" + name; break;
            case "HOME": name = "MOVE_HOME"; break;
            case "END": name = "MOVE_END"; break;
            case "DEL": case "DELETE": name = "FORWARD_DEL"; break;
            case "BACKSPACE": name = "DEL"; break;
            default: break;
        }
        return KeyEvent.keyCodeFromString("KEYCODE_" + name);
    }
}
