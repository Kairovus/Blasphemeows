package com.Blasphemeows.systems;

import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.enemy.boss.BossEnemy;
import com.Blasphemeows.enemy.boss.FallenAbbotBoss;
import com.Blasphemeows.enemy.boss.RootwardenBoss;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Singleton AudioManager providing drop-in MP3, 16-bit PCM WAV, and OGG loading and playback for BGM and SFX.
 * Missing audio files are safely ignored, and specific tracks automatically fall back to
 * generic tracks when omitted so audio assets can be added incrementally.
 */
public final class AudioManager {
    private static final String PREFERENCES_NAME = "com.blasphemeows.audio.settings";
    private static final String PREF_MASTER_VOLUME = "masterVolume";
    private static final String PREF_MUSIC_VOLUME = "musicVolume";
    private static final String PREF_SFX_VOLUME = "sfxVolume";
    private static final String PREF_MUSIC_MUTED = "musicMuted";
    private static final String PREF_SFX_MUTED = "sfxMuted";

    public static final float DEFAULT_MASTER_VOLUME = 1.0f;
    public static final float DEFAULT_MUSIC_VOLUME = 0.7f;
    public static final float DEFAULT_SFX_VOLUME = 0.85f;
    private static final float PAUSE_DUCK_FACTOR = 0.35f;

    public enum MusicTrack {
        REGION_TUTORIAL_HUB("audio/bgm/bgm_region_tutorial_hub.mp3", null),
        MAIN_MENU("audio/bgm/bgm_main_menu.mp3", REGION_TUTORIAL_HUB),
        REGION_FORGOTTEN_TEMPLE("audio/bgm/bgm_region_forgotten_temple.mp3", null),
        REGION_ASHEN_FOUNDRY("audio/bgm/bgm_region_ashen_foundry.mp3", null),
        REGION_OVERGROWN_SPIRE("audio/bgm/bgm_region_overgrown_spire.mp3", null),
        REGION_HOLLOW_ALTARS("audio/bgm/bgm_region_hollow_altars.mp3", null),
        BOSS_DEFAULT("audio/bgm/bgm_boss.mp3", null),
        BOSS_FALLEN_ABBOT("audio/bgm/bgm_boss_fallen_abbot.mp3", BOSS_DEFAULT),
        BOSS_ROOTWARDEN("audio/bgm/bgm_boss_rootwarden.mp3", BOSS_DEFAULT),
        BOSS_ASHEN_FOUNDRY("audio/bgm/bgm_boss_ashen_foundry.mp3", BOSS_DEFAULT),
        BOSS_HOLLOW_ALTARS("audio/bgm/bgm_boss_hollow_altars.mp3", BOSS_DEFAULT);

        private final String path;
        private final MusicTrack fallback;

        MusicTrack(String path, MusicTrack fallback) {
            this.path = path;
            this.fallback = fallback;
        }

        public String getPath() {
            return path;
        }

        public MusicTrack getFallback() {
            return fallback;
        }
    }

    public enum SoundEffect {
        // Player movement & status
        PLAYER_JUMP("audio/sfx/player_jump.mp3", null, 1.0f),
        PLAYER_DASH("audio/sfx/player_dash.mp3", null, 1.0f),
        PLAYER_MONK_DASH("audio/sfx/player_monk_dash.mp3", PLAYER_DASH, 1.0f),
        PLAYER_DODGE("audio/sfx/player_dodge.mp3", PLAYER_DASH, 0.9f),
        PLAYER_HURT("audio/sfx/player_hurt.mp3", null, 1.0f),
        PLAYER_DEATH("audio/sfx/player_death.mp3", null, 1.0f),
        PLAYER_HEAL("audio/sfx/player_heal.mp3", null, 1.0f),
        PLAYER_ROOTED("audio/sfx/player_rooted.mp3", null, 1.0f),
        PLAYER_ROOT_BREAK("audio/sfx/player_root_break.mp3", null, 1.0f),

        // Player attacks (per-weapon with generic light/heavy fallback)
        PLAYER_ATTACK_LIGHT("audio/sfx/player_attack_light.mp3", null, 1.0f),
        PLAYER_ATTACK_HEAVY("audio/sfx/player_attack_heavy.mp3", null, 1.0f),
        SWORD_LIGHT("audio/sfx/sword_light.mp3", PLAYER_ATTACK_LIGHT, 1.0f),
        SWORD_HEAVY("audio/sfx/sword_heavy.mp3", PLAYER_ATTACK_HEAVY, 1.0f),
        GREATSWORD_LIGHT("audio/sfx/greatsword_light.mp3", PLAYER_ATTACK_LIGHT, 1.0f),
        GREATSWORD_HEAVY("audio/sfx/greatsword_heavy.mp3", PLAYER_ATTACK_HEAVY, 1.0f),
        SPEAR_LIGHT("audio/sfx/spear_light.mp3", PLAYER_ATTACK_LIGHT, 1.0f),
        SPEAR_HEAVY("audio/sfx/spear_heavy.mp3", PLAYER_ATTACK_HEAVY, 1.0f),
        HIT_ENEMY("audio/sfx/hit_enemy.mp3", null, 1.0f),
        SHIELD_BLOCK("audio/sfx/shield_block.mp3", null, 1.0f),
        SHIELD_BREAK("audio/sfx/shield_break.mp3", null, 1.0f),

        // Special abilities
        ABILITY_SEISMIC_SLAM_CAST("audio/sfx/ability_seismic_slam_cast.mp3", null, 1.0f),
        ABILITY_SEISMIC_SLAM_IMPACT("audio/sfx/ability_seismic_slam_impact.mp3", null, 1.0f),
        ABILITY_GLACIAL_ORB_CAST("audio/sfx/ability_glacial_orb_cast.mp3", null, 1.0f),
        ABILITY_GLACIAL_ORB_HIT("audio/sfx/ability_glacial_orb_hit.mp3", HIT_ENEMY, 1.0f),
        ABILITY_UNLOCK("audio/sfx/ability_unlock.mp3", null, 1.0f),

        // Enemy attacks & deaths (category slots with generic fallback)
        ENEMY_ATTACK("audio/sfx/enemy_attack.mp3", null, 1.0f),
        ENEMY_MELEE("audio/sfx/enemy_melee.mp3", ENEMY_ATTACK, 1.0f),
        ENEMY_RANGED("audio/sfx/enemy_ranged.mp3", ENEMY_ATTACK, 1.0f),
        ENEMY_DASH("audio/sfx/enemy_dash.mp3", ENEMY_ATTACK, 1.0f),
        ENEMY_SLAM("audio/sfx/enemy_slam.mp3", ENEMY_ATTACK, 1.0f),
        ENEMY_FLAME("audio/sfx/enemy_flame.mp3", ENEMY_ATTACK, 1.0f),
        ENEMY_ROOT("audio/sfx/enemy_root.mp3", ENEMY_ATTACK, 1.0f),
        ENEMY_SUMMON("audio/sfx/enemy_summon.mp3", ENEMY_ATTACK, 1.0f),
        ENEMY_EXPLODE("audio/sfx/enemy_explode.mp3", ENEMY_ATTACK, 1.0f),
        ENEMY_FREEZE("audio/sfx/enemy_freeze.mp3", ENEMY_ATTACK, 1.0f),
        ENEMY_DEATH("audio/sfx/enemy_death.mp3", null, 1.0f),

        // Boss events
        BOSS_AWAKEN("audio/sfx/boss_awaken.mp3", null, 1.0f),
        BOSS_PHASE_SHIFT("audio/sfx/boss_phase_shift.mp3", BOSS_AWAKEN, 1.0f),
        BOSS_STAGGER("audio/sfx/boss_stagger.mp3", SHIELD_BREAK, 1.0f),
        BOSS_DEFEAT("audio/sfx/boss_defeat.mp3", ENEMY_DEATH, 1.0f),

        // UI, world & progression
        UI_HOVER("audio/sfx/ui_hover.mp3", null, 0.75f),
        UI_CLICK("audio/sfx/ui_click.mp3", null, 0.9f),
        UI_BACK("audio/sfx/ui_back.mp3", UI_CLICK, 0.9f),
        CHECKPOINT_ACTIVATE("audio/sfx/checkpoint_activate.mp3", null, 1.0f),
        PORTAL_ENTER("audio/sfx/portal_enter.mp3", null, 1.0f),
        WEAPON_EQUIP("audio/sfx/weapon_equip.mp3", UI_CLICK, 1.0f),
        LEVEL_UP("audio/sfx/level_up.mp3", null, 1.0f),
        STAT_UPGRADE("audio/sfx/stat_upgrade.mp3", UI_CLICK, 1.0f),
        REWARD_PICKUP("audio/sfx/reward_pickup.mp3", ABILITY_UNLOCK, 1.0f);

        private final String path;
        private final SoundEffect fallback;
        private final float defaultVolume;

        SoundEffect(String path, SoundEffect fallback, float defaultVolume) {
            this.path = path;
            this.fallback = fallback;
            this.defaultVolume = defaultVolume;
        }

        public String getPath() {
            return path;
        }

        public SoundEffect getFallback() {
            return fallback;
        }

        public float getDefaultVolume() {
            return defaultVolume;
        }
    }

    private static volatile AudioManager instance;

    private final Map<SoundEffect, Sound> loadedSounds = new EnumMap<SoundEffect, Sound>(SoundEffect.class);
    private final Set<SoundEffect> attemptedSoundLoads = EnumSet.noneOf(SoundEffect.class);

    private Music currentMusic;
    private MusicTrack currentPlayingTrack;
    private MusicTrack currentRequestedTrack;

    private float masterVolume = DEFAULT_MASTER_VOLUME;
    private float musicVolume = DEFAULT_MUSIC_VOLUME;
    private float sfxVolume = DEFAULT_SFX_VOLUME;
    private boolean musicMuted = false;
    private boolean sfxMuted = false;
    private boolean musicDucked = false;

    private boolean settingsLoaded = false;
    private boolean initialized = false;

    private AudioManager() {
    }

    public static AudioManager getInstance() {
        if (instance == null) {
            synchronized (AudioManager.class) {
                if (instance == null) {
                    instance = new AudioManager();
                }
            }
        }
        return instance;
    }

    public synchronized void init() {
        reloadFromPreferences();
        int loadedSfxCount = 0;
        int foundBgmCount = 0;

        if (Gdx.files != null && Gdx.audio != null) {
            for (SoundEffect sfx : SoundEffect.values()) {
                if (tryLoadSound(sfx) != null) {
                    loadedSfxCount++;
                }
            }
            for (MusicTrack track : MusicTrack.values()) {
                FileHandle handle = resolveAudioHandle(track.getPath());
                if (handle != null && handle.exists()) {
                    foundBgmCount++;
                }
            }
        }

        initialized = true;
        if (Gdx.app != null) {
            Gdx.app.log("AudioManager",
                    "Initialized: " + loadedSfxCount + "/" + SoundEffect.values().length + " SFX loaded, "
                            + foundBgmCount + "/" + MusicTrack.values().length + " BGM found");
        }
    }

    public boolean isInitialized() {
        return initialized;
    }

    private void ensureLoaded() {
        if (!settingsLoaded) {
            reloadFromPreferences();
        }
    }

    public synchronized void reloadFromPreferences() {
        masterVolume = DEFAULT_MASTER_VOLUME;
        musicVolume = DEFAULT_MUSIC_VOLUME;
        sfxVolume = DEFAULT_SFX_VOLUME;
        musicMuted = false;
        sfxMuted = false;

        if (Gdx.app != null) {
            Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
            if (prefs != null) {
                masterVolume = clamp01(prefs.getFloat(PREF_MASTER_VOLUME, DEFAULT_MASTER_VOLUME));
                musicVolume = clamp01(prefs.getFloat(PREF_MUSIC_VOLUME, DEFAULT_MUSIC_VOLUME));
                sfxVolume = clamp01(prefs.getFloat(PREF_SFX_VOLUME, DEFAULT_SFX_VOLUME));
                musicMuted = prefs.getBoolean(PREF_MUSIC_MUTED, false);
                sfxMuted = prefs.getBoolean(PREF_SFX_MUTED, false);
            }
        }

        settingsLoaded = true;
        updateCurrentMusicVolume();
    }

    public synchronized void saveToPreferences() {
        if (Gdx.app == null) {
            return;
        }
        Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
        if (prefs == null) {
            return;
        }
        prefs.putFloat(PREF_MASTER_VOLUME, masterVolume);
        prefs.putFloat(PREF_MUSIC_VOLUME, musicVolume);
        prefs.putFloat(PREF_SFX_VOLUME, sfxVolume);
        prefs.putBoolean(PREF_MUSIC_MUTED, musicMuted);
        prefs.putBoolean(PREF_SFX_MUTED, sfxMuted);
        prefs.flush();
    }

    public synchronized void resetDefaults() {
        masterVolume = DEFAULT_MASTER_VOLUME;
        musicVolume = DEFAULT_MUSIC_VOLUME;
        sfxVolume = DEFAULT_SFX_VOLUME;
        musicMuted = false;
        sfxMuted = false;
        settingsLoaded = true;
        saveToPreferences();
        updateCurrentMusicVolume();
    }

    public synchronized float getMasterVolume() {
        ensureLoaded();
        return masterVolume;
    }

    public synchronized void setMasterVolume(float volume) {
        ensureLoaded();
        masterVolume = clamp01(volume);
        saveToPreferences();
        updateCurrentMusicVolume();
    }

    public synchronized float getMusicVolume() {
        ensureLoaded();
        return musicVolume;
    }

    public synchronized void setMusicVolume(float volume) {
        ensureLoaded();
        musicVolume = clamp01(volume);
        saveToPreferences();
        updateCurrentMusicVolume();
    }

    public synchronized float getSfxVolume() {
        ensureLoaded();
        return sfxVolume;
    }

    public synchronized void setSfxVolume(float volume) {
        ensureLoaded();
        sfxVolume = clamp01(volume);
        saveToPreferences();
    }

    public synchronized boolean isMusicMuted() {
        ensureLoaded();
        return musicMuted;
    }

    public synchronized void setMusicMuted(boolean muted) {
        ensureLoaded();
        musicMuted = muted;
        saveToPreferences();
        updateCurrentMusicVolume();
    }

    public synchronized void toggleMusicMute() {
        setMusicMuted(!isMusicMuted());
    }

    public synchronized boolean isSfxMuted() {
        ensureLoaded();
        return sfxMuted;
    }

    public synchronized void setSfxMuted(boolean muted) {
        ensureLoaded();
        sfxMuted = muted;
        saveToPreferences();
    }

    public synchronized void toggleSfxMute() {
        setSfxMuted(!isSfxMuted());
    }

    public synchronized boolean isMusicDucked() {
        return musicDucked;
    }

    public synchronized void setMusicDucked(boolean ducked) {
        musicDucked = ducked;
        updateCurrentMusicVolume();
    }

    public synchronized float getEffectiveMusicVolume() {
        ensureLoaded();
        if (musicMuted) {
            return 0f;
        }
        float duckMultiplier = musicDucked ? PAUSE_DUCK_FACTOR : 1.0f;
        return clamp01(masterVolume * musicVolume * duckMultiplier);
    }

    public synchronized float getEffectiveSfxVolume() {
        ensureLoaded();
        if (sfxMuted) {
            return 0f;
        }
        return clamp01(masterVolume * sfxVolume);
    }

    public void playSfx(SoundEffect sfx) {
        playSfx(sfx, 1.0f, 1.0f);
    }

    public synchronized void playSfx(SoundEffect sfx, float volumeScale, float pitch) {
        if (sfx == null || Gdx.audio == null || Gdx.files == null) {
            return;
        }
        float vol = getEffectiveSfxVolume() * sfx.getDefaultVolume() * volumeScale;
        if (vol <= 0.001f) {
            return;
        }
        SoundEffect resolved = resolvePlayableSfx(sfx);
        if (resolved == null) {
            return;
        }
        Sound sound = loadedSounds.get(resolved);
        if (sound != null) {
            sound.play(clamp01(vol), pitch, 0f);
        }
    }

    private Sound tryLoadSound(SoundEffect sfx) {
        if (sfx == null) {
            return null;
        }
        if (loadedSounds.containsKey(sfx)) {
            return loadedSounds.get(sfx);
        }
        if (attemptedSoundLoads.contains(sfx)) {
            return null;
        }
        attemptedSoundLoads.add(sfx);
        if (Gdx.files == null || Gdx.audio == null) {
            return null;
        }
        FileHandle handle = resolveAudioHandle(sfx.getPath());
        if (handle == null || !handle.exists()) {
            return null;
        }
        try {
            Sound sound = Gdx.audio.newSound(handle);
            loadedSounds.put(sfx, sound);
            return sound;
        } catch (Exception e) {
            if (Gdx.app != null) {
                Gdx.app.error("AudioManager", "Failed to load SFX: " + sfx.getPath(), e);
            }
            return null;
        }
    }

    private SoundEffect resolvePlayableSfx(SoundEffect sfx) {
        Set<SoundEffect> visited = EnumSet.noneOf(SoundEffect.class);
        SoundEffect cursor = sfx;
        while (cursor != null && visited.add(cursor)) {
            if (loadedSounds.containsKey(cursor) || tryLoadSound(cursor) != null) {
                return cursor;
            }
            cursor = cursor.getFallback();
        }
        return null;
    }

    private FileHandle resolveAudioHandle(String canonicalPath) {
        if (Gdx.files == null || canonicalPath == null) {
            return null;
        }
        FileHandle handle = Gdx.files.internal(canonicalPath);
        if (handle != null && handle.exists()) {
            return handle;
        }
        if (canonicalPath.endsWith(".mp3")) {
            String base = canonicalPath.substring(0, canonicalPath.length() - 4);
            FileHandle wav = Gdx.files.internal(base + ".wav");
            if (wav != null && wav.exists()) {
                return wav;
            }
            FileHandle ogg = Gdx.files.internal(base + ".ogg");
            if (ogg != null && ogg.exists()) {
                return ogg;
            }
        }
        return null;
    }

    private MusicTrack resolvePlayableMusic(MusicTrack track) {
        if (Gdx.files == null) {
            return null;
        }
        Set<MusicTrack> visited = EnumSet.noneOf(MusicTrack.class);
        MusicTrack cursor = track;
        while (cursor != null && visited.add(cursor)) {
            FileHandle handle = resolveAudioHandle(cursor.getPath());
            if (handle != null && handle.exists()) {
                return cursor;
            }
            cursor = cursor.getFallback();
        }
        return null;
    }

    public synchronized void playMusic(MusicTrack track) {
        currentRequestedTrack = track;
        if (track == null) {
            stopMusic();
            return;
        }
        if (Gdx.audio == null || Gdx.files == null) {
            return;
        }

        MusicTrack resolved = resolvePlayableMusic(track);
        if (resolved == currentPlayingTrack && currentMusic != null) {
            currentMusic.setVolume(getEffectiveMusicVolume());
            if (!currentMusic.isPlaying()) {
                currentMusic.play();
            }
            return;
        }

        disposeCurrentMusic();
        currentPlayingTrack = resolved;

        if (resolved == null) {
            return;
        }

        try {
            FileHandle handle = resolveAudioHandle(resolved.getPath());
            if (handle == null) {
                currentPlayingTrack = null;
                return;
            }
            Music music = Gdx.audio.newMusic(handle);
            music.setLooping(true);
            music.setVolume(getEffectiveMusicVolume());
            music.play();
            currentMusic = music;
        } catch (Exception e) {
            if (Gdx.app != null) {
                Gdx.app.error("AudioManager", "Failed to load BGM: " + resolved.getPath(), e);
            }
            currentMusic = null;
            currentPlayingTrack = null;
        }
    }

    public MusicTrack getMusicTrackForRegion(GameManager.Region region) {
        if (region == null) {
            return MusicTrack.REGION_TUTORIAL_HUB;
        }
        switch (region) {
            case TUTORIAL_HUB:
                return MusicTrack.REGION_TUTORIAL_HUB;
            case FORGOTTEN_TEMPLE:
                return MusicTrack.REGION_FORGOTTEN_TEMPLE;
            case ASHEN_FOUNDRY:
                return MusicTrack.REGION_ASHEN_FOUNDRY;
            case OVERGROWN_SPIRE:
                return MusicTrack.REGION_OVERGROWN_SPIRE;
            case HOLLOW_ALTARS:
                return MusicTrack.REGION_HOLLOW_ALTARS;
            default:
                return MusicTrack.REGION_TUTORIAL_HUB;
        }
    }

    public void playRegionMusic(GameManager.Region region) {
        playMusic(getMusicTrackForRegion(region));
    }

    public MusicTrack getMusicTrackForBoss(BossEnemy boss, GameManager.Region region) {
        if (boss instanceof FallenAbbotBoss) {
            return MusicTrack.BOSS_FALLEN_ABBOT;
        }
        if (boss instanceof RootwardenBoss) {
            return MusicTrack.BOSS_ROOTWARDEN;
        }
        if (region != null) {
            switch (region) {
                case FORGOTTEN_TEMPLE:
                    return MusicTrack.BOSS_FALLEN_ABBOT;
                case OVERGROWN_SPIRE:
                    return MusicTrack.BOSS_ROOTWARDEN;
                case ASHEN_FOUNDRY:
                    return MusicTrack.BOSS_ASHEN_FOUNDRY;
                case HOLLOW_ALTARS:
                    return MusicTrack.BOSS_HOLLOW_ALTARS;
                default:
                    return MusicTrack.BOSS_DEFAULT;
            }
        }
        return MusicTrack.BOSS_DEFAULT;
    }

    public synchronized void playBossMusic(BossEnemy boss, GameManager.Region region) {
        MusicTrack bossTrack = getMusicTrackForBoss(boss, region);
        if (Gdx.files == null || Gdx.audio == null) {
            currentRequestedTrack = bossTrack;
            return;
        }
        // Keep current region music playing if neither boss-specific nor generic boss MP3 exists yet
        if (resolvePlayableMusic(bossTrack) == null) {
            return;
        }
        playMusic(bossTrack);
    }

    public synchronized void pauseMusic() {
        if (currentMusic != null && currentMusic.isPlaying()) {
            currentMusic.pause();
        }
    }

    public synchronized void resumeMusic() {
        if (currentMusic != null && !currentMusic.isPlaying()) {
            currentMusic.setVolume(getEffectiveMusicVolume());
            currentMusic.play();
        }
    }

    public synchronized void stopMusic() {
        disposeCurrentMusic();
        currentPlayingTrack = null;
        currentRequestedTrack = null;
    }

    public synchronized MusicTrack getCurrentMusicTrack() {
        return currentPlayingTrack != null ? currentPlayingTrack : currentRequestedTrack;
    }

    private void updateCurrentMusicVolume() {
        if (currentMusic != null) {
            currentMusic.setVolume(getEffectiveMusicVolume());
        }
    }

    private void disposeCurrentMusic() {
        if (currentMusic != null) {
            try {
                currentMusic.stop();
            } catch (Exception ignored) {
            }
            try {
                currentMusic.dispose();
            } catch (Exception ignored) {
            }
            currentMusic = null;
        }
    }

    public synchronized void dispose() {
        disposeCurrentMusic();
        for (Sound sound : loadedSounds.values()) {
            if (sound != null) {
                try {
                    sound.dispose();
                } catch (Exception ignored) {
                }
            }
        }
        loadedSounds.clear();
        attemptedSoundLoads.clear();
        currentPlayingTrack = null;
        currentRequestedTrack = null;
        musicDucked = false;
        initialized = false;
    }

    private static float clamp01(float value) {
        if (Float.isNaN(value)) {
            return 0f;
        }
        if (value < 0f) {
            return 0f;
        }
        if (value > 1f) {
            return 1f;
        }
        return value;
    }
}
