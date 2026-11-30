package com.Blasphemeows.core;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import com.Blasphemeows.combat.GreatswordAttackStrategy;
import com.Blasphemeows.combat.SpearAttackStrategy;
import com.Blasphemeows.combat.SwordAttackStrategy;
import com.Blasphemeows.model.PlayerAttributes;
import com.Blasphemeows.net.ApiClient;
import com.Blasphemeows.net.AuthSession;
import com.Blasphemeows.player.Player;

/**
 * Singleton Pattern: SaveManager
 * Manages per-user local progression using the platform's preferences store.
 */
public class SaveManager {
    private static volatile SaveManager instance;
    private static final String PREFERENCES_NAME = "com.blasphemeows.game.save";
    private static final String LEGACY_SAVE_KEY = "saveData";
    private static final String GUEST_SAVE_KEY = "saveData.guest";
    private static final String ACCOUNT_SAVE_KEY_PREFIX = "saveData.account.";
    private static final String CLOUD_DIRTY_SUFFIX = ".cloudDirty";
    private static final String LEGACY_SAVE_FILE_NAME = "blasphemeows_save.json";

    private SaveData currentSaveData = new SaveData();
    private final Json json = new Json(JsonWriter.OutputType.json);
    private boolean cloudRequestInFlight;
    private boolean cloudDeleteQueued;
    private String cloudDeleteOwner;
    private String cloudDeleteKey;
    private String queuedCloudSave;
    private String queuedCloudSaveOwner;
    private String queuedCloudSaveKey;

    private SaveManager() {}

    public static SaveManager getInstance() {
        if (instance == null) {
            synchronized (SaveManager.class) {
                if (instance == null) {
                    instance = new SaveManager();
                }
            }
        }
        return instance;
    }

    public synchronized boolean saveGame(Player player, Checkpoint checkpoint) {
        if (player == null) return false;

        try {
            PlayerAttributes attr = player.getAttributes();
            currentSaveData.level = attr.getLevel();
            currentSaveData.currentXP = attr.getCurrentXP();
            currentSaveData.attributePoints = attr.getAttributePoints();

            currentSaveData.vitality = attr.getVitality();
            currentSaveData.strength = attr.getStrength();
            currentSaveData.endurance = attr.getEndurance();
            currentSaveData.dexterity = attr.getDexterity();

            // Persist weapon
            if (player.getAttackStrategy() instanceof GreatswordAttackStrategy) {
                currentSaveData.equippedWeapon = "GREATSWORD";
            } else if (player.getAttackStrategy() instanceof SpearAttackStrategy) {
                currentSaveData.equippedWeapon = "SPEAR";
            } else {
                currentSaveData.equippedWeapon = "SWORD";
            }

            // Persist abilities
            currentSaveData.unlockedAbilities.clear();
            for (GameManager.Ability ability : GameManager.getInstance().getUnlockedAbilities()) {
                currentSaveData.unlockedAbilities.add(ability.name());
            }

            // Persist completed regions
            currentSaveData.completedRegions.clear();
            for (GameManager.Region reg : GameManager.getInstance().getCompletedRegions()) {
                currentSaveData.completedRegions.add(reg.name());
            }

            if (checkpoint != null) {
                currentSaveData.continueCheckpointId = checkpoint.getId();
                currentSaveData.continueCheckpointRegion = checkpoint.getRegion().name();
                currentSaveData.continueRespawnX = checkpoint.getRespawnX();
                currentSaveData.continueRespawnY = checkpoint.getRespawnY();

                if (checkpoint.getRegion() != GameManager.Region.TUTORIAL_HUB) {
                    currentSaveData.lastCheckpointId = checkpoint.getId();
                    currentSaveData.lastCheckpointRegion = checkpoint.getRegion().name();
                    currentSaveData.respawnX = checkpoint.getRespawnX();
                    currentSaveData.respawnY = checkpoint.getRespawnY();
                }
            }

            Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
            String saveKey = getActiveSaveKey();
            String saveJson = json.toJson(currentSaveData);
            preferences.putString(saveKey, saveJson);
            if (AuthSession.getInstance().isLoggedIn()) {
                preferences.putBoolean(getCloudDirtyKey(saveKey), true);
            }
            preferences.flush();
            System.out.println("[SaveManager] Progression saved to local preferences.");
            if (AuthSession.getInstance().isLoggedIn()) {
                queueCloudSave(saveKey, AuthSession.getInstance().getUsername(), saveJson);
            }
            return true;
        } catch (Exception e) {
            System.err.println("[SaveManager] Failed to save game progression: " + e.getMessage());
            return false;
        }
    }

    public synchronized boolean loadGame(Player player) {
        if (player == null) return false;

        try {
            Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
            String saveKey = getActiveSaveKey();
            String content = preferences.getString(saveKey, null);
            boolean importedLegacy = false;
            if (content == null && !AuthSession.getInstance().isLoggedIn()) {
                content = preferences.getString(LEGACY_SAVE_KEY, null);
                if (content == null) {
                    content = readLegacySave();
                }
                importedLegacy = content != null;
            }
            if (content == null || content.trim().isEmpty()) {
                currentSaveData = new SaveData();
                System.out.println("[SaveManager] No existing account save found. Starting fresh.");
                return false;
            }
            currentSaveData = json.fromJson(SaveData.class, content);
            if (currentSaveData == null) {
                currentSaveData = new SaveData();
                return false;
            }

            // Apply attributes (clamped against corrupted/outdated values)
            PlayerAttributes attr = player.getAttributes();
            attr.setLevel(Math.max(1, currentSaveData.level));
            attr.setCurrentXP(Math.max(0, currentSaveData.currentXP));
            attr.setAttributePoints(Math.max(0, currentSaveData.attributePoints));
            attr.setVitality(Math.max(1, currentSaveData.vitality));
            attr.setStrength(Math.max(1, currentSaveData.strength));
            attr.setEndurance(Math.max(1, currentSaveData.endurance));
            attr.setDexterity(Math.max(1, currentSaveData.dexterity));
            attr.restoreFullHealthAndStamina();
            attr.notifyLevelChanged();

            // Apply weapon
            if ("GREATSWORD".equalsIgnoreCase(currentSaveData.equippedWeapon)) {
                player.setWeapon(new GreatswordAttackStrategy());
            } else if ("SPEAR".equalsIgnoreCase(currentSaveData.equippedWeapon)) {
                player.setWeapon(new SpearAttackStrategy());
            } else {
                player.setWeapon(new SwordAttackStrategy());
            }

            // Apply abilities and completed regions cleanly
            GameManager gm = GameManager.getInstance();
            gm.resetProgress();
            if (currentSaveData.unlockedAbilities != null) {
                for (String abName : currentSaveData.unlockedAbilities) {
                    if (abName == null) continue;
                    try {
                        gm.unlockAbility(GameManager.Ability.valueOf(abName));
                    } catch (IllegalArgumentException ignored) {}
                }
            }

            if (currentSaveData.completedRegions != null) {
                for (String regName : currentSaveData.completedRegions) {
                    if (regName == null) continue;
                    try {
                        gm.completeRegion(GameManager.Region.valueOf(regName));
                    } catch (IllegalArgumentException ignored) {}
                }
            }

            if (importedLegacy) {
                preferences.putString(saveKey, json.toJson(currentSaveData));
                preferences.flush();
            }

            System.out.println("[SaveManager] Game progression loaded successfully! Level " + currentSaveData.level);
            return true;
        } catch (Exception e) {
            System.err.println("[SaveManager] Corrupted or invalid save. Starting with default stats. Error: " + e.getMessage());
            currentSaveData = new SaveData();
            return false;
        }
    }

    public synchronized boolean hasSaveFile() {
        if (Gdx.app == null) {
            return false;
        }
        try {
            Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
            String content = preferences.getString(getActiveSaveKey(), null);
            if ((content == null || content.trim().isEmpty()) && !AuthSession.getInstance().isLoggedIn()) {
                content = preferences.getString(LEGACY_SAVE_KEY, null);
            }
            if ((content == null || content.trim().isEmpty()) && !AuthSession.getInstance().isLoggedIn()) {
                content = readLegacySave();
            }
            if (content == null || content.trim().isEmpty()) {
                return false;
            }
            SaveData parsed = json.fromJson(SaveData.class, content);
            return parsed != null && parsed.level >= 1;
        } catch (Exception e) {
            return false;
        }
    }

    /** Clears local campaign progression (used only on explicit New Game confirmation). */
    public synchronized void clearSave() {
        currentSaveData = new SaveData();
        if (Gdx.app == null) {
            return;
        }
        Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
        boolean accountSave = AuthSession.getInstance().isLoggedIn();
        String saveKey = getActiveSaveKey();
        String username = AuthSession.getInstance().getUsername();
        preferences.remove(saveKey);
        if (accountSave) {
            preferences.putBoolean(getCloudDirtyKey(saveKey), true);
        } else {
            preferences.remove(getCloudDirtyKey(saveKey));
            preferences.remove(LEGACY_SAVE_KEY);
        }
        preferences.flush();

        if (accountSave) {
            queueCloudDelete(saveKey, username);
            return;
        }

        FileHandle legacyFile = Gdx.files.local(LEGACY_SAVE_FILE_NAME);
        if (legacyFile.exists()) {
            legacyFile.delete();
        }
        FileHandle projectRootSave = Gdx.files.local("../" + LEGACY_SAVE_FILE_NAME);
        if (projectRootSave.exists()) {
            projectRootSave.delete();
        }
    }

    private String readLegacySave() {
        FileHandle legacyFile = Gdx.files.local(LEGACY_SAVE_FILE_NAME);
        if (legacyFile.exists()) return legacyFile.readString();

        // The Gradle desktop run task starts in assets/, while older launches may have saved at the project root.
        FileHandle projectRootSave = Gdx.files.local("../" + LEGACY_SAVE_FILE_NAME);
        return projectRootSave.exists() ? projectRootSave.readString() : null;
    }

    public synchronized boolean importCloudSave(String saveJson) {
        if (!AuthSession.getInstance().isLoggedIn() || Gdx.app == null) {
            return false;
        }
        try {
            SaveData parsed = json.fromJson(SaveData.class, saveJson);
            if (parsed == null || parsed.level < 1) {
                throw new IllegalArgumentException("Invalid save data");
            }

            currentSaveData = parsed;
            Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
            String saveKey = getActiveSaveKey();
            preferences.putString(saveKey, json.toJson(parsed));
            preferences.putBoolean(getCloudDirtyKey(saveKey), false);
            preferences.flush();
            return true;
        } catch (Exception e) {
            System.err.println("[SaveManager] Failed to load account save: " + e.getMessage());
            return false;
        }
    }

    public synchronized boolean hasUnsyncedAccountSave() {
        if (!AuthSession.getInstance().isLoggedIn() || Gdx.app == null) {
            return false;
        }
        String saveKey = getActiveSaveKey();
        return Gdx.app.getPreferences(PREFERENCES_NAME).getBoolean(getCloudDirtyKey(saveKey), false);
    }

    public synchronized void syncLocalAccountSave() {
        if (!AuthSession.getInstance().isLoggedIn() || Gdx.app == null) {
            return;
        }
        String saveKey = getActiveSaveKey();
        Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
        if (!preferences.getBoolean(getCloudDirtyKey(saveKey), false)) {
            return;
        }
        String saveJson = preferences.getString(saveKey, null);
        if (saveJson != null && !saveJson.trim().isEmpty()) {
            queueCloudSave(saveKey, AuthSession.getInstance().getUsername(), saveJson);
        } else {
            queueCloudDelete(saveKey, AuthSession.getInstance().getUsername());
        }
    }

    private String getActiveSaveKey() {
        AuthSession session = AuthSession.getInstance();
        String username = session.getUsername();
        return session.isLoggedIn() && username != null && !username.trim().isEmpty()
                ? ACCOUNT_SAVE_KEY_PREFIX + username
                : GUEST_SAVE_KEY;
    }

    private static String getCloudDirtyKey(String saveKey) {
        return saveKey + CLOUD_DIRTY_SUFFIX;
    }

    private synchronized void queueCloudSave(String saveKey, String username, String saveJson) {
        if (username == null || username.trim().isEmpty()) {
            return;
        }
        queuedCloudSaveKey = saveKey;
        queuedCloudSaveOwner = username;
        queuedCloudSave = saveJson;
        sendNextCloudRequest();
    }

    private synchronized void queueCloudDelete(String saveKey, String username) {
        if (username == null || username.trim().isEmpty()) {
            return;
        }
        queuedCloudSave = null;
        queuedCloudSaveKey = null;
        queuedCloudSaveOwner = null;
        cloudDeleteQueued = true;
        cloudDeleteKey = saveKey;
        cloudDeleteOwner = username;
        sendNextCloudRequest();
    }

    private synchronized void sendNextCloudRequest() {
        if (cloudRequestInFlight || !AuthSession.getInstance().isLoggedIn()) {
            return;
        }

        if (cloudDeleteQueued) {
            final String deleteOwner = cloudDeleteOwner;
            final String deleteKey = cloudDeleteKey;
            cloudDeleteQueued = false;
            if (!deleteOwner.equals(AuthSession.getInstance().getUsername())) {
                System.err.println("[SaveManager] Skipped cloud save deletion because the active account changed.");
                sendNextCloudRequest();
                return;
            }

            cloudRequestInFlight = true;
            ApiClient.getInstance().deleteGameSave(new ApiClient.ApiCallback() {
                @Override
                public void onComplete(boolean success, String responseBody, String errorMessage) {
                    synchronized (SaveManager.this) {
                        cloudRequestInFlight = false;
                        if (success) {
                            Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
                            if (preferences.getString(deleteKey, null) == null) {
                                preferences.putBoolean(getCloudDirtyKey(deleteKey), false);
                                preferences.flush();
                            }
                        } else {
                            System.err.println("[SaveManager] Failed to delete account cloud save: " + errorMessage);
                        }
                        sendNextCloudRequest();
                    }
                }
            });
            return;
        }

        if (queuedCloudSave == null) {
            return;
        }

        final String saveJson = queuedCloudSave;
        final String saveOwner = queuedCloudSaveOwner;
        final String saveKey = queuedCloudSaveKey;
        queuedCloudSave = null;
        queuedCloudSaveOwner = null;
        queuedCloudSaveKey = null;
        if (!saveOwner.equals(AuthSession.getInstance().getUsername())) {
            System.err.println("[SaveManager] Skipped cloud save because the active account changed.");
            return;
        }

        cloudRequestInFlight = true;
        ApiClient.getInstance().saveGameSave(saveJson, new ApiClient.ApiCallback() {
            @Override
            public void onComplete(boolean success, String responseBody, String errorMessage) {
                synchronized (SaveManager.this) {
                    cloudRequestInFlight = false;
                    if (success) {
                        Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
                        boolean newerSaveQueued = saveKey.equals(queuedCloudSaveKey)
                                && saveOwner.equals(queuedCloudSaveOwner);
                        if (!newerSaveQueued
                                && saveJson.equals(preferences.getString(saveKey, null))) {
                            preferences.putBoolean(getCloudDirtyKey(saveKey), false);
                            preferences.flush();
                        }
                    } else {
                        System.err.println("[SaveManager] Failed to sync account save: " + errorMessage);
                    }
                    sendNextCloudRequest();
                }
            }
        });
    }

    public SaveData getCurrentSaveData() {
        return currentSaveData;
    }
}
