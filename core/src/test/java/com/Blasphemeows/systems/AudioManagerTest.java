package com.Blasphemeows.systems;

import static org.junit.jupiter.api.Assertions.*;

import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.enemy.boss.FallenAbbotBoss;
import com.Blasphemeows.enemy.boss.RootwardenBoss;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AudioManagerTest {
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
        AudioManager.getInstance().dispose();
        AudioManager.getInstance().resetDefaults();
    }

    @AfterEach
    void tearDown() {
        AudioManager.getInstance().setMusicDucked(false);
        AudioManager.getInstance().resetDefaults();
        AudioManager.getInstance().dispose();
        Gdx.app = previousApp;
    }

    @Test
    void providesExpectedDefaultSettings() {
        AudioManager am = AudioManager.getInstance();
        assertEquals(AudioManager.DEFAULT_MASTER_VOLUME, am.getMasterVolume(), 0.0001f);
        assertEquals(AudioManager.DEFAULT_MUSIC_VOLUME, am.getMusicVolume(), 0.0001f);
        assertEquals(AudioManager.DEFAULT_SFX_VOLUME, am.getSfxVolume(), 0.0001f);
        assertFalse(am.isMusicMuted());
        assertFalse(am.isSfxMuted());
        assertFalse(am.isMusicDucked());
    }

    @Test
    void clampsVolumesAndComputesEffectiveVolumesWithMuteAndDucking() {
        AudioManager am = AudioManager.getInstance();
        am.setMasterVolume(1.8f);
        am.setMusicVolume(-0.5f);
        am.setSfxVolume(Float.NaN);

        assertEquals(1.0f, am.getMasterVolume(), 0.0001f);
        assertEquals(0.0f, am.getMusicVolume(), 0.0001f);
        assertEquals(0.0f, am.getSfxVolume(), 0.0001f);

        am.setMasterVolume(0.8f);
        am.setMusicVolume(0.5f);
        am.setSfxVolume(0.5f);
        assertEquals(0.4f, am.getEffectiveMusicVolume(), 0.0001f);
        assertEquals(0.4f, am.getEffectiveSfxVolume(), 0.0001f);

        am.setMusicDucked(true);
        assertEquals(0.14f, am.getEffectiveMusicVolume(), 0.0001f);

        am.setMusicMuted(true);
        am.setSfxMuted(true);
        assertEquals(0.0f, am.getEffectiveMusicVolume(), 0.0001f);
        assertEquals(0.0f, am.getEffectiveSfxVolume(), 0.0001f);
    }

    @Test
    void persistsSettingsAcrossReloadAndResetsDefaults() {
        AudioManager am = AudioManager.getInstance();
        am.setMasterVolume(0.6f);
        am.setMusicVolume(0.4f);
        am.setSfxVolume(0.9f);
        am.setMusicMuted(true);
        am.setSfxMuted(true);

        am.reloadFromPreferences();
        assertEquals(0.6f, am.getMasterVolume(), 0.0001f);
        assertEquals(0.4f, am.getMusicVolume(), 0.0001f);
        assertEquals(0.9f, am.getSfxVolume(), 0.0001f);
        assertTrue(am.isMusicMuted());
        assertTrue(am.isSfxMuted());

        am.resetDefaults();
        assertEquals(AudioManager.DEFAULT_MASTER_VOLUME, am.getMasterVolume(), 0.0001f);
        assertEquals(AudioManager.DEFAULT_MUSIC_VOLUME, am.getMusicVolume(), 0.0001f);
        assertEquals(AudioManager.DEFAULT_SFX_VOLUME, am.getSfxVolume(), 0.0001f);
        assertFalse(am.isMusicMuted());
        assertFalse(am.isSfxMuted());
    }

    @Test
    void headlessPlaybackAndLifecycleAreNullSafe() {
        AudioManager am = AudioManager.getInstance();
        assertDoesNotThrow(am::init);
        assertTrue(am.isInitialized());

        assertDoesNotThrow(() -> am.playMusic(AudioManager.MusicTrack.MAIN_MENU));
        assertEquals(AudioManager.MusicTrack.MAIN_MENU, am.getCurrentMusicTrack());

        assertDoesNotThrow(() -> am.playRegionMusic(GameManager.Region.FORGOTTEN_TEMPLE));
        assertEquals(AudioManager.MusicTrack.REGION_FORGOTTEN_TEMPLE, am.getCurrentMusicTrack());

        FallenAbbotBoss abbot = new FallenAbbotBoss(800f, 80f);
        assertDoesNotThrow(() -> am.playBossMusic(abbot, GameManager.Region.FORGOTTEN_TEMPLE));
        assertEquals(AudioManager.MusicTrack.BOSS_FALLEN_ABBOT, am.getCurrentMusicTrack());

        for (AudioManager.SoundEffect sfx : AudioManager.SoundEffect.values()) {
            assertDoesNotThrow(() -> am.playSfx(sfx));
        }

        assertDoesNotThrow(am::pauseMusic);
        assertDoesNotThrow(am::resumeMusic);
        assertDoesNotThrow(am::stopMusic);
        assertNull(am.getCurrentMusicTrack());
        assertDoesNotThrow(am::dispose);
        assertFalse(am.isInitialized());
    }

    @Test
    void allAudioEnumPathsAreValidMp3sWithAcyclicFallbacks() {
        for (AudioManager.MusicTrack track : AudioManager.MusicTrack.values()) {
            assertTrue(track.getPath().startsWith("audio/bgm/"), "Invalid BGM path: " + track.getPath());
            assertTrue(track.getPath().endsWith(".mp3"), "BGM path must end with .mp3: " + track.getPath());
            Set<AudioManager.MusicTrack> seen = EnumSet.noneOf(AudioManager.MusicTrack.class);
            AudioManager.MusicTrack cursor = track;
            while (cursor != null) {
                assertTrue(seen.add(cursor), "Cycle detected in MusicTrack fallback for " + track);
                cursor = cursor.getFallback();
            }
        }

        for (AudioManager.SoundEffect sfx : AudioManager.SoundEffect.values()) {
            assertTrue(sfx.getPath().startsWith("audio/sfx/"), "Invalid SFX path: " + sfx.getPath());
            assertTrue(sfx.getPath().endsWith(".mp3"), "SFX path must end with .mp3: " + sfx.getPath());
            Set<AudioManager.SoundEffect> seen = EnumSet.noneOf(AudioManager.SoundEffect.class);
            AudioManager.SoundEffect cursor = sfx;
            while (cursor != null) {
                assertTrue(seen.add(cursor), "Cycle detected in SoundEffect fallback for " + sfx);
                cursor = cursor.getFallback();
            }
        }
    }

    @Test
    void mapsAllRegionsAndBossesToExpectedMusicTracks() {
        AudioManager am = AudioManager.getInstance();
        assertEquals(AudioManager.MusicTrack.REGION_TUTORIAL_HUB, AudioManager.MusicTrack.MAIN_MENU.getFallback());
        assertEquals(AudioManager.MusicTrack.REGION_TUTORIAL_HUB, am.getMusicTrackForRegion(GameManager.Region.TUTORIAL_HUB));
        assertEquals(AudioManager.MusicTrack.REGION_FORGOTTEN_TEMPLE, am.getMusicTrackForRegion(GameManager.Region.FORGOTTEN_TEMPLE));
        assertEquals(AudioManager.MusicTrack.REGION_ASHEN_FOUNDRY, am.getMusicTrackForRegion(GameManager.Region.ASHEN_FOUNDRY));
        assertEquals(AudioManager.MusicTrack.REGION_OVERGROWN_SPIRE, am.getMusicTrackForRegion(GameManager.Region.OVERGROWN_SPIRE));
        assertEquals(AudioManager.MusicTrack.REGION_HOLLOW_ALTARS, am.getMusicTrackForRegion(GameManager.Region.HOLLOW_ALTARS));

        FallenAbbotBoss abbot = new FallenAbbotBoss(800f, 80f);
        RootwardenBoss rootwarden = new RootwardenBoss(800f, 80f);
        assertEquals(AudioManager.MusicTrack.BOSS_FALLEN_ABBOT, am.getMusicTrackForBoss(abbot, GameManager.Region.FORGOTTEN_TEMPLE));
        assertEquals(AudioManager.MusicTrack.BOSS_ROOTWARDEN, am.getMusicTrackForBoss(rootwarden, GameManager.Region.OVERGROWN_SPIRE));
        assertEquals(AudioManager.MusicTrack.BOSS_ASHEN_FOUNDRY, am.getMusicTrackForBoss(null, GameManager.Region.ASHEN_FOUNDRY));
        assertEquals(AudioManager.MusicTrack.BOSS_HOLLOW_ALTARS, am.getMusicTrackForBoss(null, GameManager.Region.HOLLOW_ALTARS));
        assertEquals(AudioManager.MusicTrack.BOSS_DEFAULT, am.getMusicTrackForBoss(null, GameManager.Region.TUTORIAL_HUB));
    }

    @Test
    void allSoundEffectsExistOnDiskInLibGdxCompatibleFormat() throws IOException {
        Path assetsDir = Files.isDirectory(Paths.get("assets"))
                ? Paths.get("assets")
                : Paths.get("..", "assets");
        assertTrue(Files.isDirectory(assetsDir), "Could not locate assets directory");

        for (AudioManager.SoundEffect sfx : AudioManager.SoundEffect.values()) {
            String canonical = sfx.getPath();
            String base = canonical.substring(0, canonical.length() - 4);
            Path resolved = null;
            for (String candidate : new String[] { canonical, base + ".wav", base + ".ogg" }) {
                Path p = assetsDir.resolve(candidate);
                if (Files.isRegularFile(p)) {
                    resolved = p;
                    break;
                }
            }
            assertNotNull(resolved, "Missing audio asset for " + sfx + " (" + canonical + ")");
            assertTrue(Files.size(resolved) > 0, "Audio asset is empty: " + resolved);
            if (resolved.toString().endsWith(".wav")) {
                assertIs16BitPcmWav(resolved);
            }
        }
    }

    private static void assertIs16BitPcmWav(Path wavPath) throws IOException {
        byte[] bytes = Files.readAllBytes(wavPath);
        assertTrue(bytes.length >= 44, "WAV file too small: " + wavPath);
        assertEquals("RIFF", new String(bytes, 0, 4, java.nio.charset.StandardCharsets.US_ASCII), "Not RIFF: " + wavPath);
        assertEquals("WAVE", new String(bytes, 8, 4, java.nio.charset.StandardCharsets.US_ASCII), "Not WAVE: " + wavPath);

        ByteBuffer buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int pos = 12;
        boolean foundFmt = false;
        while (pos + 8 <= bytes.length) {
            String chunkId = new String(bytes, pos, 4, java.nio.charset.StandardCharsets.US_ASCII);
            int chunkSize = buf.getInt(pos + 4);
            pos += 8;
            if ("fmt ".equals(chunkId)) {
                assertTrue(pos + 16 <= bytes.length, "Truncated fmt chunk: " + wavPath);
                int audioFormat = buf.getShort(pos) & 0xFFFF;
                int bitsPerSample = buf.getShort(pos + 14) & 0xFFFF;
                assertEquals(1, audioFormat, "WAV must be uncompressed PCM (format 1): " + wavPath);
                assertEquals(16, bitsPerSample, "WAV must be 16-bit for libGDX: " + wavPath);
                foundFmt = true;
                break;
            }
            pos += chunkSize + (chunkSize & 1);
        }
        assertTrue(foundFmt, "Missing fmt chunk in WAV: " + wavPath);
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
