package com.Blasphemeows.core;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.Blasphemeows.combat.GreatswordAttackStrategy;
import com.Blasphemeows.combat.SpearAttackStrategy;
import com.Blasphemeows.combat.SwordAttackStrategy;
import com.Blasphemeows.model.PlayerAttributes;
import com.Blasphemeows.net.ApiClient;
import com.Blasphemeows.net.AuthSession;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.score.ScoreTracker;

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

    /**
     * Represents the current cloud synchronization state of the local save.
     * <ul>
     *   <li>{@link #SYNCED} – local and cloud saves match.</li>
     *   <li>{@link #PENDING} – a local save is waiting to be uploaded (survives restarts).</li>
     *   <li>{@link #SYNCING} – an HTTP cloud request is currently in-flight.</li>
     *   <li>{@link #FAILED} – the last synchronization attempt failed.</li>
     * </ul>
     */
    public enum SyncStatus {
        SYNCED, PENDING, SYNCING, FAILED
    }

    private SyncStatus syncStatus = SyncStatus.SYNCED;

    /** Listener that is notified on the libGDX game thread whenever sync status changes. */
    public interface SyncStatusListener {
        void onSyncStatusChanged(SyncStatus status);
    }

    private SyncStatusListener syncStatusListener;

    private SaveData currentSaveData = new SaveData();
    private final Json json = new Json(JsonWriter.OutputType.json);
    private boolean cloudRequestInFlight;
    private boolean cloudDeleteQueued;
    private String cloudDeleteOwner;
    private String cloudDeleteKey;
    private String queuedCloudSave;
    private String queuedCloudSaveOwner;
    private String queuedCloudSaveKey;

    private SaveManager() {
        json.setIgnoreUnknownFields(true);
    }

    private SaveData parseSaveData(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return null;
        }
        JsonValue root = new JsonReader().parse(rawJson);
        if (root == null || !root.isObject()) {
            return null;
        }
        SaveData parsed = json.fromJson(SaveData.class, rawJson);
        if (parsed != null && !root.has("agility") && root.has("dexterity")) {
            parsed.agility = root.getInt("dexterity", 10);
        }
        return parsed;
    }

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

    // ── Sync-status API ──────────────────────────────────────────────────────

    public synchronized SyncStatus getSyncStatus() {
        return syncStatus;
    }

    public synchronized void setSyncStatusListener(SyncStatusListener listener) {
        this.syncStatusListener = listener;
    }

    /** Internal – always call from synchronized context. */
    private void notifySyncStatus(SyncStatus next) {
        this.syncStatus = next;
        final SyncStatusListener l = syncStatusListener;
        if (l != null) {
            runOnGameThread(new Runnable() {
                @Override
                public void run() {
                    l.onSyncStatusChanged(next);
                }
            });
        }
    }

    private static void runOnGameThread(Runnable r) {
        if (Gdx.app != null) {
            Gdx.app.postRunnable(r);
        } else {
            r.run();
        }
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
            currentSaveData.agility = attr.getAgility();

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

                currentSaveData.lastCheckpointId = checkpoint.getId();
                currentSaveData.lastCheckpointRegion = checkpoint.getRegion().name();
                currentSaveData.respawnX = checkpoint.getRespawnX();
                currentSaveData.respawnY = checkpoint.getRespawnY();
            }

            Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
            String saveKey = getActiveSaveKey();
            String saveJson = json.toJson(currentSaveData);
            preferences.putString(saveKey, saveJson);
            if (AuthSession.getInstance().isLoggedIn()) {
                preferences.putBoolean(getCloudDirtyKey(saveKey), true);
                notifySyncStatus(SyncStatus.PENDING);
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
            boolean allowLegacyFallback = !AuthSession.getInstance().isLoggedIn()
                    && AuthSession.getInstance().getLastConnectedUsername() == null;
            if ((content == null || content.trim().isEmpty()) && allowLegacyFallback) {
                content = preferences.getString(LEGACY_SAVE_KEY, null);
                if (content == null || content.trim().isEmpty()) {
                    content = readLegacySave();
                }
                importedLegacy = content != null && !content.trim().isEmpty();
            }
            if (content == null || content.trim().isEmpty()) {
                currentSaveData = new SaveData();
                System.out.println("[SaveManager] No existing account save found. Starting fresh.");
                return false;
            }
            currentSaveData = parseSaveData(content);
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
            attr.setAgility(Math.max(1, currentSaveData.agility));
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
            boolean allowLegacyFallback = !AuthSession.getInstance().isLoggedIn()
                    && AuthSession.getInstance().getLastConnectedUsername() == null;
            if ((content == null || content.trim().isEmpty()) && allowLegacyFallback) {
                content = preferences.getString(LEGACY_SAVE_KEY, null);
            }
            if ((content == null || content.trim().isEmpty()) && allowLegacyFallback) {
                content = readLegacySave();
            }
            if (content == null || content.trim().isEmpty()) {
                return false;
            }
            SaveData parsed = parseSaveData(content);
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
            // Guest/offline New Game clears only the local slot without marking cloudDirty
            // or deleting any Supabase account's cloud save.
            if (AuthSession.getInstance().getLastConnectedUsername() == null) {
                preferences.remove(LEGACY_SAVE_KEY);
            }
        }
        preferences.flush();

        if (accountSave) {
            queueCloudDelete(saveKey, username);
            return;
        }

        if (AuthSession.getInstance().getLastConnectedUsername() != null) {
            return;
        }

        if (Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.WebGL) {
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
        if (Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.WebGL) {
            return null;
        }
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
        if (saveJson == null || saveJson.trim().isEmpty()) {
            return false;
        }
        try {
            SaveData parsed = parseSaveData(saveJson);
            if (parsed == null || parsed.level < 1) {
                throw new IllegalArgumentException("Invalid save data");
            }
            if (parsed.unlockedAbilities == null) {
                parsed.unlockedAbilities = new java.util.ArrayList<String>();
            }
            if (parsed.completedRegions == null) {
                parsed.completedRegions = new java.util.ArrayList<String>();
            }

            currentSaveData = parsed;
            Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
            String saveKey = getActiveSaveKey();
            preferences.putString(saveKey, json.toJson(parsed));
            preferences.putBoolean(getCloudDirtyKey(saveKey), false);
            preferences.flush();
            notifySyncStatus(SyncStatus.SYNCED);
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
        if (session.isLoggedIn() && username != null && !username.trim().isEmpty()) {
            return ACCOUNT_SAVE_KEY_PREFIX + username.trim();
        }
        String lastConnected = session.getLastConnectedUsername();
        if (lastConnected != null && !lastConnected.trim().isEmpty()) {
            return ACCOUNT_SAVE_KEY_PREFIX + lastConnected.trim();
        }
        return GUEST_SAVE_KEY;
    }

    /**
     * Loads the active local save slot into {@code currentSaveData} (without modifying a Player)
     * so menus and profile dialogs immediately show the active account or last-connected local save.
     */
    public synchronized void refreshActiveLocalSave() {
        if (Gdx.app == null) {
            currentSaveData = new SaveData();
            return;
        }
        try {
            Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
            String content = preferences.getString(getActiveSaveKey(), null);
            boolean allowLegacyFallback = !AuthSession.getInstance().isLoggedIn()
                    && AuthSession.getInstance().getLastConnectedUsername() == null;
            if ((content == null || content.trim().isEmpty()) && allowLegacyFallback) {
                content = preferences.getString(LEGACY_SAVE_KEY, null);
                if (content == null || content.trim().isEmpty()) {
                    content = readLegacySave();
                }
            }
            if (content == null || content.trim().isEmpty()) {
                currentSaveData = new SaveData();
                return;
            }
            SaveData parsed = parseSaveData(content);
            currentSaveData = (parsed != null && parsed.level >= 1) ? parsed : new SaveData();
        } catch (Exception e) {
            currentSaveData = new SaveData();
        }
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
        notifySyncStatus(SyncStatus.PENDING);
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
        notifySyncStatus(SyncStatus.PENDING);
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
            notifySyncStatus(SyncStatus.SYNCING);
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
                            notifySyncStatus(queuedCloudSave != null || cloudDeleteQueued
                                    ? SyncStatus.PENDING : SyncStatus.SYNCED);
                        } else {
                            System.err.println("[SaveManager] Failed to delete account cloud save: " + errorMessage);
                            notifySyncStatus(SyncStatus.FAILED);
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
        notifySyncStatus(SyncStatus.SYNCING);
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
                        notifySyncStatus(queuedCloudSave != null || cloudDeleteQueued
                                ? SyncStatus.PENDING : SyncStatus.SYNCED);
                    } else {
                        System.err.println("[SaveManager] Failed to sync account save: " + errorMessage);
                        notifySyncStatus(SyncStatus.FAILED);
                    }
                    sendNextCloudRequest();
                }
            }
        });
    }

    public SaveData getCurrentSaveData() {
        return currentSaveData;
    }

    // ── Guest-to-account migration ───────────────────────────────────────────

    public interface MigrationCallback {
        void onComplete(boolean success, String errorMessage);
    }

    public interface SyncCallback {
        void onComplete(boolean synced, String statusMessage);
    }

    /**
     * Synchronizes cloud and local progression immediately after authentication
     * (login or registration). Accounts are strictly separated by Supabase identity:
     * guest or other local saves are never auto-migrated into an authenticated account.
     */
    public synchronized void synchronizeAfterAuth(final SyncCallback callback) {
        if (!AuthSession.getInstance().isLoggedIn() || Gdx.app == null) {
            if (callback != null) {
                runOnGameThread(() -> callback.onComplete(false, "Not logged in."));
            }
            return;
        }

        final String targetUsername = AuthSession.getInstance().getUsername();
        final String targetSaveKey = getActiveSaveKey();
        ScoreTracker.getInstance().onAccountChanged();
        notifySyncStatus(SyncStatus.SYNCING);

        ApiClient.getInstance().loadGameSave(new ApiClient.ApiCallback() {
            @Override
            public void onComplete(boolean success, String responseBody, String errorMessage) {
                synchronized (SaveManager.this) {
                    if (!AuthSession.getInstance().isLoggedIn()
                            || targetUsername == null
                            || !targetUsername.equals(AuthSession.getInstance().getUsername())) {
                        if (callback != null) {
                            callback.onComplete(false, "Active account changed during sync.");
                        }
                        return;
                    }

                    if (success && responseBody != null && !responseBody.trim().isEmpty()) {
                        if (hasUnsyncedAccountSave()) {
                            syncLocalAccountSave();
                            refreshActiveLocalSave();
                            if (callback != null) {
                                callback.onComplete(true, "Syncing offline progress to cloud...");
                            }
                        } else if (importCloudSave(responseBody)) {
                            if (callback != null) {
                                callback.onComplete(true, "Cloud save loaded.");
                            }
                        } else {
                            notifySyncStatus(SyncStatus.FAILED);
                            if (callback != null) {
                                callback.onComplete(false, "Cloud save could not be parsed; using local data.");
                            }
                        }
                    } else if (success) {
                        if (hasUnsyncedAccountSave()) {
                            syncLocalAccountSave();
                            refreshActiveLocalSave();
                            if (callback != null) {
                                callback.onComplete(true, "Uploading local progress to cloud...");
                            }
                            return;
                        }
                        // No cloud save exists for this Supabase account: keep it clean and separate
                        // (do not migrate guest or other accounts' local saves).
                        Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
                        prefs.remove(targetSaveKey);
                        prefs.putBoolean(getCloudDirtyKey(targetSaveKey), false);
                        prefs.flush();
                        currentSaveData = new SaveData();
                        GameManager.getInstance().resetProgress();
                        notifySyncStatus(SyncStatus.SYNCED);
                        if (callback != null) {
                            callback.onComplete(true, "No cloud save yet. Start a new game to begin.");
                        }
                    } else {
                        System.err.println("[SaveManager] Cloud save fetch failed after auth: " + errorMessage);
                        refreshActiveLocalSave();
                        notifySyncStatus(SyncStatus.FAILED);
                        if (callback != null) {
                            callback.onComplete(false,
                                    "Cloud sync failed (" + errorMessage + "); using local save.");
                        }
                    }
                }
            }
        });
    }

    /**
     * Returns the raw JSON of the guest local save, or {@code null} if none exists.
     * Used by the login/registration flow to decide whether to migrate guest progress.
     */
    public synchronized String getGuestSaveJson() {
        if (Gdx.app == null) return null;
        Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
        String content = prefs.getString(GUEST_SAVE_KEY, null);
        if (content == null || content.trim().isEmpty()) {
            content = prefs.getString(LEGACY_SAVE_KEY, null);
        }
        if (content == null || content.trim().isEmpty()) {
            content = readLegacySave();
        }
        if (content == null || content.trim().isEmpty()) return null;
        try {
            SaveData parsed = parseSaveData(content);
            return (parsed != null && parsed.level >= 1) ? content : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Safely migrates a guest save to the currently authenticated account:
     * <ol>
     *   <li>Validates the guest save JSON.</li>
     *   <li>Uploads it to {@code PUT /api/game-save} first.</li>
     *   <li>Only after a successful server response, imports it into the account-specific
     *       local preferences and marks it {@link SyncStatus#SYNCED}.</li>
     *   <li>On failure, retains the guest save untouched and marks {@link SyncStatus#FAILED}.</li>
     * </ol>
     * Only call this AFTER confirming the account has no existing cloud save.
     */
    public synchronized void migrateGuestSaveToAccount(String guestSaveJson, final MigrationCallback callback) {
        if (!AuthSession.getInstance().isLoggedIn() || Gdx.app == null) {
            if (callback != null) {
                runOnGameThread(() -> callback.onComplete(false, "Not logged in"));
            }
            return;
        }
        if (guestSaveJson == null || guestSaveJson.trim().isEmpty()) {
            if (callback != null) {
                runOnGameThread(() -> callback.onComplete(false, "No guest save to migrate"));
            }
            return;
        }

        final String normalizedJson;
        final String targetUsername = AuthSession.getInstance().getUsername();
        try {
            SaveData parsed = parseSaveData(guestSaveJson);
            if (parsed == null || parsed.level < 1) {
                throw new IllegalArgumentException("Invalid guest save data");
            }
            normalizedJson = json.toJson(parsed);
        } catch (Exception e) {
            if (callback != null) {
                runOnGameThread(() -> callback.onComplete(false, "Invalid guest save data"));
            }
            return;
        }

        notifySyncStatus(SyncStatus.SYNCING);
        ApiClient.getInstance().saveGameSave(normalizedJson, new ApiClient.ApiCallback() {
            @Override
            public void onComplete(boolean success, String responseBody, String errorMessage) {
                synchronized (SaveManager.this) {
                    if (!AuthSession.getInstance().isLoggedIn()
                            || targetUsername == null
                            || !targetUsername.equals(AuthSession.getInstance().getUsername())) {
                        notifySyncStatus(SyncStatus.FAILED);
                        if (callback != null) {
                            callback.onComplete(false, "Active account changed during migration");
                        }
                        return;
                    }

                    if (success) {
                        boolean imported = importCloudSave(normalizedJson);
                        if (imported) {
                            System.out.println("[SaveManager] Guest save migrated and synced to account " + targetUsername);
                            if (callback != null) {
                                callback.onComplete(true, null);
                            }
                        } else {
                            notifySyncStatus(SyncStatus.FAILED);
                            if (callback != null) {
                                callback.onComplete(false, "Failed to save migrated progression locally");
                            }
                        }
                    } else {
                        System.err.println("[SaveManager] Guest migration upload failed: " + errorMessage);
                        notifySyncStatus(SyncStatus.FAILED);
                        if (callback != null) {
                            callback.onComplete(false, errorMessage);
                        }
                    }
                }
            }
        });
    }

    /** Marks the current sync status as {@link SyncStatus#SYNCING} (e.g. during cloud download). */
    public synchronized void markSyncing() {
        notifySyncStatus(SyncStatus.SYNCING);
    }

    /** Marks the current sync status as {@link SyncStatus#SYNCED}. */
    public synchronized void markSynced() {
        notifySyncStatus(SyncStatus.SYNCED);
    }

    /** Marks the current sync status as {@link SyncStatus#FAILED}. */
    public synchronized void markSyncFailed() {
        notifySyncStatus(SyncStatus.FAILED);
    }

    /**
     * Restores the pending sync status from persisted preferences on app startup.
     * Call this after a session is successfully restored so PENDING survives app restarts.
     */
    public synchronized void restoreSyncStatusFromPrefs() {
        if (Gdx.app == null || !AuthSession.getInstance().isLoggedIn()) return;
        String saveKey = getActiveSaveKey();
        boolean dirty = Gdx.app.getPreferences(PREFERENCES_NAME).getBoolean(getCloudDirtyKey(saveKey), false);
        notifySyncStatus(dirty ? SyncStatus.PENDING : SyncStatus.SYNCED);
    }

    /**
     * Clears transient in-memory sync queue and save cache on logout so no
     * account-specific state leaks into guest mode or another account.
     */
    public synchronized void onLogout() {
        currentSaveData = new SaveData();
        queuedCloudSave = null;
        queuedCloudSaveOwner = null;
        queuedCloudSaveKey = null;
        cloudDeleteQueued = false;
        cloudDeleteOwner = null;
        cloudDeleteKey = null;
        GameManager.getInstance().resetProgress();
        ScoreTracker.getInstance().onAccountChanged();
        notifySyncStatus(SyncStatus.SYNCED);
    }
}
