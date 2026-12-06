package com.Blasphemeows.core;

import static org.junit.jupiter.api.Assertions.*;

import com.Blasphemeows.combat.GreatswordAttackStrategy;
import com.Blasphemeows.enemy.TempleMonk;
import com.Blasphemeows.model.PlayerAttributes;
import com.Blasphemeows.net.AuthSession;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.score.ScoreTracker;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.net.HttpStatus;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SaveManagerSyncTest {

    private Map<String, InMemoryPreferences> prefsStore;
    private HttpHandler httpHandler;
    private List<SaveManager.SyncStatus> statusHistory;

    @FunctionalInterface
    interface HttpHandler {
        void handle(Net.HttpRequest request, Net.HttpResponseListener listener);
    }

    @BeforeEach
    void setUp() {
        prefsStore = new HashMap<>();
        statusHistory = new ArrayList<>();
        httpHandler = (req, listener) -> listener.failed(new RuntimeException("Unexpected HTTP call: " + req.getMethod() + " " + req.getUrl()));

        Gdx.app = (Application) Proxy.newProxyInstance(
                Application.class.getClassLoader(),
                new Class<?>[]{Application.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getPreferences":
                            String name = (String) args[0];
                            return prefsStore.computeIfAbsent(name, k -> new InMemoryPreferences());
                        case "postRunnable":
                            ((Runnable) args[0]).run();
                            return null;
                        default:
                            return null;
                    }
                });

        Gdx.net = (Net) Proxy.newProxyInstance(
                Net.class.getClassLoader(),
                new Class<?>[]{Net.class},
                (proxy, method, args) -> {
                    if ("sendHttpRequest".equals(method.getName())) {
                        httpHandler.handle((Net.HttpRequest) args[0], (Net.HttpResponseListener) args[1]);
                    }
                    return null;
                });

        Gdx.files = (Files) Proxy.newProxyInstance(
                Files.class.getClassLoader(),
                new Class<?>[]{Files.class},
                (proxy, method, args) -> {
                    if ("local".equals(method.getName())) {
                        return new FileHandle((String) args[0]) {
                            @Override
                            public boolean exists() {
                                return false;
                            }
                        };
                    }
                    return null;
                });

        AuthSession.getInstance().clearAllHistory();
        SaveManager.getInstance().onLogout();
        ScoreTracker.getInstance().reset();
        SaveManager.getInstance().setSyncStatusListener(statusHistory::add);
    }

    @AfterEach
    void tearDown() {
        SaveManager.getInstance().setSyncStatusListener(null);
        AuthSession.getInstance().clearAllHistory();
        SaveManager.getInstance().onLogout();
        ScoreTracker.getInstance().reset();
    }

    @Test
    void importCloudSaveValidatesAndPreservesAllFields() {
        AuthSession.getInstance().set("jwt-alice", "alice");

        String cloudJson = "{"
                + "\"level\":6,"
                + "\"currentXP\":250,"
                + "\"attributePoints\":3,"
                + "\"vitality\":15,"
                + "\"strength\":18,"
                + "\"endurance\":13,"
                + "\"agility\":12,"
                + "\"equippedWeapon\":\"GREATSWORD\","
                + "\"unlockedAbilities\":[\"DASH\",\"GLACIAL_ORB\"],"
                + "\"completedRegions\":[\"FORGOTTEN_TEMPLE\"],"
                + "\"lastCheckpointId\":\"ashen_foundry_checkpoint\","
                + "\"lastCheckpointRegion\":\"ASHEN_FOUNDRY\","
                + "\"respawnX\":90,"
                + "\"respawnY\":80,"
                + "\"continueCheckpointId\":\"ashen_foundry_checkpoint\","
                + "\"continueCheckpointRegion\":\"ASHEN_FOUNDRY\","
                + "\"continueRespawnX\":90,"
                + "\"continueRespawnY\":80"
                + "}";

        assertTrue(SaveManager.getInstance().importCloudSave(cloudJson));
        assertEquals(SaveManager.SyncStatus.SYNCED, SaveManager.getInstance().getSyncStatus());
        assertFalse(SaveManager.getInstance().hasUnsyncedAccountSave());
        assertTrue(SaveManager.getInstance().hasSaveFile());

        SaveData data = SaveManager.getInstance().getCurrentSaveData();
        assertEquals(6, data.level);
        assertEquals(250, data.currentXP);
        assertEquals(12, data.agility);
        assertEquals("GREATSWORD", data.equippedWeapon);
        assertTrue(data.unlockedAbilities.contains("GLACIAL_ORB"));
        assertTrue(data.completedRegions.contains("FORGOTTEN_TEMPLE"));
        assertEquals("ASHEN_FOUNDRY", data.continueCheckpointRegion);

        // Invalid JSON must be rejected without clobbering valid imported data
        assertFalse(SaveManager.getInstance().importCloudSave("{bad json"));
        assertFalse(SaveManager.getInstance().importCloudSave("{\"level\":0}"));
        assertEquals(6, SaveManager.getInstance().getCurrentSaveData().level);
    }

    @Test
    void importCloudSaveMigratesLegacyDexterityFieldToAgility() {
        AuthSession.getInstance().set("jwt-alice", "alice");

        String legacyJson = "{"
                + "\"level\":4,"
                + "\"vitality\":11,"
                + "\"strength\":12,"
                + "\"endurance\":13,"
                + "\"dexterity\":15"
                + "}";

        assertTrue(SaveManager.getInstance().importCloudSave(legacyJson));
        SaveData data = SaveManager.getInstance().getCurrentSaveData();
        assertEquals(4, data.level);
        assertEquals(15, data.agility);
    }

    @Test
    void loginWithExistingCloudSaveImportsCloudAndNeverOverwritesWithGuestSave() {
        // Guest has local save at level 2
        AuthSession.getInstance().enterGuestMode();
        prefsStore.computeIfAbsent("com.blasphemeows.game.save", k -> new InMemoryPreferences())
                .putString("saveData.guest", "{\"level\":2,\"equippedWeapon\":\"SWORD\"}");

        // User logs in as alice who has level 9 in cloud
        AuthSession.getInstance().set("jwt-alice", "alice");
        List<String> methodsCalled = new ArrayList<>();
        httpHandler = (req, listener) -> {
            methodsCalled.add(req.getMethod() + " " + req.getUrl());
            if ("GET".equals(req.getMethod())) {
                listener.handleHttpResponse(response(200, "{\"level\":9,\"equippedWeapon\":\"SPEAR\"}"));
            }
        };

        AtomicReference<Boolean> syncedRef = new AtomicReference<>();
        SaveManager.getInstance().synchronizeAfterAuth((synced, msg) -> syncedRef.set(synced));

        assertTrue(Boolean.TRUE.equals(syncedRef.get()));
        assertEquals(1, methodsCalled.size());
        assertTrue(methodsCalled.get(0).startsWith("GET "));
        assertEquals(9, SaveManager.getInstance().getCurrentSaveData().level);
        assertEquals("SPEAR", SaveManager.getInstance().getCurrentSaveData().equippedWeapon);
        assertEquals(SaveManager.SyncStatus.SYNCED, SaveManager.getInstance().getSyncStatus());
        // Guest save remains intact
        assertNotNull(SaveManager.getInstance().getGuestSaveJson());
    }

    @Test
    void loginWithNoCloudSaveStartsFreshAndNeverMigratesGuestOrOtherLocalSave() {
        // Guest has local save at level 4
        AuthSession.getInstance().enterGuestMode();
        prefsStore.computeIfAbsent("com.blasphemeows.game.save", k -> new InMemoryPreferences())
                .putString("saveData.guest", "{\"level\":4,\"equippedWeapon\":\"GREATSWORD\"}");

        // New Supabase account logs in with empty cloud (HTTP 204)
        AuthSession.getInstance().set("jwt-newuser", "newuser");
        List<String> uploadedBodies = new ArrayList<>();
        httpHandler = (req, listener) -> {
            if ("GET".equals(req.getMethod())) {
                listener.handleHttpResponse(response(204, ""));
            } else if ("PUT".equals(req.getMethod())) {
                uploadedBodies.add(req.getContent());
                listener.handleHttpResponse(response(200, req.getContent()));
            }
        };

        AtomicReference<Boolean> syncedRef = new AtomicReference<>();
        SaveManager.getInstance().synchronizeAfterAuth((synced, msg) -> syncedRef.set(synced));

        assertTrue(Boolean.TRUE.equals(syncedRef.get()));
        assertTrue(uploadedBodies.isEmpty(), "Guest save must never be auto-migrated/uploaded to a new account");
        assertFalse(SaveManager.getInstance().hasSaveFile(), "New Supabase account with no cloud save must start fresh");
        assertEquals(1, SaveManager.getInstance().getCurrentSaveData().level);
        assertFalse(SaveManager.getInstance().hasUnsyncedAccountSave());
        assertEquals(SaveManager.SyncStatus.SYNCED, SaveManager.getInstance().getSyncStatus());
    }

    @Test
    void localGuestModeLoadsFromLastConnectedAccountWithoutMarkingCloudDirty() {
        // Account alice connects and loads level 7 from Supabase
        AuthSession.getInstance().set("jwt-alice", "alice");
        assertTrue(SaveManager.getInstance().importCloudSave("{\"level\":7,\"equippedWeapon\":\"SPEAR\"}"));

        // User logs out and enters Guest Mode (offline)
        AuthSession.getInstance().clear();
        SaveManager.getInstance().onLogout();
        AuthSession.getInstance().enterGuestMode();
        SaveManager.getInstance().refreshActiveLocalSave();

        assertEquals("alice", AuthSession.getInstance().getLastConnectedUsername());
        assertTrue(SaveManager.getInstance().hasSaveFile(), "Guest/local mode should load from last connected account");
        Player player = new Player(new PlayerAttributes(10, 10, 10, 10), new GreatswordAttackStrategy());
        assertTrue(SaveManager.getInstance().loadGame(player));
        assertEquals(7, player.getAttributes().getLevel());

        // Saving locally in Guest Mode updates local save without marking cloudDirty or touching Supabase
        player.getAttributes().setLevel(8);
        assertTrue(SaveManager.getInstance().saveGame(player, null));

        // When bob (another Supabase account) logs in with empty cloud, he starts completely fresh
        AuthSession.getInstance().set("jwt-bob", "bob");
        httpHandler = (req, listener) -> {
            if ("GET".equals(req.getMethod())) {
                listener.handleHttpResponse(response(204, ""));
            }
        };
        AtomicReference<Boolean> bobSynced = new AtomicReference<>();
        SaveManager.getInstance().synchronizeAfterAuth((synced, msg) -> bobSynced.set(synced));
        assertTrue(Boolean.TRUE.equals(bobSynced.get()));
        assertFalse(SaveManager.getInstance().hasSaveFile(), "Bob must not inherit alice's local save");
        assertEquals("bob", AuthSession.getInstance().getLastConnectedUsername());

        // When alice logs back in online, cloudDirty is still false so Supabase remains authoritative
        AuthSession.getInstance().set("jwt-alice", "alice");
        assertFalse(SaveManager.getInstance().hasUnsyncedAccountSave(),
                "Guest-mode local edits must not mark alice's account cloudDirty");
    }

    @Test
    void scoreTrackerIsolatesPendingAndRunScoresPerAccountAndGuest() {
        TempleMonk enemy = new TempleMonk(0f, 0f);

        // Earn score in Guest Mode
        AuthSession.getInstance().enterGuestMode();
        ScoreTracker.getInstance().onAccountChanged();
        ScoreTracker.getInstance().addKill(enemy);
        ScoreTracker.getInstance().finalizeRunScore();
        long guestScore = ScoreTracker.getInstance().getPendingScore();
        assertTrue(guestScore > 0L);

        // Log in as alice -> must NOT inherit guest score
        AuthSession.getInstance().set("jwt-alice", "alice");
        ScoreTracker.getInstance().onAccountChanged();
        assertEquals(0L, ScoreTracker.getInstance().getTotalUnsubmittedScore(),
                "Guest score must never migrate to an authenticated account");

        // Earn score as alice
        ScoreTracker.getInstance().addKill(enemy);
        ScoreTracker.getInstance().addKill(enemy);
        ScoreTracker.getInstance().finalizeRunScore();
        long aliceScore = ScoreTracker.getInstance().getPendingScore();
        assertEquals(guestScore * 2, aliceScore);

        // Switch to bob -> bob has 0 score, not alice's score
        AuthSession.getInstance().set("jwt-bob", "bob");
        ScoreTracker.getInstance().onAccountChanged();
        assertEquals(0L, ScoreTracker.getInstance().getTotalUnsubmittedScore(),
                "Alice's score must never leak into bob's account");

        // Switch back to alice -> alice's own pending score is preserved
        AuthSession.getInstance().set("jwt-alice", "alice");
        ScoreTracker.getInstance().onAccountChanged();
        assertEquals(aliceScore, ScoreTracker.getInstance().getPendingScore());
    }

    @Test
    void networkErrorOnLoginDoesNotTreatAsEmptyCloudSave() {
        AuthSession.getInstance().enterGuestMode();
        prefsStore.computeIfAbsent("com.blasphemeows.game.save", k -> new InMemoryPreferences())
                .putString("saveData.guest", "{\"level\":5}");

        AuthSession.getInstance().set("jwt-alice", "alice");
        httpHandler = (req, listener) -> listener.failed(new RuntimeException("Offline"));

        AtomicReference<Boolean> syncedRef = new AtomicReference<>();
        SaveManager.getInstance().synchronizeAfterAuth((synced, msg) -> syncedRef.set(synced));

        assertFalse(Boolean.TRUE.equals(syncedRef.get()));
        assertEquals(SaveManager.SyncStatus.FAILED, SaveManager.getInstance().getSyncStatus());
        // Must NOT have migrated guest save or overwritten account slot
        assertFalse(SaveManager.getInstance().hasSaveFile());
    }

    @Test
    void saveGamePreservesPendingOnFailureAndRestoresAcrossRestart() {
        AuthSession.getInstance().set("jwt-alice", "alice");
        httpHandler = (req, listener) -> listener.failed(new RuntimeException("Network down"));

        Player player = new Player(new PlayerAttributes(10, 10, 10, 10), new GreatswordAttackStrategy());
        assertTrue(SaveManager.getInstance().saveGame(player, null));

        assertEquals(SaveManager.SyncStatus.FAILED, SaveManager.getInstance().getSyncStatus());
        assertTrue(SaveManager.getInstance().hasUnsyncedAccountSave());

        // Simulate app restart: reset in-memory state, restore session & sync status from prefs
        SaveManager.getInstance().onLogout();
        AuthSession.getInstance().set("jwt-alice", "alice");
        SaveManager.getInstance().restoreSyncStatusFromPrefs();
        assertEquals(SaveManager.SyncStatus.PENDING, SaveManager.getInstance().getSyncStatus());
    }

    @Test
    void switchingAccountsIsolatesLocalSaves() {
        AuthSession.getInstance().set("jwt-alice", "alice");
        assertTrue(SaveManager.getInstance().importCloudSave("{\"level\":10,\"equippedWeapon\":\"SPEAR\"}"));
        assertEquals(10, SaveManager.getInstance().getCurrentSaveData().level);

        AuthSession.getInstance().clear();
        SaveManager.getInstance().onLogout();

        AuthSession.getInstance().set("jwt-bob", "bob");
        assertFalse(SaveManager.getInstance().hasSaveFile());
        assertTrue(SaveManager.getInstance().importCloudSave("{\"level\":2,\"equippedWeapon\":\"SWORD\"}"));
        assertEquals(2, SaveManager.getInstance().getCurrentSaveData().level);

        // Switch back to alice -> her local save is still level 10
        AuthSession.getInstance().clear();
        SaveManager.getInstance().onLogout();
        AuthSession.getInstance().set("jwt-alice", "alice");
        assertTrue(SaveManager.getInstance().hasSaveFile());
        Player player = new Player(new PlayerAttributes(10, 10, 10, 10), new GreatswordAttackStrategy());
        assertTrue(SaveManager.getInstance().loadGame(player));
        assertEquals(10, SaveManager.getInstance().getCurrentSaveData().level);
    }

    private static Net.HttpResponse response(final int statusCode, final String body) {
        return new Net.HttpResponse() {
            @Override public byte[] getResult() { return body.getBytes(); }
            @Override public String getResultAsString() { return body; }
            @Override public java.io.InputStream getResultAsStream() { return null; }
            @Override public HttpStatus getStatus() { return new HttpStatus(statusCode); }
            @Override public String getHeader(String name) { return null; }
            @Override public Map<String, List<String>> getHeaders() { return Map.of(); }
        };
    }

    private static class InMemoryPreferences implements Preferences {
        private final Map<String, Object> data = new HashMap<>();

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
        @Override public Map<String, ?> get() { return new HashMap<>(data); }
        @Override public boolean contains(String key) { return data.containsKey(key); }
        @Override public void clear() { data.clear(); }
        @Override public void remove(String key) { data.remove(key); }
        @Override public void flush() {}
    }
}
