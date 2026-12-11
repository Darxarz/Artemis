package com.limelight.preferences;

import android.content.Context;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.Preference;

import com.limelight.R;
import com.limelight.binding.input.SPenAirActions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class SPenShortcutPreference extends Preference {
    private static final int[] SPECIAL_KEYS = {
            KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_TAB, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_SPACE,
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_MOVE_HOME, KeyEvent.KEYCODE_MOVE_END,
            KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_PAGE_DOWN,
            KeyEvent.KEYCODE_INSERT, KeyEvent.KEYCODE_FORWARD_DEL, KeyEvent.KEYCODE_DEL,
            KeyEvent.KEYCODE_SYSRQ, KeyEvent.KEYCODE_BREAK, KeyEvent.KEYCODE_CAPS_LOCK,
            KeyEvent.KEYCODE_NUM_LOCK, KeyEvent.KEYCODE_SCROLL_LOCK, KeyEvent.KEYCODE_MENU,
            KeyEvent.KEYCODE_CLEAR
    };
    private static final int[] SYMBOL_KEYS = {
            KeyEvent.KEYCODE_MINUS, KeyEvent.KEYCODE_EQUALS, KeyEvent.KEYCODE_LEFT_BRACKET,
            KeyEvent.KEYCODE_RIGHT_BRACKET, KeyEvent.KEYCODE_BACKSLASH, KeyEvent.KEYCODE_SEMICOLON,
            KeyEvent.KEYCODE_APOSTROPHE, KeyEvent.KEYCODE_GRAVE, KeyEvent.KEYCODE_COMMA,
            KeyEvent.KEYCODE_PERIOD, KeyEvent.KEYCODE_SLASH,
            KeyEvent.KEYCODE_NUMPAD_0, KeyEvent.KEYCODE_NUMPAD_1, KeyEvent.KEYCODE_NUMPAD_2,
            KeyEvent.KEYCODE_NUMPAD_3, KeyEvent.KEYCODE_NUMPAD_4, KeyEvent.KEYCODE_NUMPAD_5,
            KeyEvent.KEYCODE_NUMPAD_6, KeyEvent.KEYCODE_NUMPAD_7, KeyEvent.KEYCODE_NUMPAD_8,
            KeyEvent.KEYCODE_NUMPAD_9, KeyEvent.KEYCODE_NUMPAD_ADD, KeyEvent.KEYCODE_NUMPAD_SUBTRACT,
            KeyEvent.KEYCODE_NUMPAD_MULTIPLY, KeyEvent.KEYCODE_NUMPAD_DIVIDE, KeyEvent.KEYCODE_NUMPAD_DOT
    };

    SPenShortcutPreference(Context context, SPenAirActions action) {
        super(context);
        setKey(action.preferenceKey);
        setTitle(action.label);
        setIconSpaceReserved(false);
        setSummaryProvider(preference -> formatShortcut(readKeys()));
    }

    @Override
    protected void onClick() {
        Set<Integer> keys = readKeys();
        View content = LayoutInflater.from(getContext()).inflate(R.layout.spen_shortcut_dialog, null);
        TextView preview = content.findViewById(R.id.spen_shortcut_preview);
        Runnable refreshPreview = () -> preview.setText(formatShortcut(keys));
        refreshPreview.run();

        bindModifier(content.findViewById(R.id.spen_ctrl), KeyEvent.KEYCODE_CTRL_LEFT,
                KeyEvent.KEYCODE_CTRL_RIGHT, keys, refreshPreview);
        bindModifier(content.findViewById(R.id.spen_shift), KeyEvent.KEYCODE_SHIFT_LEFT,
                KeyEvent.KEYCODE_SHIFT_RIGHT, keys, refreshPreview);
        bindModifier(content.findViewById(R.id.spen_alt), KeyEvent.KEYCODE_ALT_LEFT,
                KeyEvent.KEYCODE_ALT_RIGHT, keys, refreshPreview);
        bindModifier(content.findViewById(R.id.spen_win), KeyEvent.KEYCODE_META_LEFT,
                KeyEvent.KEYCODE_META_RIGHT, keys, refreshPreview);

        bindKeyGroup(content.findViewById(R.id.spen_special_keys), R.string.spen_special_keys,
                SPECIAL_KEYS, keys, refreshPreview);
        bindKeyGroup(content.findViewById(R.id.spen_function_keys), R.string.spen_function_keys,
                keyRange(KeyEvent.KEYCODE_F1, KeyEvent.KEYCODE_F12), keys, refreshPreview);
        bindKeyGroup(content.findViewById(R.id.spen_letters_and_numbers), R.string.spen_letters_and_numbers,
                letterAndNumberKeys(), keys, refreshPreview);
        bindKeyGroup(content.findViewById(R.id.spen_symbols_and_numpad), R.string.spen_symbols_and_numpad,
                SYMBOL_KEYS, keys, refreshPreview);

        new AlertDialog.Builder(getContext())
                .setTitle(getTitle())
                .setView(content)
                .setNeutralButton(R.string.searchpreference_clear, (dialog, which) -> saveShortcut(""))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    List<String> tokens = new ArrayList<>();
                    for (int key : keys) {
                        tokens.add(shortcutToken(key));
                    }
                    saveShortcut(TextUtils.join("+", tokens));
                })
                .show();
    }

    private Set<Integer> readKeys() {
        Set<Integer> keys = new LinkedHashSet<>();
        for (String token : getPersistedString("").split("\\+")) {
            int key = SPenAirActions.keyCodeForShortcutToken(token);
            if (key == KeyEvent.KEYCODE_PLUS) {
                // Both Android key codes map to the same Windows equals/plus key.
                key = KeyEvent.KEYCODE_EQUALS;
            }
            if (key != KeyEvent.KEYCODE_UNKNOWN) {
                keys.add(key);
            }
        }
        return keys;
    }

    private void saveShortcut(String shortcut) {
        persistString(shortcut);
        notifyChanged();
    }

    private void bindKeyGroup(View button, int title, int[] options, Set<Integer> keys, Runnable refreshPreview) {
        button.setOnClickListener(view -> {
            Set<Integer> draft = new LinkedHashSet<>(keys);
            CharSequence[] labels = new CharSequence[options.length];
            boolean[] checked = new boolean[options.length];
            for (int i = 0; i < options.length; i++) {
                labels[i] = keyLabel(options[i]);
                checked[i] = keys.contains(options[i]);
            }

            new AlertDialog.Builder(getContext())
                    .setTitle(title)
                    .setMultiChoiceItems(labels, checked, (dialog, index, selected) -> {
                        if (selected) {
                            draft.add(options[index]);
                        } else {
                            draft.remove(options[index]);
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                        keys.clear();
                        keys.addAll(draft);
                        refreshPreview.run();
                    })
                    .show();
        });
    }

    private static void bindModifier(CheckBox button, int left, int right, Set<Integer> keys, Runnable refreshPreview) {
        button.setChecked(keys.contains(left) || keys.contains(right));
        button.setOnCheckedChangeListener((view, checked) -> {
            if (checked) {
                keys.add(left);
            } else {
                keys.remove(left);
                keys.remove(right);
            }
            refreshPreview.run();
        });
    }

    private static int[] letterAndNumberKeys() {
        int[] letters = keyRange(KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_Z);
        int[] digits = keyRange(KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_9);
        int[] keys = Arrays.copyOf(letters, letters.length + digits.length);
        System.arraycopy(digits, 0, keys, letters.length, digits.length);
        return keys;
    }

    private static int[] keyRange(int first, int last) {
        int[] keys = new int[last - first + 1];
        for (int i = 0; i < keys.length; i++) {
            keys[i] = first + i;
        }
        return keys;
    }

    private CharSequence formatShortcut(Set<Integer> keys) {
        List<CharSequence> modifiers = new ArrayList<>();
        List<CharSequence> otherKeys = new ArrayList<>();
        for (int key : keys) {
            (KeyEvent.isModifierKey(key) ? modifiers : otherKeys).add(keyLabel(key));
        }

        modifiers.addAll(otherKeys);
        return modifiers.isEmpty()
                ? getContext().getString(androidx.preference.R.string.not_set)
                : TextUtils.join(" + ", modifiers);
    }

    private static String shortcutToken(int key) {
        return key == KeyEvent.KEYCODE_DEL ? "BACKSPACE" : KeyEvent.keyCodeToString(key).substring("KEYCODE_".length());
    }

    private CharSequence keyLabel(int key) {
        switch (key) {
            case KeyEvent.KEYCODE_CTRL_LEFT: return "Ctrl";
            case KeyEvent.KEYCODE_CTRL_RIGHT: return "Ctrl (R)";
            case KeyEvent.KEYCODE_SHIFT_LEFT: return "Shift";
            case KeyEvent.KEYCODE_SHIFT_RIGHT: return "Shift (R)";
            case KeyEvent.KEYCODE_ALT_LEFT: return "Alt";
            case KeyEvent.KEYCODE_ALT_RIGHT: return "Alt (R)";
            case KeyEvent.KEYCODE_META_LEFT: return "Win";
            case KeyEvent.KEYCODE_META_RIGHT: return "Win (R)";
            case KeyEvent.KEYCODE_ESCAPE: return "Esc";
            case KeyEvent.KEYCODE_TAB: return "Tab";
            case KeyEvent.KEYCODE_ENTER: return "Enter";
            case KeyEvent.KEYCODE_SPACE: return getContext().getString(R.string.spen_space_key);
            case KeyEvent.KEYCODE_DPAD_UP: return "\u2191";
            case KeyEvent.KEYCODE_DPAD_DOWN: return "\u2193";
            case KeyEvent.KEYCODE_DPAD_LEFT: return "\u2190";
            case KeyEvent.KEYCODE_DPAD_RIGHT: return "\u2192";
            case KeyEvent.KEYCODE_MOVE_HOME: return "Home";
            case KeyEvent.KEYCODE_MOVE_END: return "End";
            case KeyEvent.KEYCODE_PAGE_UP: return "Page Up";
            case KeyEvent.KEYCODE_PAGE_DOWN: return "Page Down";
            case KeyEvent.KEYCODE_INSERT: return "Insert";
            case KeyEvent.KEYCODE_FORWARD_DEL: return "Delete";
            case KeyEvent.KEYCODE_DEL: return "Backspace";
            case KeyEvent.KEYCODE_SYSRQ: return "Print Screen";
            case KeyEvent.KEYCODE_BREAK: return "Pause";
            case KeyEvent.KEYCODE_CAPS_LOCK: return "Caps Lock";
            case KeyEvent.KEYCODE_NUM_LOCK: return "Num Lock";
            case KeyEvent.KEYCODE_SCROLL_LOCK: return "Scroll Lock";
            case KeyEvent.KEYCODE_MENU: return "Menu";
            case KeyEvent.KEYCODE_CLEAR: return "Clear";
            case KeyEvent.KEYCODE_MINUS: return "-";
            case KeyEvent.KEYCODE_EQUALS: return "=";
            case KeyEvent.KEYCODE_LEFT_BRACKET: return "[";
            case KeyEvent.KEYCODE_RIGHT_BRACKET: return "]";
            case KeyEvent.KEYCODE_BACKSLASH: return "\\";
            case KeyEvent.KEYCODE_SEMICOLON: return ";";
            case KeyEvent.KEYCODE_APOSTROPHE: return "'";
            case KeyEvent.KEYCODE_GRAVE: return "`";
            case KeyEvent.KEYCODE_COMMA: return ",";
            case KeyEvent.KEYCODE_PERIOD: return ".";
            case KeyEvent.KEYCODE_SLASH: return "/";
            case KeyEvent.KEYCODE_NUMPAD_ADD: return "Num +";
            case KeyEvent.KEYCODE_NUMPAD_SUBTRACT: return "Num -";
            case KeyEvent.KEYCODE_NUMPAD_MULTIPLY: return "Num *";
            case KeyEvent.KEYCODE_NUMPAD_DIVIDE: return "Num /";
            case KeyEvent.KEYCODE_NUMPAD_DOT: return "Num .";
            default:
                if (key >= KeyEvent.KEYCODE_NUMPAD_0 && key <= KeyEvent.KEYCODE_NUMPAD_9) {
                    return "Num " + (key - KeyEvent.KEYCODE_NUMPAD_0);
                }
                return shortcutToken(key);
        }
    }
}
