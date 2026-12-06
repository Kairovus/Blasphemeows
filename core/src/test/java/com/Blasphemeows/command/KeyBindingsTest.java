package com.Blasphemeows.command;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class KeyBindingsTest {
    private Application previousApp;
    private Map<String, InMemoryPreferences> prefsStore;

    @BeforeEach
    void setUp() {
        previousApp = Gdx.app;
        prefsStore = new HashMap<String, InMemoryPreferences>();
        Gdx.app = (Application) Proxy.newProxyInstance(
                Application.class.getClassLoader(),
                new Class<?>[]{Application.class},
                (proxy, method, args) -> {
                    if ("getPreferences".equals(method.getName())) {
                        String name = (String) args[0];
                        return prefsStore.computeIfAbsent(name, k -> new InMemoryPreferences());
                    }
                    return null;
                });
        KeyBindings.getInstance().resetDefaults();
    }

    @AfterEach
    void tearDown() {
        KeyBindings.getInstance().resetDefaults();
        Gdx.app = previousApp;
    }

    @Test
    void providesExpectedDefaultKeysForAllElevenActions() {
        KeyBindings kb = KeyBindings.getInstance();
        assertEquals(11, KeyBindings.Action.values().length);
        assertEquals(Input.Keys.A, kb.getKey(KeyBindings.Action.MOVE_LEFT));
        assertEquals(Input.Keys.D, kb.getKey(KeyBindings.Action.MOVE_RIGHT));
        assertEquals(Input.Keys.W, kb.getKey(KeyBindings.Action.JUMP));
        assertEquals(Input.Keys.S, kb.getKey(KeyBindings.Action.DROP_PLATFORM));
        assertEquals(Input.Keys.J, kb.getKey(KeyBindings.Action.LIGHT_ATTACK));
        assertEquals(Input.Keys.K, kb.getKey(KeyBindings.Action.HEAVY_ATTACK));
        assertEquals(Input.Keys.SPACE, kb.getKey(KeyBindings.Action.DODGE_DASH));
        assertEquals(Input.Keys.E, kb.getKey(KeyBindings.Action.HEAL));
        assertEquals(Input.Keys.F, kb.getKey(KeyBindings.Action.INTERACT));
        assertEquals(Input.Keys.U, kb.getKey(KeyBindings.Action.SEISMIC_SLAM));
        assertEquals(Input.Keys.I, kb.getKey(KeyBindings.Action.GLACIAL_ORB));
    }

    @Test
    void persistsAndReloadsUpdatedKeyBindings() {
        KeyBindings kb = KeyBindings.getInstance();
        assertTrue(kb.setKey(KeyBindings.Action.JUMP, Input.Keys.UP));
        assertEquals(Input.Keys.UP, kb.getKey(KeyBindings.Action.JUMP));

        kb.reloadFromPreferences();
        assertEquals(Input.Keys.UP, kb.getKey(KeyBindings.Action.JUMP));
    }

    @Test
    void swapsKeysToPreventDuplicateBindings() {
        KeyBindings kb = KeyBindings.getInstance();
        // JUMP defaults to W, LIGHT_ATTACK defaults to J.
        assertTrue(kb.setKey(KeyBindings.Action.JUMP, Input.Keys.J));
        assertEquals(Input.Keys.J, kb.getKey(KeyBindings.Action.JUMP));
        assertEquals(Input.Keys.W, kb.getKey(KeyBindings.Action.LIGHT_ATTACK));

        Set<Integer> uniqueKeys = new HashSet<Integer>();
        for (KeyBindings.Action action : KeyBindings.Action.values()) {
            assertTrue(uniqueKeys.add(kb.getKey(action)), "Duplicate binding found for " + action);
        }
    }

    @Test
    void rejectsEscapeUnknownAndNegativeKeycodes() {
        KeyBindings kb = KeyBindings.getInstance();
        assertFalse(kb.setKey(KeyBindings.Action.JUMP, Input.Keys.ESCAPE));
        assertFalse(kb.setKey(KeyBindings.Action.JUMP, Input.Keys.UNKNOWN));
        assertFalse(kb.setKey(KeyBindings.Action.JUMP, -5));
        assertEquals(Input.Keys.W, kb.getKey(KeyBindings.Action.JUMP));
    }

    @Test
    void resetDefaultsRestoresOriginalKeys() {
        KeyBindings kb = KeyBindings.getInstance();
        assertTrue(kb.setKey(KeyBindings.Action.INTERACT, Input.Keys.G));
        assertTrue(kb.setKey(KeyBindings.Action.HEAL, Input.Keys.Q));
        kb.resetDefaults();

        assertEquals(Input.Keys.F, kb.getKey(KeyBindings.Action.INTERACT));
        assertEquals(Input.Keys.E, kb.getKey(KeyBindings.Action.HEAL));
    }

    private static class InMemoryPreferences implements Preferences {
        private final Map<String, Object> data = new HashMap<String, Object>();

        @Override public Preferences putBoolean(String key, boolean val) { data.put(key, val); return this; }
        @Override public Preferences putInteger(String key, int val) { data.put(key, val); return this; }
        @Override public Preferences putLong(String key, long val) { data.put(key, val); return this; }
        @Override public Preferences putFloat(String key, float val) { data.put(key, val); return this; }
        @Override public Preferences putString(String key, String val) { data.put(key, val); return this; }
        @Override public Preferences put(Map<String, ?> vals) { data.putAll(vals); return this; }
        @Override public boolean getBoolean(String key) { return getBoolean(key, false); }
        @Override public int getInteger(String key) { return getInteger(key, 0); }
        @Override public long getLong(String key) { return getLong(key, 0L); }
        @Override public float getFloat(String key) { return getFloat(key, 0f); }
        @Override public String getString(String key) { return getString(key, ""); }
        @Override public boolean getBoolean(String key, boolean defValue) {
            Object v = data.get(key);
            return v instanceof Boolean ? (Boolean) v : defValue;
        }
        @Override public int getInteger(String key, int defValue) {
            Object v = data.get(key);
            return v instanceof Number ? ((Number) v).intValue() : defValue;
        }
        @Override public long getLong(String key, long defValue) {
            Object v = data.get(key);
            return v instanceof Number ? ((Number) v).longValue() : defValue;
        }
        @Override public float getFloat(String key, float defValue) {
            Object v = data.get(key);
            return v instanceof Number ? ((Number) v).floatValue() : defValue;
        }
        @Override public String getString(String key, String defValue) {
            Object v = data.get(key);
            return v instanceof String ? (String) v : defValue;
        }
        @Override public Map<String, ?> get() { return new HashMap<String, Object>(data); }
        @Override public boolean contains(String key) { return data.containsKey(key); }
        @Override public void clear() { data.clear(); }
        @Override public void remove(String key) { data.remove(key); }
        @Override public void flush() {}
    }
}
