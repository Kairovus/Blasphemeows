package com.Blasphemeows.command;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import java.util.EnumMap;
import java.util.Map;

/**
 * Persistent keyboard binding configuration for player actions.
 * Supports remapping without duplicate bindings and safe fallback when Gdx.app is null.
 */
public final class KeyBindings {
    private static final String PREFERENCES_NAME = "com.blasphemeows.controls.keybindings";
    private static final KeyBindings INSTANCE = new KeyBindings();

    public enum Action {
        MOVE_LEFT("moveLeft", "Move Left", Input.Keys.A),
        MOVE_RIGHT("moveRight", "Move Right", Input.Keys.D),
        JUMP("jump", "Jump", Input.Keys.W),
        DROP_PLATFORM("dropPlatform", "Drop Platform", Input.Keys.S),
        LIGHT_ATTACK("lightAttack", "Light Attack", Input.Keys.J),
        HEAVY_ATTACK("heavyAttack", "Heavy Attack", Input.Keys.K),
        DODGE_DASH("dodgeDash", "Dash / Dodge", Input.Keys.SPACE),
        HEAL("heal", "Heal Flask", Input.Keys.E),
        INTERACT("interact", "Interact", Input.Keys.F),
        SEISMIC_SLAM("seismicSlam", "Seismic Slam", Input.Keys.U),
        GLACIAL_ORB("glacialOrb", "Glacial Orb", Input.Keys.I);

        private final String prefKey;
        private final String displayName;
        private final int defaultKey;

        Action(String prefKey, String displayName, int defaultKey) {
            this.prefKey = prefKey;
            this.displayName = displayName;
            this.defaultKey = defaultKey;
        }

        public String getPrefKey() {
            return prefKey;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getDefaultKey() {
            return defaultKey;
        }
    }

    private final EnumMap<Action, Integer> bindings = new EnumMap<Action, Integer>(Action.class);
    private boolean loaded = false;

    private KeyBindings() {
        applyDefaults();
    }

    public static KeyBindings getInstance() {
        return INSTANCE;
    }

    private void applyDefaults() {
        for (Action action : Action.values()) {
            bindings.put(action, action.getDefaultKey());
        }
    }

    private void ensureLoaded() {
        if (loaded) {
            return;
        }
        reloadFromPreferences();
    }

    public synchronized void reloadFromPreferences() {
        applyDefaults();
        if (Gdx.app != null) {
            Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
            for (Action action : Action.values()) {
                int saved = prefs.getInteger(action.getPrefKey(), action.getDefaultKey());
                if (isValidBindableKey(saved)) {
                    bindings.put(action, saved);
                }
            }
        }
        loaded = true;
    }

    public synchronized int getKey(Action action) {
        if (action == null) {
            return Input.Keys.UNKNOWN;
        }
        ensureLoaded();
        Integer key = bindings.get(action);
        return key != null ? key : action.getDefaultKey();
    }

    public synchronized String getKeyLabel(Action action) {
        int keycode = getKey(action);
        String name = Input.Keys.toString(keycode);
        return (name != null && !name.isEmpty()) ? name : ("Key " + keycode);
    }

    public boolean isPressed(Action action) {
        if (Gdx.input == null || action == null) {
            return false;
        }
        return Gdx.input.isKeyPressed(getKey(action));
    }

    public boolean isJustPressed(Action action) {
        if (Gdx.input == null || action == null) {
            return false;
        }
        return Gdx.input.isKeyJustPressed(getKey(action));
    }

    public synchronized boolean setKey(Action action, int keycode) {
        if (action == null || !isValidBindableKey(keycode)) {
            return false;
        }
        ensureLoaded();
        int previousKey = getKey(action);
        if (previousKey == keycode) {
            return true;
        }

        // Prevent duplicate bindings by swapping any action that currently holds keycode.
        for (Map.Entry<Action, Integer> entry : bindings.entrySet()) {
            if (entry.getKey() != action && entry.getValue() != null && entry.getValue() == keycode) {
                entry.setValue(previousKey);
                break;
            }
        }
        bindings.put(action, keycode);
        persist();
        return true;
    }

    public synchronized void resetDefaults() {
        applyDefaults();
        loaded = true;
        persist();
    }

    private static boolean isValidBindableKey(int keycode) {
        return keycode >= 0 && keycode != Input.Keys.UNKNOWN && keycode != Input.Keys.ESCAPE;
    }

    private void persist() {
        if (Gdx.app == null) {
            return;
        }
        Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
        for (Action action : Action.values()) {
            prefs.putInteger(action.getPrefKey(), bindings.get(action));
        }
        prefs.flush();
    }
}
