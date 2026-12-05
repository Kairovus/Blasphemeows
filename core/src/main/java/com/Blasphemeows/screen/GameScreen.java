package com.Blasphemeows.screen;

import com.Blasphemeows.Main;
import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.combat.SwordAttackStrategy;
import com.Blasphemeows.command.InputHandler;
import com.Blasphemeows.core.Checkpoint;
import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.core.SaveData;
import com.Blasphemeows.core.SaveManager;
import com.Blasphemeows.enemy.DivingHarpy;
import com.Blasphemeows.enemy.boss.BossEnemy;
import com.Blasphemeows.enemy.boss.FallenAbbotBoss;
import com.Blasphemeows.enemy.ai.ComboAction;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.FlameBlastAction;
import com.Blasphemeows.enemy.ai.LeapSlamAction;
import com.Blasphemeows.enemy.boss.BossObserver;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.enemy.ShieldBulwark;
import com.Blasphemeows.enemy.ShurikenNinja;
import com.Blasphemeows.enemy.TempleMonk;
import com.Blasphemeows.enemy.TrainingDummy;
import com.Blasphemeows.enemy.factory.AshenFoundryEnemyFactory;
import com.Blasphemeows.enemy.factory.EnemyFactory;
import com.Blasphemeows.enemy.factory.ForgottenTempleEnemyFactory;
import com.Blasphemeows.enemy.factory.HollowAltarsEnemyFactory;
import com.Blasphemeows.enemy.factory.OvergrownSpireEnemyFactory;
import com.Blasphemeows.enemy.factory.TutorialHubEnemyFactory;
import com.Blasphemeows.model.AttributeType;
import com.Blasphemeows.model.PlayerAttributes;
import com.Blasphemeows.net.ApiClient;
import com.Blasphemeows.net.AuthSession;
import com.Blasphemeows.observer.CombatLogObserver;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.score.ScoreTracker;
import com.Blasphemeows.state.AttackState;
import com.Blasphemeows.state.ComboRecoveryState;
import com.Blasphemeows.state.DashState;
import com.Blasphemeows.state.JumpState;
import com.Blasphemeows.state.MoveState;
import com.Blasphemeows.state.PlayerState;
import com.Blasphemeows.state.RootedState;
import com.Blasphemeows.state.SeismicSlamState;
import com.Blasphemeows.systems.AssetManager;
import com.Blasphemeows.systems.ProjectileSprites;
import com.Blasphemeows.ui.NotificationPopup;
import com.Blasphemeows.world.ArenaMapManager;
import com.Blasphemeows.world.HubMapManager;
import com.Blasphemeows.world.ParallaxBackground;
import com.Blasphemeows.world.Platform;
import com.Blasphemeows.world.RegionPortal;
import com.Blasphemeows.world.Terrain;
import com.Blasphemeows.world.UpgradeStation;
import com.Blasphemeows.world.WeaponStation;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Active gameplay screen managing world updates, Tiled Main Hub, combat
 * regions,
 * checkpoints, notification popups, HUD, and pause navigation.
 */
public class GameScreen extends ScreenAdapter {
    private final Main game;
    private final SpriteBatch batch;
    private final ShapeRenderer shapeRenderer;
    private final BitmapFont font;
    private final Skin skin;

    private final OrthographicCamera worldCamera;
    private final OrthographicCamera uiCamera;

    private final Player player;
    private final InputHandler inputHandler;
    private final HubMapManager hubMapManager;
    private final Map<GameManager.Region, ArenaMapManager> arenaMaps = new EnumMap<GameManager.Region, ArenaMapManager>(
            GameManager.Region.class);
    private final Map<GameManager.Region, ParallaxBackground> regionBackgrounds = new EnumMap<GameManager.Region, ParallaxBackground>(
            GameManager.Region.class);
    private ArenaMapManager activeArenaMap;
    private final NotificationPopup notificationPopup;
    private final Stage pauseStage;
    private final Stage checkpointStage;
    private Dialog checkpointDialog;

    private EnemyFactory currentEnemyFactory;
    private boolean debugRender = false;
    private boolean paused = false;
    private float playerAnimTime;
    // Waktu & kunci animasi per musuh, supaya animasi non-loop (serang/dash/guling) mulai dari frame 0
    private final Map<Enemy, String> enemyLastAnimMap = new HashMap<Enemy, String>();
    private final Map<Enemy, Float> enemyAnimTimeMap = new HashMap<Enemy, Float>();
    private final Map<Enemy, Float> enemyPrevXMap = new HashMap<Enemy, Float>();

    // Skala sprite Corrupted Monk. Semua animasi (idle/walk/attack/dash) memakai sel yang sama (276x208).
    private static final float MONK_SCALE = 0.66f;
    // Jarak (px sprite asli) dari garis kaki ke tepi bawah sel sprite.
    private static final float MONK_FEET_PAD = 12f;
    // Sprite idle monk di sheet-nya sedikit lebih kecil dari sheet walk, jadi di-zoom supaya kepalanya
    // sama besar dengan saat jalan (acuan = walk). Kalau masih beda, ubah angka ini (1.1 = +10%).
    private static final float MONK_IDLE_SCALE_MULT = 1.1f;
    // Posisi tengah badan (px sel asli, sprite menghadap kanan) untuk menyamakan posisi horizontal idle vs walk.
    private static final float MONK_WALK_BODY_CX = 146f;
    private static final float MONK_IDLE_BODY_CX = 150f;
    // Skala sprite Bull Ninja (Shadow Ninja). Idle/attack/roll/run memakai sel yang sama (92x76).
    private static final float NINJA_SCALE = 1.1f;
    private static final float NINJA_FEET_PAD = 4f;
    // Skala sprite Diving Harpy (semua frame memakai sel yang sama).
    private static final float HARPY_SCALE = 0.42f;
    // Titik pusat badan harpy di dalam sel (px sprite asli, dari kiri-atas sel); ditempel ke tengah hitbox 36x36.
    private static final float HARPY_BODY_CX = 135f;
    private static final float HARPY_BODY_CY = 94f;
    // Skala sprite Fallen Abbot (sel 384x384 -> tampil 192 px) dan jarak kaki ke tepi bawah sel.
    private static final float ABBOT_SCALE = 0.5f;
    private static final float ABBOT_FEET_PAD = 24f;
    // true = pakai sheet jalan (FallenAbbot_Walk.png). false = idle + langkah berat dari kode (cadangan).
    private static final boolean ABBOT_USE_WALK_SHEET = true;
    // Sisa tubuh boss yang kalah: animasi roboh lalu memudar (boss sendiri sudah dihapus dari daftar musuh)
    private boolean abbotCorpseActive;
    private float abbotCorpseTime;
    private float abbotCorpseCenterX;
    private float abbotCorpseY;
    private boolean abbotCorpseFacingRight;
    private static final float ABBOT_DEATH_HOLD = 1.6f;
    private static final float ABBOT_DEATH_FADE = 1.2f;
    // VFX: ledakan saat Meteor Drop mendarat {x tengah, y tanah, waktu}
    private final List<float[]> abbotImpacts = new ArrayList<float[]>();
    private boolean abbotWasLanding;
    private static final float VFX_PILLAR_SCALE = 0.8f;
    private static final float VFX_IMPACT_SCALE = 0.8f;
    private String lastAnimKey = "";

    // World entities
    private final List<Enemy> activeEnemies = new ArrayList<Enemy>();
    private final List<Enemy> spawnedEnemyBuffer = new ArrayList<Enemy>();

    // ---- Regional boss ----
    private BossEnemy activeBoss;
    private String bossBannerText;
    private float bossBannerTimer;
    // Observer Pattern: GameScreen mendengarkan kejadian boss untuk HUD, kunci arena, dan hadiah wilayah
    private final BossObserver bossObserver = new BossObserver() {
        @Override
        public void onBossAwakened(BossEnemy boss) {
            showBossBanner(boss.getName().toUpperCase());
            player.getAttributes().notifyCombatLog(boss.getName() + " awakens!");
        }

        @Override
        public void onBossPhaseChanged(BossEnemy boss, int phaseNumber, String phaseName) {
            if (phaseNumber > 1) {
                showBossBanner(phaseName);
            }
            player.getAttributes().notifyCombatLog(boss.getName() + " - " + phaseName);
        }

        @Override
        public void onBossStaggered(BossEnemy boss) {
            player.getAttributes().notifyCombatLog(boss.getName() + " is staggered! Strike now!");
        }

        @Override
        public void onBossDefeated(BossEnemy boss) {
            onRegionBossDefeated(boss);
        }
    };
    private final List<Projectile> activeWorldProjectiles = new ArrayList<Projectile>();
    private final List<RegionPortal> activePortals = new ArrayList<RegionPortal>();
    private final List<Platform> activePlatforms = new ArrayList<Platform>();
    private final List<Terrain> activeTerrains = new ArrayList<Terrain>();
    private final List<Checkpoint> activeCheckpoints = new ArrayList<Checkpoint>();
    private final List<WeaponStation> activeWeaponStations = new ArrayList<WeaponStation>();
    private UpgradeStation upgradeStation;
    private TrainingDummy hubTrainingDummy;

    private float hubSpawnX;
    private float hubSpawnY;

    private static final float DEFAULT_ARENA_MIN_X = 0f;
    private static final float DEFAULT_ARENA_MAX_X = 1600f;

    private Checkpoint lastActivatedCheckpoint;
    private final List<String> recentLogs = new ArrayList<String>();
    private final float groundY = 80f;
    private float activeGroundY = 80f;

    public GameScreen(Main game, boolean continueSave) {
        this.game = game;
        this.batch = game.getBatch();
        this.shapeRenderer = game.getShapeRenderer();
        this.font = game.getFont();
        this.skin = game.getSkin();

        this.worldCamera = new OrthographicCamera();
        this.worldCamera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        this.uiCamera = new OrthographicCamera();
        this.uiCamera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        PlayerAttributes attributes = new PlayerAttributes(10, 10, 10, 10);
        this.player = new Player(attributes, new SwordAttackStrategy());
        this.player.setGroundY(groundY);
        this.player.setY(groundY);

        this.notificationPopup = new NotificationPopup();

        attributes.registerObserver(new CombatLogObserver() {
            @Override
            public void onCombatLog(String message) {
                super.onCombatLog(message);
                recentLogs.add(message);
                if (recentLogs.size() > 7) {
                    recentLogs.remove(0);
                }
            }

            @Override
            public void onAbilityUnlocked(GameManager.Ability ability) {
                super.onAbilityUnlocked(ability);
                if (ability != null) {
                    notificationPopup.showAbilityUnlocked(ability.getAbilityName());
                }
            }
        });

        this.inputHandler = new InputHandler();
        this.inputHandler.setInteractionHandler(new com.Blasphemeows.command.InteractCommand.InteractionHandler() {
            @Override
            public void onInteract(Player p) {
                handleContextualInteraction();
            }
        });

        this.hubMapManager = new HubMapManager(batch);
        initArenaMaps();
        initRegionBackgrounds();
        this.pauseStage = buildPauseStage();
        this.checkpointStage = new Stage(new ScreenViewport(), batch);

        boolean loaded = continueSave && SaveManager.getInstance().loadGame(player);
        if (loaded) {
            SaveData save = SaveManager.getInstance().getCurrentSaveData();
            boolean hasContinueCheckpoint = save.continueCheckpointRegion != null;
            String savedRegionName = hasContinueCheckpoint
                    ? save.continueCheckpointRegion
                    : save.lastCheckpointRegion;
            float savedRespawnX = hasContinueCheckpoint ? save.continueRespawnX : save.respawnX;
            float savedRespawnY = hasContinueCheckpoint ? save.continueRespawnY : save.respawnY;

            GameManager.Region savedRegion = GameManager.Region.TUTORIAL_HUB;
            boolean invalidSavedRegion = false;
            try {
                savedRegion = GameManager.Region.valueOf(savedRegionName);
            } catch (IllegalArgumentException | NullPointerException e) {
                invalidSavedRegion = true;
                player.getAttributes().notifyCombatLog("Saved checkpoint was invalid; loaded the Main Hub instead.");
            }
            GameManager.Region lastRegion = null;
            try {
                lastRegion = GameManager.Region.valueOf(save.lastCheckpointRegion);
            } catch (IllegalArgumentException | NullPointerException e) {
                player.getAttributes()
                        .notifyCombatLog("Saved regional checkpoint was invalid; travel history was cleared.");
            }
            if (lastRegion != null && lastRegion != GameManager.Region.TUTORIAL_HUB) {
                Checkpoint restored = new Checkpoint(
                        save.lastCheckpointId != null ? save.lastCheckpointId
                                : lastRegion.name().toLowerCase() + "_checkpoint",
                        lastRegion.getDisplayName() + " Sanctuary",
                        lastRegion,
                        save.respawnX - 20f,
                        save.respawnY,
                        40f,
                        68f);
                restored.setRespawnPosition(save.respawnX, save.respawnY);
                restored.setActivated(true);
                lastActivatedCheckpoint = restored;
            }
            setRegion(savedRegion);
            if (savedRegion == GameManager.Region.TUTORIAL_HUB) {
                player.setX(hubMapManager.getCheckpointSpawnX());
                player.setY(hubMapManager.getCheckpointSpawnY());
            } else if (invalidSavedRegion) {
                player.setX(hubMapManager.getCheckpointSpawnX());
                player.setY(hubMapManager.getCheckpointSpawnY());
            } else {
                player.setX(savedRespawnX);
                player.setY(savedRespawnY);
            }
        } else {
            setRegion(GameManager.Region.TUTORIAL_HUB);
        }
        snapCameraToPlayer();
    }

    private void initArenaMaps() {
        loadArenaMap(GameManager.Region.FORGOTTEN_TEMPLE, "maps/forgotten_temple.tmx");
        loadArenaMap(GameManager.Region.ASHEN_FOUNDRY, "maps/ashen_foundry.tmx");
        loadArenaMap(GameManager.Region.OVERGROWN_SPIRE, "maps/overgrown_spire.tmx");
        loadArenaMap(GameManager.Region.HOLLOW_ALTARS, "maps/hollow_altars.tmx");
    }

    private void loadArenaMap(GameManager.Region region, String mapPath) {
        if (Gdx.files == null || !Gdx.files.internal(mapPath).exists()) {
            return;
        }
        ArenaMapManager previous = arenaMaps.remove(region);
        if (previous != null) {
            previous.dispose();
        }
        try {
            arenaMaps.put(region, new ArenaMapManager(region, mapPath, batch));
        } catch (Exception e) {
            Gdx.app.error("GameScreen", "Failed to load arena Tiled map: " + mapPath, e);
        }
    }

    private void initRegionBackgrounds() {
        registerRegionBackground(GameManager.Region.FORGOTTEN_TEMPLE, "forgotten_temple", 0.104f);
        registerRegionBackground(GameManager.Region.ASHEN_FOUNDRY, "ashen_foundry", 0.104f);
        registerRegionBackground(GameManager.Region.OVERGROWN_SPIRE, "overgrown_spire", 0.104f);
        registerRegionBackground(GameManager.Region.HOLLOW_ALTARS, "hollow_altars", 0.104f);
    }

    private void registerRegionBackground(GameManager.Region region, String folder, float groundLineFraction) {
        String l1 = "backgrounds/" + folder + "/layer1_background.png";
        String l2 = "backgrounds/" + folder + "/layer2_midground.png";
        String l3 = "backgrounds/" + folder + "/layer3_frontground.png";
        ParallaxBackground bg = new ParallaxBackground(groundLineFraction, 540f);
        if (Gdx.files != null
                && Gdx.files.internal(l1).exists()
                && Gdx.files.internal(l2).exists()
                && Gdx.files.internal(l3).exists()) {
            bg.addLayer(l1, 0.15f, 0.20f, -408f, true)
                    .addLayer(l2, 0.45f, 0.60f, -264f, false)
                    .addLayer(l3, 1.00f, 1.00f, 0f, false);
        } else {
            bg.addLayer("backgrounds/" + folder + "/background.png", 1.00f, 1.00f, 0f, true);
        }
        if (bg.hasLayers()) {
            regionBackgrounds.put(region, bg);
        }
    }

    private Stage buildPauseStage() {
        Stage stage = new Stage(new ScreenViewport(), batch);
        Table root = new Table(skin);
        root.setFillParent(true);
        stage.addActor(root);

        Table panel = new Table(skin);
        panel.setBackground("window");
        panel.pad(26f);

        Label.LabelStyle titleStyle = new Label.LabelStyle(skin.getFont("window"), Color.GOLD);
        Label title = new Label("PAUSED", titleStyle);
        Label identity = new Label("Account: " + AuthSession.getInstance().getDisplayIdentity(), skin, "white");

        TextButton resumeBtn = new TextButton("Resume", skin);
        TextButton saveBtn = new TextButton("Save Progress", skin);
        TextButton menuBtn = new TextButton("Save & Main Menu", skin);

        panel.add(title).padBottom(8f).row();
        panel.add(identity).padBottom(16f).row();
        panel.add(resumeBtn).width(240f).height(36f).padBottom(8f).row();
        panel.add(saveBtn).width(240f).height(36f).padBottom(8f).row();
        panel.add(menuBtn).width(240f).height(36f).row();

        root.add(panel).center();

        resumeBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                setPaused(false);
            }
        });

        saveBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                SaveManager.getInstance().saveGame(player, null);
                notificationPopup.show("PROGRESS SAVED", "Local save updated", Color.LIME);
                setPaused(false);
            }
        });

        menuBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                SaveManager.getInstance().saveGame(player, null);
                ScoreTracker.getInstance().finalizeRunScore();
                setPaused(false);
                game.showMainMenuScreen(null);
            }
        });

        return stage;
    }

    private void setPaused(boolean paused) {
        this.paused = paused;
        Gdx.input.setInputProcessor(paused ? (checkpointDialog != null ? checkpointStage : pauseStage) : null);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(paused ? (checkpointDialog != null ? checkpointStage : pauseStage) : null);
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == pauseStage || Gdx.input.getInputProcessor() == checkpointStage) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0)
            return;
        worldCamera.setToOrtho(false, width, height);
        uiCamera.setToOrtho(false, width, height);
        pauseStage.getViewport().update(width, height, true);
        checkpointStage.getViewport().update(width, height, true);
        if (player != null)
            snapCameraToPlayer();
    }

    public void setRegion(GameManager.Region region) {
        GameManager.getInstance().setCurrentRegion(region);
        activePortals.clear();
        activeEnemies.clear();
        spawnedEnemyBuffer.clear();
        activeBoss = null;
        bossBannerTimer = 0f;
        abbotCorpseActive = false;
        abbotImpacts.clear();
        abbotWasLanding = false;
        activeWorldProjectiles.clear();
        activePlatforms.clear();
        activeTerrains.clear();
        activeCheckpoints.clear();
        activeWeaponStations.clear();
        upgradeStation = null;
        hubTrainingDummy = null;

        if (region == GameManager.Region.TUTORIAL_HUB) {
            activeArenaMap = null;
            activeGroundY = groundY;
            player.setGroundY(activeGroundY);
            setupMainHubEnvironment();
            player.setX(hubSpawnX);
            player.setY(hubSpawnY);
        } else {
            activeArenaMap = arenaMaps.get(region);
            activeGroundY = activeArenaMap != null ? activeArenaMap.getGroundY() : groundY;
            player.setGroundY(groundY);
            setupCombatRegion(region);
        }

        player.setVelocityY(0f);
        player.setGrounded(true);

        snapCameraToPlayer();
        player.getAttributes().notifyCombatLog("Entered: " + region.getDisplayName());
    }

    private void setupMainHubEnvironment() {
        currentEnemyFactory = new TutorialHubEnemyFactory();

        activeCheckpoints.addAll(hubMapManager.getCheckpoints());

        upgradeStation = hubMapManager.getUpgradeStation();
        activeWeaponStations.addAll(hubMapManager.getWeaponStations());

        hubTrainingDummy = hubMapManager.getTrainingDummy();
        if (hubTrainingDummy != null) {
            activeEnemies.add(hubTrainingDummy);
        }

        hubSpawnX = hubMapManager.getPlayerSpawnX();
        hubSpawnY = hubMapManager.getPlayerSpawnY();

        // Portals remain manually positioned and rendered (not loaded from Tiled).
        activePortals.add(new RegionPortal(18f, 688.5f, 44f, 76f,
                GameManager.Region.FORGOTTEN_TEMPLE, Color.TEAL, "Forgotten Temple (Top-Left)"));
        activePortals.add(new RegionPortal(18f, 304f, 44f, 62f,
                GameManager.Region.OVERGROWN_SPIRE, Color.CHARTREUSE, "Overgrown Spire (Left)"));
        activePortals.add(new RegionPortal(1520f, 48.5f, 42f, 64f,
                GameManager.Region.ASHEN_FOUNDRY, Color.ORANGE, "Ashen Foundry (Bottom-Right)"));
        activePortals.add(new RegionPortal(1540f, 522f, 42f, 76f,
                GameManager.Region.HOLLOW_ALTARS, Color.PURPLE, "The Hollow Altars (Right Side)"));
    }

    private void setupCombatRegion(GameManager.Region region) {
        if (activeArenaMap != null) {
            player.setX(activeArenaMap.getPlayerSpawnX());
            player.setY(activeArenaMap.getPlayerSpawnY());
        } else {
            player.setX(160f);
            player.setY(activeGroundY);
        }

        switch (region) {
            case FORGOTTEN_TEMPLE:
                currentEnemyFactory = new ForgottenTempleEnemyFactory();
                break;
            case ASHEN_FOUNDRY:
                currentEnemyFactory = new AshenFoundryEnemyFactory();
                break;
            case OVERGROWN_SPIRE:
                currentEnemyFactory = new OvergrownSpireEnemyFactory();
                break;
            case HOLLOW_ALTARS:
                currentEnemyFactory = new HollowAltarsEnemyFactory();
                break;
            default:
                break;
        }

        // Portals (prefer Tiled Interactables, fallback to default return portal)
        if (activeArenaMap != null && !activeArenaMap.getPortals().isEmpty()) {
            activePortals.addAll(activeArenaMap.getPortals());
        } else {
            activePortals.add(new RegionPortal(20f, activeGroundY, 46f, 76f,
                    GameManager.Region.TUTORIAL_HUB, Color.LIGHT_GRAY, "Return to Main Hub"));
        }

        // Regional Checkpoints (prefer Tiled Interactables, fallback to default
        // checkpoint)
        if (activeArenaMap != null && !activeArenaMap.getCheckpoints().isEmpty()) {
            for (Checkpoint cp : activeArenaMap.getCheckpoints()) {
                if (lastActivatedCheckpoint != null && lastActivatedCheckpoint.getRegion() == region) {
                    cp.setActivated(true);
                }
                activeCheckpoints.add(cp);
            }
        } else {
            Checkpoint regionCheckpoint = new Checkpoint(region.name().toLowerCase() + "_checkpoint",
                    region.getDisplayName() + " Sanctuary", region, 90f, activeGroundY, 40f, 68f);
            if (lastActivatedCheckpoint != null && lastActivatedCheckpoint.getRegion() == region) {
                regionCheckpoint.setActivated(true);
            }
            activeCheckpoints.add(regionCheckpoint);
        }

        // Optional stations / dummy placed in Tiled for this arena
        if (activeArenaMap != null) {
            upgradeStation = activeArenaMap.getUpgradeStation();
            activeWeaponStations.addAll(activeArenaMap.getWeaponStations());
            hubTrainingDummy = activeArenaMap.getTrainingDummy();
            if (hubTrainingDummy != null) {
                activeEnemies.add(hubTrainingDummy);
            }
        }

        // Fallback combat platforms only if no Tiled arena map is loaded
        if (activeArenaMap == null) {
            Color platformColor = getRegionPlatformColor(region);
            activePlatforms.add(new Platform(320f, 140f, 180f, 14f, platformColor));
            activePlatforms.add(new Platform(560f, 210f, 180f, 14f, platformColor));
            activePlatforms.add(new Platform(800f, 150f, 180f, 14f, platformColor));
        }

        // Spawn regional foes (prefer Tiled SpawnPoints / Enemies layer, fallback to
        // default trio)
        if (activeArenaMap != null && !activeArenaMap.getEnemySpawns().isEmpty()) {
            for (ArenaMapManager.EnemySpawn es : activeArenaMap.getEnemySpawns()) {
                if ("melee".equals(es.kind)) {
                    activeEnemies.add(currentEnemyFactory.createMeleeEnemy(es.x, es.y));
                } else if ("ranged".equals(es.kind)) {
                    activeEnemies.add(currentEnemyFactory.createRangedEnemy(es.x, es.y));
                } else if ("special".equals(es.kind)) {
                    activeEnemies.add(currentEnemyFactory.createSpecialEnemy(es.x, es.y));
                } else if ("boss".equals(es.kind)) {
                    Enemy boss = currentEnemyFactory.createBoss(es.x, es.y);
                    if (boss instanceof BossEnemy) {
                        activeBoss = (BossEnemy) boss;
                        activeBoss.addObserver(bossObserver);
                        activeEnemies.add(boss);
                    }
                }
            }
        } else {
            float spawnStartX = 420f;
            activeEnemies.add(currentEnemyFactory.createMeleeEnemy(spawnStartX, activeGroundY));
            activeEnemies.add(currentEnemyFactory.createRangedEnemy(spawnStartX + 160f, activeGroundY));
            activeEnemies.add(currentEnemyFactory.createSpecialEnemy(spawnStartX + 320f, activeGroundY));
        }
    }

    private Color getRegionPlatformColor(GameManager.Region region) {
        switch (region) {
            case FORGOTTEN_TEMPLE:
                return new Color(0.13f, 0.16f, 0.15f, 1f);
            case ASHEN_FOUNDRY:
                return new Color(0.15f, 0.12f, 0.12f, 1f);
            case OVERGROWN_SPIRE:
                return new Color(0.10f, 0.16f, 0.15f, 1f);
            case HOLLOW_ALTARS:
                return new Color(0.14f, 0.13f, 0.13f, 1f);
            default:
                return new Color(0.18f, 0.18f, 0.20f, 1f);
        }
    }

    private Color getRegionPlatformRimColor(GameManager.Region region) {
        switch (region) {
            case FORGOTTEN_TEMPLE:
                return new Color(0.28f, 0.34f, 0.32f, 1f);
            case ASHEN_FOUNDRY:
                return new Color(0.42f, 0.24f, 0.16f, 1f);
            case OVERGROWN_SPIRE:
                return new Color(0.24f, 0.44f, 0.40f, 1f);
            case HOLLOW_ALTARS:
                return new Color(0.38f, 0.26f, 0.24f, 1f);
            default:
                return new Color(0.35f, 0.35f, 0.40f, 1f);
        }
    }

    private void handleContextualInteraction() {
        float px = player.getX();
        float py = player.getY();

        // 1. Checkpoint interaction
        for (Checkpoint cp : activeCheckpoints) {
            if (cp.isPlayerNearby(px, py)) {
                showCheckpointOptions(cp);
                return;
            }
        }

        // 2. Upgrade Altar interaction
        if (upgradeStation != null && upgradeStation.isPlayerNearby(px, py)) {
            upgradeStation.toggleMenu();
            return;
        }

        // 3. Target Practice dummy mode toggle
        if (hubTrainingDummy != null && Math.abs(px - hubTrainingDummy.getX()) < 65f
                && Math.abs(py - hubTrainingDummy.getY()) < 65f) {
            hubTrainingDummy.toggleMode();
            player.getAttributes().notifyCombatLog("Target Practice Mode: " +
                    (hubTrainingDummy.isAggressiveMode() ? "AGGRESSIVE (Will Strike Back)"
                            : "PASSIVE (Training Dummy)"));
            return;
        }

        // 4. Weapon Selection Stations
        for (WeaponStation ws : activeWeaponStations) {
            if (ws.isPlayerNearby(px, py)) {
                ws.interact(player);
                SaveManager.getInstance().saveGame(player, null);
                return;
            }
        }

        // 5. Portal interactions
        for (RegionPortal portal : activePortals) {
            if (portal.isPlayerNearby(px, py)) {
                if (portal.isLocked()) {
                    player.getAttributes()
                            .notifyCombatLog(portal.getLabel() + " is sealed! Clear all 3 branch regions first.");
                    return;
                }
                setRegion(portal.getDestination());
                return;
            }
        }
    }

    private void showCheckpointOptions(final Checkpoint checkpoint) {
        checkpointStage.clear();
        Dialog dialog = new Dialog("Checkpoint", skin, "dialog") {
            @Override
            protected void result(Object result) {
                checkpointDialog = null;
                setPaused(false);
                if ("save".equals(result)) {
                    saveAtCheckpoint(checkpoint);
                } else if ("travel".equals(result)) {
                    teleportToLastCheckpoint();
                } else if ("hub".equals(result)) {
                    teleportToMainHubCheckpoint();
                }
            }
        };
        dialog.text(lastActivatedCheckpoint == null
                ? "Save your progress at this checkpoint?"
                : "Save here or travel to " + lastActivatedCheckpoint.getName() + "?");
        dialog.button("Save Here", "save");
        if (lastActivatedCheckpoint != null) {
            dialog.button("Teleport to Last Checkpoint", "travel");
        }
        if (checkpoint.getRegion() != GameManager.Region.TUTORIAL_HUB) {
            dialog.button("Teleport to Main Hub", "hub");
        }
        dialog.button("Cancel", "cancel");

        checkpointDialog = dialog;
        dialog.show(checkpointStage);
        setPaused(true);
    }

    private void saveAtCheckpoint(Checkpoint checkpoint) {
        if (checkpoint.getRegion() == GameManager.Region.TUTORIAL_HUB) {
            checkpoint.setActivated(true);
            player.getAttributes().restoreFullHealthAndStamina();
            SaveManager.getInstance().saveGame(player, checkpoint);
            player.getAttributes().notifyCombatLog("Sanctuary restored & saved.");
            notificationPopup.show("SANCTUARY RESTORED", "HP, Stamina & Flasks Replenished", Color.GOLD);
        } else {
            lastActivatedCheckpoint = checkpoint;
            checkpoint.activate(player);
            notificationPopup.showCheckpointActivated(checkpoint.getName());
        }

        submitRunScore("Checkpoint saved");
    }

    private void teleportToLastCheckpoint() {
        if (lastActivatedCheckpoint == null) {
            return;
        }
        SaveManager.getInstance().saveGame(player, null);
        String targetName = lastActivatedCheckpoint.getName();
        setRegion(lastActivatedCheckpoint.getRegion());
        player.setX(lastActivatedCheckpoint.getRespawnX());
        player.setY(lastActivatedCheckpoint.getRespawnY());
        snapCameraToPlayer();
        player.getAttributes().notifyCombatLog("Warped to last checkpoint: " + targetName);
        notificationPopup.show("CHECKPOINT TRAVEL", targetName, Color.GOLD);
    }

    private void teleportToMainHubCheckpoint() {
        SaveManager.getInstance().saveGame(player, null);
        setRegion(GameManager.Region.TUTORIAL_HUB);
        player.setX(hubMapManager.getCheckpointSpawnX());
        player.setY(hubMapManager.getCheckpointSpawnY());
        snapCameraToPlayer();
        player.getAttributes().notifyCombatLog("Warped to the Main Hub checkpoint.");
        notificationPopup.show("CHECKPOINT TRAVEL", "Main Hub Checkpoint", Color.GOLD);
    }

    private float cameraTargetX() {
        float desiredX = player.getX() + player.getWidth() / 2f;
        if (GameManager.getInstance().getCurrentRegion() != GameManager.Region.TUTORIAL_HUB) {
            if (activeArenaMap != null) {
                return activeArenaMap.clampCameraX(desiredX, worldCamera.viewportWidth);
            }
            float arenaW = DEFAULT_ARENA_MAX_X - DEFAULT_ARENA_MIN_X;
            if (arenaW <= worldCamera.viewportWidth) {
                return (DEFAULT_ARENA_MIN_X + DEFAULT_ARENA_MAX_X) * 0.5f;
            }
            float halfW = worldCamera.viewportWidth * 0.5f;
            return Math.max(DEFAULT_ARENA_MIN_X + halfW, Math.min(DEFAULT_ARENA_MAX_X - halfW, desiredX));
        }
        return desiredX;
    }

    private float cameraTargetY() {
        return Math.max(activeGroundY + worldCamera.viewportHeight * 0.195f, player.getY() + 30f);
    }

    private void snapCameraToPlayer() {
        worldCamera.position.x = cameraTargetX();
        worldCamera.position.y = cameraTargetY();
        worldCamera.update();
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (checkpointDialog != null) {
                checkpointDialog.hide();
                checkpointDialog = null;
                setPaused(false);
                return;
            } else if (upgradeStation != null && upgradeStation.isMenuOpen()) {
                upgradeStation.closeMenu();
            } else {
                setPaused(!paused);
                return;
            }
        }

        if (!paused) {
            updateWorld(delta);
        }
        notificationPopup.update(delta);

        renderWorld(delta);
        renderHUD();
        notificationPopup.render(shapeRenderer, batch, skin.getFont("subtitle"), font, uiCamera);

        if (paused) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.setProjectionMatrix(uiCamera.combined);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(0f, 0f, 0f, 0.55f);
            shapeRenderer.rect(0, 0, uiCamera.viewportWidth, uiCamera.viewportHeight);
            shapeRenderer.end();

            if (checkpointDialog != null) {
                checkpointStage.act(delta);
                checkpointStage.draw();
            } else {
                pauseStage.act(delta);
                pauseStage.draw();
            }
        }
    }

    private void updateWorld(float delta) {
        handleDebugKeys();

        if (player.getAttributes().isDead()) {
            handlePlayerDeath();
            return;
        }

        GameManager.Region cur = GameManager.getInstance().getCurrentRegion();

        float prevX = player.getX();
        float prevY = player.getY();
        inputHandler.handleInput(player);
        player.update(delta);

        if (cur == GameManager.Region.TUTORIAL_HUB && hubMapManager != null) {
            hubMapManager.resolveCollisions(player, prevX, prevY);
            hubMapManager.clampPlayerToMap(player);
        } else if (activeArenaMap != null) {
            activeArenaMap.resolveCollisions(player, prevX, prevY);
            activeArenaMap.clampPlayerToMap(player);
            // Arena boss terkunci: pemain tidak bisa mundur melewati dinding arena
            if (activeBoss != null && activeBoss.isArenaLocked() && player.getX() < activeBoss.getArenaLeftX()) {
                player.setX(activeBoss.getArenaLeftX());
                if (player.getVelocityX() < 0f)
                    player.setVelocityX(0f);
            }
        } else {
            for (Platform platform : activePlatforms) {
                platform.resolveSolidCollision(player, prevX, prevY);
            }
            for (Terrain terrain : activeTerrains) {
                terrain.resolveCollision(player, prevX, prevY);
            }
            float maxPlayerX = DEFAULT_ARENA_MAX_X - player.getWidth();
            if (player.getX() < DEFAULT_ARENA_MIN_X) {
                player.setX(DEFAULT_ARENA_MIN_X);
                if (player.getVelocityX() < 0f)
                    player.setVelocityX(0f);
            } else if (player.getX() > maxPlayerX) {
                player.setX(maxPlayerX);
                if (player.getVelocityX() > 0f)
                    player.setVelocityX(0f);
            }
        }

        float targetCamX = cameraTargetX();
        float targetCamY = cameraTargetY();
        worldCamera.position.x += (targetCamX - worldCamera.position.x) * 5.5f * delta;
        if (cur != GameManager.Region.TUTORIAL_HUB && activeArenaMap != null) {
            worldCamera.position.x = activeArenaMap.clampCameraX(worldCamera.position.x, worldCamera.viewportWidth);
        }
        worldCamera.position.y += (targetCamY - worldCamera.position.y) * 5.5f * delta;
        worldCamera.update();
        uiCamera.update();

        if (!player.getActiveProjectiles().isEmpty()) {
            activeWorldProjectiles.addAll(player.getActiveProjectiles());
            player.getActiveProjectiles().clear();
        }

        for (int i = activeEnemies.size() - 1; i >= 0; i--) {
            Enemy enemy = activeEnemies.get(i);
            enemy.update(delta, player);
            if (cur != GameManager.Region.TUTORIAL_HUB) {
                if (activeArenaMap != null) {
                    activeArenaMap.clampEnemyToMap(enemy);
                } else {
                    float maxEnemyX = DEFAULT_ARENA_MAX_X - enemy.getWidth();
                    if (enemy.getX() < DEFAULT_ARENA_MIN_X)
                        enemy.setX(DEFAULT_ARENA_MIN_X);
                    else if (enemy.getX() > maxEnemyX)
                        enemy.setX(maxEnemyX);
                }
            }
            enemy.drainPendingProjectiles(activeWorldProjectiles);
            enemy.drainPendingSpawns(spawnedEnemyBuffer);

            for (Hitbox hitbox : player.getActiveHitboxes()) {
                if (hitbox.canHitEnemy(enemy)
                        && hitbox.overlaps(enemy.getX(), enemy.getY(), enemy.getWidth(), enemy.getHeight())) {
                    boolean hitProcessed = enemy.takeHit(hitbox.getDamage(), hitbox.canBreakShield(), player.getX());
                    if (hitProcessed) {
                        hitbox.registerHit(enemy);
                    }
                }
            }

            if (!enemy.isAlive()) {
                if (enemy.awardsReward()) {
                    int xpEarned = enemy.getXpReward();
                    player.getAttributes().addXP(xpEarned);
                    ScoreTracker.getInstance().addKill(enemy);
                    SaveManager.getInstance().saveGame(player, null);
                    player.getAttributes().notifyCombatLog("Defeated " + enemy.getName() + "! (+" + xpEarned
                            + " XP, +" + enemy.getScoreType().getPoints() + " score)");
                }
                activeEnemies.remove(i);
            }
        }

        // Musuh yang dipanggil musuh lain (mis. Spore Minion) bergabung ke daftar musuh aktif
        if (!spawnedEnemyBuffer.isEmpty()) {
            activeEnemies.addAll(spawnedEnemyBuffer);
            spawnedEnemyBuffer.clear();
        }

        for (int i = activeWorldProjectiles.size() - 1; i >= 0; i--) {
            Projectile proj = activeWorldProjectiles.get(i);
            proj.update(delta, activeGroundY);

            if (proj.isActive()) {
                if (proj.isHostile()) {
                    if (proj.overlaps(player.getX(), player.getY(), player.getWidth(), player.getHeight())) {
                        proj.onHitPlayer(player);
                    }
                } else {
                    for (Enemy enemy : activeEnemies) {
                        if (enemy.isAlive()
                                && proj.overlaps(enemy.getX(), enemy.getY(), enemy.getWidth(), enemy.getHeight())) {
                            proj.onHitEnemy(enemy);
                            break;
                        }
                    }
                }
            }

            if (!proj.isActive()) {
                activeWorldProjectiles.remove(i);
            }
        }
    }

    private void renderWorld(float delta) {
        GameManager.Region cur = GameManager.getInstance().getCurrentRegion();

        ParallaxBackground regionBg = regionBackgrounds.get(cur);

        if (cur == GameManager.Region.TUTORIAL_HUB) {
            ScreenUtils.clear(0.09f, 0.11f, 0.15f, 1f);
        } else if (cur == GameManager.Region.FORGOTTEN_TEMPLE) {
            ScreenUtils.clear(0.055f, 0.063f, 0.063f, 1f);
        } else if (cur == GameManager.Region.ASHEN_FOUNDRY) {
            ScreenUtils.clear(0.055f, 0.055f, 0.063f, 1f);
        } else if (cur == GameManager.Region.OVERGROWN_SPIRE) {
            ScreenUtils.clear(0.051f, 0.063f, 0.071f, 1f);
        } else {
            ScreenUtils.clear(0.055f, 0.055f, 0.067f, 1f);
        }

        if (cur == GameManager.Region.TUTORIAL_HUB && hubMapManager != null) {
            hubMapManager.render(worldCamera);
        } else {
            if (regionBg != null) {
                regionBg.render(batch, worldCamera, activeGroundY);
            }
            if (activeArenaMap != null) {
                activeArenaMap.render(worldCamera);
            }
        }

        shapeRenderer.setProjectionMatrix(worldCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        if (cur != GameManager.Region.TUTORIAL_HUB) {
            if (regionBg == null) {
                shapeRenderer.setColor(0.18f, 0.18f, 0.20f, 1f);
                shapeRenderer.rect(-10000, 0, 20000, activeGroundY);
                shapeRenderer.setColor(0.25f, 0.25f, 0.28f, 1f);
                for (int gx = -4000; gx <= 4000; gx += 200) {
                    shapeRenderer.rect(gx, activeGroundY - 10, 4, 10);
                }
            }
            Color rimColor = getRegionPlatformRimColor(cur);
            if (activeArenaMap != null) {
                Color platColor = getRegionPlatformColor(cur);
                for (Rectangle r : activeArenaMap.getVisualOneWayPlatforms()) {
                    shapeRenderer.setColor(platColor);
                    shapeRenderer.rect(r.x, r.y, r.width, r.height);
                    shapeRenderer.setColor(rimColor);
                    shapeRenderer.rect(r.x, r.y + r.height - 3f, r.width, 3f);
                }
            }
            for (Platform platform : activePlatforms) {
                shapeRenderer.setColor(platform.getColor());
                shapeRenderer.rect(platform.getX(), platform.getY(), platform.getWidth(), platform.getHeight());
                if (platform.hasTopRim()) {
                    shapeRenderer.setColor(rimColor);
                    shapeRenderer.rect(platform.getX(), platform.getY() + platform.getHeight() - 3, platform.getWidth(),
                            3);
                }
            }
        }

        // Portals
        for (RegionPortal portal : activePortals) {
            Color pColor = portal.isLocked() ? Color.DARK_GRAY : portal.getColor();
            shapeRenderer.setColor(0.30f, 0.30f, 0.35f, 1f);
            shapeRenderer.rect(portal.getX() - 6, portal.getY(), 6, portal.getHeight());
            shapeRenderer.rect(portal.getX() + portal.getWidth(), portal.getY(), 6, portal.getHeight());
            shapeRenderer.rect(portal.getX() - 6, portal.getY() + portal.getHeight(), portal.getWidth() + 12, 8);
            shapeRenderer.setColor(pColor);
            shapeRenderer.rect(portal.getX(), portal.getY(), portal.getWidth(), portal.getHeight());
        }

        // Checkpoints
        for (Checkpoint cp : activeCheckpoints) {
            shapeRenderer.setColor(0.15f, 0.15f, 0.18f, 1f);
            shapeRenderer.rect(cp.getX() - 6f, cp.getY(), cp.getWidth() + 12f, 14f);

            shapeRenderer.setColor(cp.getColor());
            shapeRenderer.rect(cp.getX(), cp.getY() + 14f, cp.getWidth(), cp.getHeight() - 14f);

            shapeRenderer.setColor(cp.isActivated() ? Color.GOLD : Color.GRAY);
            shapeRenderer.circle(cp.getX() + cp.getWidth() / 2f, cp.getY() + cp.getHeight() - 24f, 14f);
            shapeRenderer.setColor(cp.isActivated() ? Color.FIREBRICK : Color.DARK_GRAY);
            shapeRenderer.circle(cp.getX() + cp.getWidth() / 2f, cp.getY() + cp.getHeight() - 24f, 8f);
        }

        // Upgrade Station
        if (upgradeStation != null) {
            shapeRenderer.setColor(upgradeStation.getColor());
            shapeRenderer.rect(upgradeStation.getX(), upgradeStation.getY(), upgradeStation.getWidth(),
                    upgradeStation.getHeight());
            shapeRenderer.setColor(Color.LIME);
            shapeRenderer.rect(upgradeStation.getX() + 6, upgradeStation.getY() + 10, upgradeStation.getWidth() - 12,
                    12);
        }

        // Weapon Stations
        for (WeaponStation ws : activeWeaponStations) {
            shapeRenderer.setColor(ws.getColor());
            shapeRenderer.rect(ws.getX(), ws.getY(), ws.getWidth(), ws.getHeight());
            shapeRenderer.setColor(Color.WHITE);
            shapeRenderer.rect(ws.getX() + 8, ws.getY() + 12, ws.getWidth() - 16, ws.getHeight() - 24);
        }

        boolean hasPlayerSprite = AssetManager.getInstance().getAnimation("Meong_Idle") != null;
        if (!hasPlayerSprite) {
            if (player.isInvincible()) {
                shapeRenderer.setColor(Color.CYAN);
            } else if (player.getStateMachine().getCurrentState() instanceof RootedState) {
                shapeRenderer.setColor(Color.BROWN);
            } else {
                shapeRenderer.setColor(Color.WHITE);
            }
            shapeRenderer.rect(player.getX(), player.getY(), player.getWidth(), player.getHeight());

            shapeRenderer.setColor(Color.GOLD);
            float eyeX = player.isFacingRight() ? (player.getX() + player.getWidth() - 8) : (player.getX() + 2);
            shapeRenderer.rect(eyeX, player.getY() + player.getHeight() - 14, 6, 6);
        }

        // Projectiles
        for (Projectile proj : activeWorldProjectiles) {
            if (ProjectileSprites.hasSprite(proj)) continue; // digambar sebagai sprite di renderCharacterSprites
            shapeRenderer.setColor(proj.getType().getColor());
            if (proj.getType() == Projectile.Type.GLACIAL_ORB || proj.getType() == Projectile.Type.FIREBALL) {
                shapeRenderer.circle(proj.getX() + proj.getWidth() / 2f, proj.getY() + proj.getHeight() / 2f,
                        proj.getWidth() / 2f);
            } else {
                shapeRenderer.rect(proj.getX(), proj.getY(), proj.getWidth(), proj.getHeight());
            }
        }

        // Dinding arena boss (muncul selama pertarungan)
        if (activeBoss != null && activeBoss.isArenaLocked()) {
            float wallX = activeBoss.getArenaLeftX() - 14f;
            shapeRenderer.setColor(0.35f, 0.08f, 0.12f, 1f);
            shapeRenderer.rect(wallX, activeGroundY, 14f, 260f);
            shapeRenderer.setColor(0.85f, 0.25f, 0.30f, 1f);
            shapeRenderer.rect(wallX + 5f, activeGroundY, 4f, 260f);
        }

        // Garis bidikan Flame Palm saat ancang-ancang (merah tipis, menebal saat bidikan terkunci)
        if (activeBoss != null && activeBoss.getCurrentAction() instanceof FlameBlastAction) {
            FlameBlastAction fb = (FlameBlastAction) activeBoss.getCurrentAction();
            float dir = activeBoss.isFacingRight() ? 1f : -1f;
            double rad = Math.toRadians(fb.getAimDeg());
            float ox = fb.getOriginX(activeBoss);
            float oy = fb.getOriginY(activeBoss);
            float ex = ox + (float) Math.cos(rad) * dir * fb.getLength();
            float ey = oy + (float) Math.sin(rad) * fb.getLength();
            if (fb.getPhase() == FlameBlastAction.Phase.WINDUP) {
                shapeRenderer.setColor(1f, 0.35f, 0.1f, 1f);
                shapeRenderer.rectLine(ox, oy, ex, ey, fb.isAimLocked() ? 3f : 1f);
            } else if (debugRender && fb.getPhase() == FlameBlastAction.Phase.ACTIVE) {
                shapeRenderer.setColor(Color.RED);
                for (int i = 0; i <= 12; i++) {
                    float t = i / 12f;
                    float r = fb.getBaseRadius() + (fb.getTipRadius() - fb.getBaseRadius()) * t;
                    shapeRenderer.circle(ox + (ex - ox) * t, oy + (ey - oy) * t, r);
                }
            }
        }

        // Enemies with on-enemy telegraph tint
        for (Enemy enemy : activeEnemies) {
            boolean isMonk = enemy.getName().toLowerCase().contains("monk");
            boolean hasMonkSprite = isMonk && AssetManager.getInstance().getAnimation("monk_idle") != null;
            boolean hasNinjaSprite = enemy instanceof ShurikenNinja
                    && AssetManager.getInstance().getAnimation("ninja_idle") != null;
            boolean hasHarpySprite = enemy instanceof DivingHarpy
                    && AssetManager.getInstance().getAnimation("harpy_fly") != null;
            boolean hasAbbotSprite = enemy instanceof FallenAbbotBoss
                    && AssetManager.getInstance().getAnimation("abbot_idle") != null;

            if (!hasMonkSprite && !hasNinjaSprite && !hasHarpySprite && !hasAbbotSprite) {
                if (enemy.isFrozen()) {
                    shapeRenderer.setColor(Color.SKY);
                } else if (enemy.isStunnedOrFrozen()) {
                    shapeRenderer.setColor(Color.YELLOW);
                } else if (enemy instanceof BossEnemy && ((BossEnemy) enemy).isInvulnerable()) {
                    shapeRenderer.setColor(Color.LIGHT_GRAY);
                } else if (enemy.isTelegraphingAttack()) {
                    shapeRenderer.setColor(Color.RED);
                } else if (enemy instanceof BossEnemy) {
                    shapeRenderer.setColor(Color.PURPLE);
                } else if (enemy instanceof TrainingDummy) {
                    TrainingDummy td = (TrainingDummy) enemy;
                    shapeRenderer.setColor(td.isAggressiveMode() ? Color.ORANGE : Color.YELLOW);
                } else if (enemy instanceof ShieldBulwark) {
                    ShieldBulwark bulwark = (ShieldBulwark) enemy;
                    shapeRenderer.setColor(bulwark.isInVulnerableWindow() ? Color.RED : Color.DARK_GRAY);
                } else {
                    shapeRenderer.setColor(Color.CORAL);
                }
                shapeRenderer.rect(enemy.getX(), enemy.getY(), enemy.getWidth(), enemy.getHeight());
            }

            float barW = enemy.getWidth();
            float hpPct = (float) enemy.getHp() / enemy.getMaxHp();
            shapeRenderer.setColor(Color.BLACK);
            shapeRenderer.rect(enemy.getX(), enemy.getY() + enemy.getHeight() + 6, barW, 5);
            shapeRenderer.setColor(enemy instanceof TrainingDummy ? Color.GREEN : Color.RED);
            shapeRenderer.rect(enemy.getX(), enemy.getY() + enemy.getHeight() + 6, barW * hpPct, 5);
        }

        shapeRenderer.end();

        renderCharacterSprites(delta);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (Hitbox hb : player.getActiveHitboxes()) {
            if (!hb.isFinished()) {
                shapeRenderer.setColor(hb.getDebugColor());
                shapeRenderer.rect(hb.getX(), hb.getY(), hb.getWidth(), hb.getHeight());
            }
        }
        for (Enemy enemy : activeEnemies) {
            Hitbox ehb = enemy.getCurrentAttackHitbox();
            if (ehb != null && !ehb.isFinished()) {
                shapeRenderer.setColor(ehb.getDebugColor());
                shapeRenderer.rect(ehb.getX(), ehb.getY(), ehb.getWidth(), ehb.getHeight());
            }
            // Hitbox tambahan yang aktif bersamaan (mis. pilar boss)
            boolean pillarSprite = AssetManager.getInstance().getFrames("vfx_pillar") != null;
            for (Hitbox extra : enemy.getExtraAttackHitboxes()) {
                if (!extra.isFinished() && (!pillarSprite || debugRender)) {
                    shapeRenderer.setColor(extra.getDebugColor());
                    shapeRenderer.rect(extra.getX(), extra.getY(), extra.getWidth(), extra.getHeight());
                }
            }
        }
        shapeRenderer.end();

        // Hurtboxes & debug overlay
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        for (Enemy enemy : activeEnemies) {
            if (enemy.isAlive()) {
                shapeRenderer.setColor(Color.ORANGE);
                shapeRenderer.rect(enemy.getX() - 1, enemy.getY() - 1, enemy.getWidth() + 2, enemy.getHeight() + 2);
                shapeRenderer.setColor(Color.GOLD);
                shapeRenderer.rect(enemy.getX() - 3, enemy.getY() - 3, enemy.getWidth() + 6, enemy.getHeight() + 6);
            }
        }
        shapeRenderer.setColor(Color.LIME);
        shapeRenderer.rect(player.getX() - 1, player.getY() - 1, player.getWidth() + 2, player.getHeight() + 2);
        if (debugRender) {
            if (cur == GameManager.Region.TUTORIAL_HUB && hubMapManager != null) {
                hubMapManager.renderDebug(shapeRenderer);
            } else if (activeArenaMap != null) {
                activeArenaMap.renderDebug(shapeRenderer);
            }
        }
        shapeRenderer.end();

        // World Labels & Prompts
        batch.setProjectionMatrix(worldCamera.combined);
        batch.begin();

        for (Checkpoint cp : activeCheckpoints) {
            font.setColor(cp.isActivated() ? Color.GOLD : Color.LIGHT_GRAY);
            font.draw(batch, cp.getName(), cp.getX() - 25f, cp.getY() + cp.getHeight() + 22f);
            if (cp.isPlayerNearby(player.getX(), player.getY())) {
                font.setColor(Color.GOLD);
                font.draw(batch, "[F / ENTER] Checkpoint Options", cp.getX() - 65f, cp.getY() + cp.getHeight() + 40f);
            }
        }

        if (upgradeStation != null) {
            font.setColor(Color.GREEN);
            font.draw(batch, "Upgrade Altar", upgradeStation.getX() - 10f,
                    upgradeStation.getY() + upgradeStation.getHeight() + 22f);
            if (upgradeStation.isPlayerNearby(player.getX(), player.getY())) {
                font.setColor(Color.GOLD);
                font.draw(batch, upgradeStation.getPromptText(), upgradeStation.getX() - 50f,
                        upgradeStation.getY() + upgradeStation.getHeight() + 40f);
            }
        }

        int stationIndex = 0;
        for (WeaponStation ws : activeWeaponStations) {
            font.setColor(Color.SKY);
            font.draw(batch, ws.getWeaponStrategy().getWeaponName(), ws.getX() - 30f,
                    ws.getY() + ws.getHeight() + 22f + (stationIndex % 3) * 16f);
            if (ws.isPlayerNearby(player.getX(), player.getY())) {
                font.setColor(Color.GOLD);
                font.draw(batch, ws.getPromptText(), ws.getX() - 50f, ws.getY() + ws.getHeight() + 74f);
            }
            stationIndex++;
        }

        if (hubTrainingDummy != null) {
            font.setColor(Color.YELLOW);
            String modeStr = hubTrainingDummy.isAggressiveMode() ? "Aggressive Mode" : "Passive Mode";
            font.draw(batch, "Target Practice (" + modeStr + ")", hubTrainingDummy.getX() - 35f,
                    hubTrainingDummy.getY() + hubTrainingDummy.getHeight() + 40f);
            if (Math.abs(player.getX() - hubTrainingDummy.getX()) < 65f
                    && Math.abs(player.getY() - hubTrainingDummy.getY()) < 65f) {
                font.setColor(Color.GOLD);
                font.draw(batch, "[F / ENTER] Toggle Practice Mode", hubTrainingDummy.getX() - 50f,
                        hubTrainingDummy.getY() + hubTrainingDummy.getHeight() + 58f);
            }
        }

        for (RegionPortal portal : activePortals) {
            font.setColor(portal.isLocked() ? Color.LIGHT_GRAY : portal.getColor());
            font.draw(batch, portal.getLabel(), portal.getX() - 15f, portal.getY() + portal.getHeight() + 24f);
            if (portal.isPlayerNearby(player.getX(), player.getY())) {
                font.setColor(Color.GOLD);
                font.draw(batch, portal.getPromptText(), portal.getX() - 55f, portal.getY() + portal.getHeight() + 44f);
            }
        }

        for (Enemy enemy : activeEnemies) {
            if (enemy.isAlive()) {
                font.setColor(Color.ORANGE);
                font.draw(batch, "[HURTBOX " + (int) enemy.getWidth() + "x" + (int) enemy.getHeight() + "]",
                        enemy.getX() - 12f, enemy.getY() + enemy.getHeight() + 18f);

                Hitbox ehb = enemy.getCurrentAttackHitbox();
                if (ehb != null && !ehb.isFinished()) {
                    font.setColor(ehb.getDebugColor());
                    font.draw(batch, "[ENEMY ATK: " + ehb.getCurrentPhase() + "]",
                            ehb.getX() - 15f, ehb.getY() + ehb.getHeight() + 16f);
                }
            }
        }

        for (Hitbox hb : player.getActiveHitboxes()) {
            if (!hb.isFinished()) {
                font.setColor(hb.getDebugColor());
                font.draw(batch, "[PL ATK: " + hb.getCurrentPhase() + "]",
                        hb.getX() - 10f, hb.getY() + hb.getHeight() + 16f);
            }
        }
        batch.end();
    }

    /** Menghitung waktu animasi per musuh; direset ke 0 setiap kali kunci animasinya berganti. */
    private float advanceEnemyAnim(Enemy enemy, String key, float delta) {
        String prevKey = enemyLastAnimMap.get(enemy);
        Float stored = enemyAnimTimeMap.get(enemy);
        float t = stored != null ? stored : 0f;
        if (!key.equals(prevKey)) {
            t = 0f;
            enemyLastAnimMap.put(enemy, key);
        } else {
            t += delta;
        }
        enemyAnimTimeMap.put(enemy, t);
        return t;
    }

    private void tintForStatus(Enemy enemy) {
        if (enemy.isFrozen()) {
            batch.setColor(Color.SKY);
        } else if (enemy.isStunnedOrFrozen()) {
            batch.setColor(Color.YELLOW);
        } else {
            batch.setColor(Color.WHITE);
        }
    }

    /** Corrupted Monk: dash > serang > jalan > idle. */
    private void drawMonkSprite(TempleMonk monk, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("monk_idle") == null) return;

        Float prev = enemyPrevXMap.get(monk);
        float prevX = prev != null ? prev : monk.getX();
        boolean walking = Math.abs(monk.getX() - prevX) > 1.0f; // geser tipis (didorong) tetap idle
        enemyPrevXMap.put(monk, monk.getX());

        String key = "monk_idle";
        if (monk.isDashing() && am.getAnimation("monk_dash") != null) {
            key = "monk_dash";
        } else if (monk.isPunching() && am.getAnimation("monk_attack") != null) {
            key = "monk_attack";
        } else if (walking && am.getAnimation("monk_walk") != null) {
            key = "monk_walk";
        }

        float t = advanceEnemyAnim(monk, key, delta);
        Animation<TextureRegion> anim = am.getAnimation(key);
        boolean loop = key.equals("monk_idle") || key.equals("monk_walk");
        TextureRegion frame = anim.getKeyFrame(t, loop);

        tintForStatus(monk);
        // Semua sheet monk berukuran sel sama dan badannya di tengah sel,
        // jadi ukuran + posisi kaki konsisten di idle / walk / attack / dash.
        // Idle di-zoom (MONK_IDLE_SCALE_MULT) dari titik kaki + tengah badan, jadi kaki tetap menapak dan tidak geser.
        boolean idleAnim = key.equals("monk_idle");
        float drawScale = MONK_SCALE * (idleAnim ? MONK_IDLE_SCALE_MULT : 1f);
        float srcBodyCx = idleAnim ? MONK_IDLE_BODY_CX : MONK_WALK_BODY_CX;
        float cellHalf = frame.getRegionWidth() / 2f;
        float w = frame.getRegionWidth() * drawScale;
        float h = frame.getRegionHeight() * drawScale;
        float anchorX = monk.getX() + monk.getWidth() / 2f;
        float walkOffset = (MONK_WALK_BODY_CX - cellHalf) * MONK_SCALE;
        float drawX = monk.isFacingRight()
                ? (anchorX + walkOffset) - srcBodyCx * drawScale
                : (anchorX - walkOffset) + srcBodyCx * drawScale - w;
        float drawY = monk.getY() - MONK_FEET_PAD * drawScale;
        // Sprite asli menghadap kanan -> flip kalau menghadap kiri
        if (monk.isFacingRight()) {
            batch.draw(frame, drawX, drawY, w, h);
        } else {
            batch.draw(frame, drawX + w, drawY, -w, h);
        }
        batch.setColor(Color.WHITE);
    }

    /** Shadow Ninja: guling hindar > lempar > lari > idle. */
    private void drawNinjaSprite(ShurikenNinja ninja, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("ninja_idle") == null) return;

        String key = "ninja_idle";
        if (ninja.isRolling() && am.getAnimation("ninja_roll") != null) {
            key = "ninja_roll";
        } else if (ninja.isThrowing() && am.getAnimation("ninja_attack") != null) {
            key = "ninja_attack";
        } else if (ninja.isMoving() && am.getAnimation("ninja_walk") != null) {
            key = "ninja_walk";
        }

        float t = advanceEnemyAnim(ninja, key, delta);
        Animation<TextureRegion> anim = am.getAnimation(key);
        TextureRegion frame = anim.getKeyFrame(t, key.equals("ninja_idle") || key.equals("ninja_walk"));

        tintForStatus(ninja);
        // Saat guling/lari, sprite menghadap arah gerak; selain itu menghadap pemain
        boolean faceRight;
        if (ninja.isRolling()) {
            faceRight = ninja.getRollDir() > 0f;
        } else if (ninja.isMoving()) {
            faceRight = ninja.getMoveDir() > 0f;
        } else {
            faceRight = ninja.isFacingRight();
        }

        float w = frame.getRegionWidth() * NINJA_SCALE;
        float h = frame.getRegionHeight() * NINJA_SCALE;
        float drawX = ninja.getX() + ninja.getWidth() / 2f - w / 2f;
        float drawY = ninja.getY() - NINJA_FEET_PAD * NINJA_SCALE;
        // Flip bertumpu di kaki (origin tengah-bawah)
        batch.draw(frame, drawX, drawY, w / 2f, NINJA_FEET_PAD * NINJA_SCALE, w, h,
                faceRight ? 1f : -1f, 1f, 0f);
        batch.setColor(Color.WHITE);
    }

    /**
     * Fallen Abbot. Animasi dipilih dari state boss:
     *  - intro / ganti fase : abbot_awaken / abbot_phase (sekali jalan)
     *  - serangan           : frame dari sheet serangan, dipilih berdasarkan fase hitbox
     *                         (STARTUP = ancang-ancang, ACTIVE = kena, RECOVERY = pulih)
     *  - bergerak / diam    : abbot_walk / abbot_idle
     * Stagger (kuning + getar) dan freeze (biru) masih efek kode sampai sheet-nya ada.
     */
    private void drawAbbotSprite(FallenAbbotBoss boss, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("abbot_idle") == null) return;

        String state = boss.getStateName();
        EnemyActionStrategy action = boss.getCurrentAction();
        Hitbox hb = boss.getCurrentAttackHitbox();
        Hitbox.Phase phase = hb != null ? hb.getCurrentPhase() : null;

        Float prev = enemyPrevXMap.get(boss);
        boolean moving = prev != null && Math.abs(boss.getX() - prev) > 0.3f;
        enemyPrevXMap.put(boss, boss.getX());

        // Kunci animasi per state, supaya waktu animasi reset setiap ganti serangan
        String key;
        if (boss.isStunnedOrFrozen() && !boss.isFrozen() && am.getAnimation("abbot_hurt") != null) key = "abbot_stagger";
        else if ("Boss Intro".equals(state) && am.getAnimation("abbot_awaken") != null) key = "abbot_awaken";
        else if ("Boss Phase Shift".equals(state) && am.getAnimation("abbot_phase") != null) key = "abbot_phase";
        else if (FallenAbbotBoss.PALM_COMBO.equals(state) && am.getAnimation("abbot_combo") != null) key = "abbot_combo";
        else if (FallenAbbotBoss.FLAME_PALM.equals(state) && am.getAnimation("abbot_palm") != null) key = "abbot_palm";
        else if (FallenAbbotBoss.TEMPLE_CHARGE.equals(state) && am.getAnimation("abbot_charge") != null) key = "abbot_charge";
        else if ((FallenAbbotBoss.FIRE_PILLARS.equals(state) || FallenAbbotBoss.METEOR_DROP.equals(state))
                && am.getAnimation("abbot_pillar") != null) key = "abbot_pillar";
        else if (FallenAbbotBoss.SUMMON.equals(state) && am.getAnimation("abbot_awaken") != null) key = "abbot_summon";
        else if (moving && action == null && boss.isAwake()
                && (ABBOT_USE_WALK_SHEET ? am.getAnimation("abbot_walk") != null : true)) key = "abbot_walk";
        else key = "abbot_idle";

        // Ledakan VFX tepat saat Meteor Drop menyentuh tanah
        boolean landing = action instanceof LeapSlamAction && ((LeapSlamAction) action).isLanding();
        if (landing && !abbotWasLanding) {
            abbotImpacts.add(new float[] { boss.getX() + boss.getWidth() / 2f, boss.getGroundY(), 0f });
        }
        abbotWasLanding = landing;

        float t = advanceEnemyAnim(boss, key + "#" + state, delta);
        TextureRegion frame = pickAbbotFrame(am, key, state, action, phase, t);
        boolean scripted = !key.equals("abbot_idle") && !key.equals("abbot_walk");

        // Warna
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 18f);
        if (boss.isFrozen()) {
            batch.setColor(Color.SKY);
        } else if (boss.isStunnedOrFrozen() && !key.equals("abbot_stagger")) {
            batch.setColor(Color.YELLOW);
        } else if (!boss.isAwake()) {
            batch.setColor(0.7f, 0.7f, 0.75f, 1f);
        } else if (boss.isTelegraphingAttack() && !key.equals("abbot_awaken") && !key.equals("abbot_phase")) {
            // ancang-ancang: semburat merah ringan di atas pose ancang-ancang
            batch.setColor(1f, 0.7f + 0.3f * pulse, 0.7f + 0.3f * pulse, 1f);
        } else {
            batch.setColor(Color.WHITE);
        }

        float shakeX = 0f;
        float scaleX = 1f;
        float scaleY = 1f;
        float rotation = 0f;
        float bobY = 0f;
        if (key.equals("abbot_walk") && !ABBOT_USE_WALK_SHEET) {
            // Langkah berat: 2 langkah per detik. Badan turun & sedikit gepeng saat kaki menapak,
            // naik saat melangkah, dan condong ke arah jalan.
            float step = (float) Math.abs(Math.sin(t * Math.PI * 2f));
            bobY = step * 4f;
            scaleY = 0.97f + 0.03f * step;
            scaleX = 1.02f - 0.02f * step;
            rotation = -3f;
        }
        if (boss.isStunnedOrFrozen() && !boss.isFrozen() && !key.equals("abbot_stagger")) {
            shakeX = (float) Math.sin(t * 60f) * 2f;
        } else if (!scripted && action instanceof LeapSlamAction && ((LeapSlamAction) action).isAirborne()) {
            scaleX = 0.94f;
            scaleY = 1.08f;
        }

        float w = frame.getRegionWidth() * ABBOT_SCALE;
        float h = frame.getRegionHeight() * ABBOT_SCALE;
        float feetPad = ABBOT_FEET_PAD * ABBOT_SCALE;
        float drawX = boss.getX() + boss.getWidth() / 2f - w / 2f + shakeX;
        float drawY = boss.getY() - feetPad + bobY;
        float dir = boss.isFacingRight() ? 1f : -1f;
        // Sel lebar (combo/palm/charge/pilar) tetap berpusat di badan, jadi cukup dicenter seperti idle
        batch.draw(frame, drawX, drawY, w / 2f, feetPad, w, h, dir * scaleX, scaleY, dir * rotation);
        batch.setColor(Color.WHITE);
        drawAbbotFlameBeam(boss, action);
    }

    /** Api Flame Palm: diputar sesuai bidikan, bertumpu di telapak, membesar cepat saat mulai menyembur. */
    private void drawAbbotFlameBeam(FallenAbbotBoss boss, EnemyActionStrategy action) {
        if (!(action instanceof FlameBlastAction)) return;
        FlameBlastAction fb = (FlameBlastAction) action;
        boolean active = fb.getPhase() == FlameBlastAction.Phase.ACTIVE;
        boolean fading = fb.getPhase() == FlameBlastAction.Phase.RECOVERY && fb.getPhaseTime() < 0.15f;
        if (!active && !fading) return;
        TextureRegion[] beam = AssetManager.getInstance().getFrames("abbot_flame_beam");
        if (beam == null) return;
        TextureRegion region = beam[0];
        float w = region.getRegionWidth() * ABBOT_SCALE;
        float h = region.getRegionHeight() * ABBOT_SCALE;
        float originX = 75f * ABBOT_SCALE;
        float originY = h - 95f * ABBOT_SCALE;   // y libGDX naik ke atas
        float grow = active ? Math.min(1f, 0.35f + fb.getPhaseTime() / 0.08f) : 1f;
        float flicker = 1f + 0.04f * (float) Math.sin(fb.getPhaseTime() * 60f);
        float alpha = fading ? 1f - fb.getPhaseTime() / 0.15f : 1f;
        float dir = boss.isFacingRight() ? 1f : -1f;
        float ox = fb.getOriginX(boss);
        float oy = fb.getOriginY(boss);
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(region, ox - originX, oy - originY, originX, originY, w, h,
                dir * grow * flicker, flicker, dir * fb.getAimDeg());
        batch.setColor(Color.WHITE);
    }

    /** Pilar api (frame dari fase hitbox pilar) dan ledakan pendaratan. */
    private void drawBossVfx(float delta) {
        AssetManager am = AssetManager.getInstance();
        TextureRegion[] pillar = am.getFrames("vfx_pillar");
        if (pillar != null) {
            for (Enemy enemy : activeEnemies) {
                for (Hitbox hb : enemy.getExtraAttackHitboxes()) {
                    if (hb.isFinished()) continue;
                    float p = hb.getPhaseProgress();
                    int idx;
                    switch (hb.getCurrentPhase()) {
                        case STARTUP:  idx = p < 0.5f ? 0 : (p < 0.85f ? 1 : 2); break; // lingkaran bara = peringatan
                        case ACTIVE:   idx = p < 0.35f ? 3 : (p < 0.7f ? 4 : 5); break; // pilar menyala = damage
                        default:       idx = p < 0.5f ? 6 : 7; break;                 // padam
                    }
                    TextureRegion f = pillar[idx];
                    float w = f.getRegionWidth() * VFX_PILLAR_SCALE;
                    float h = f.getRegionHeight() * VFX_PILLAR_SCALE;
                    float cx = hb.getX() + hb.getWidth() / 2f;
                    float bottom = hb.getY() - 6f * VFX_PILLAR_SCALE; // dasar api di baris 330 dari 336
                    batch.draw(f, cx - w / 2f, bottom, w, h);
                }
            }
        }
        TextureRegion[] impact = am.getFrames("vfx_impact");
        for (int i = abbotImpacts.size() - 1; i >= 0; i--) {
            float[] fx = abbotImpacts.get(i);
            fx[2] += delta;
            int idx = (int) (fx[2] / 0.09f);
            if (impact == null || idx >= impact.length) {
                abbotImpacts.remove(i);
                continue;
            }
            TextureRegion f = impact[idx];
            float w = f.getRegionWidth() * VFX_IMPACT_SCALE;
            float h = f.getRegionHeight() * VFX_IMPACT_SCALE;
            batch.draw(f, fx[0] - w / 2f, fx[1] - 4f * VFX_IMPACT_SCALE, w, h);
        }
    }

    /** Animasi kematian Fallen Abbot: kena -> terpental -> berlutut -> roboh, lalu memudar. */
    private void drawAbbotCorpse(float delta) {
        if (!abbotCorpseActive) return;
        AssetManager am = AssetManager.getInstance();
        if (am.getFrames("abbot_hurt") == null) {
            abbotCorpseActive = false;
            return;
        }
        abbotCorpseTime += delta;
        float t = abbotCorpseTime;
        int index = t < 0.15f ? 0 : t < 0.40f ? 1 : t < 0.70f ? 2 : 3;
        float alpha = 1f;
        if (t > ABBOT_DEATH_HOLD) {
            alpha = Math.max(0f, 1f - (t - ABBOT_DEATH_HOLD) / ABBOT_DEATH_FADE);
        }
        if (alpha <= 0f) {
            abbotCorpseActive = false;
            return;
        }
        TextureRegion frame = abbotFrame(am, "abbot_hurt", index);
        float w = frame.getRegionWidth() * ABBOT_SCALE;
        float h = frame.getRegionHeight() * ABBOT_SCALE;
        float feetPad = ABBOT_FEET_PAD * ABBOT_SCALE;
        float dir = abbotCorpseFacingRight ? 1f : -1f;
        // Api padam: makin gelap & transparan saat memudar
        float dim = 0.55f + 0.45f * alpha;
        batch.setColor(dim, dim, dim, alpha);
        batch.draw(frame, abbotCorpseCenterX - w / 2f, abbotCorpseY - feetPad, w / 2f, feetPad, w, h, dir, 1f, 0f);
        batch.setColor(Color.WHITE);
    }

    private TextureRegion abbotFrame(AssetManager am, String key, int index) {
        TextureRegion[] frames = am.getFrames(key);
        return frames[Math.max(0, Math.min(frames.length - 1, index))];
    }

    /** Memilih frame sheet serangan Fallen Abbot sesuai fase serangan. */
    private TextureRegion pickAbbotFrame(AssetManager am, String key, String state, EnemyActionStrategy action,
                                         Hitbox.Phase phase, float t) {
        switch (key) {
            case "abbot_awaken":
            case "abbot_phase":
                return am.getAnimation(key).getKeyFrame(t, false);
            case "abbot_walk":
                return am.getAnimation(ABBOT_USE_WALK_SHEET ? "abbot_walk" : "abbot_idle").getKeyFrame(t, true);
            case "abbot_idle":
                return am.getAnimation(key).getKeyFrame(t, true);
            case "abbot_stagger": {
                // stagger 1.5 dtk: kena -> terpental -> berlutut -> menopang -> bangkit -> kuda-kuda
                float[] until = {0.12f, 0.30f, 0.55f, 0.95f, 1.15f, 1.35f, 99f};
                for (int i = 0; i < until.length; i++) {
                    if (t < until[i]) return abbotFrame(am, "abbot_hurt", i);
                }
                return abbotFrame(am, "abbot_hurt", 6);
            }
            case "abbot_summon":
                return abbotFrame(am, "abbot_awaken", t < 0.2f ? 2 : 3); // mengaum, kepalan mengepal
            case "abbot_combo": {
                // 1 tarik kepalan, 2 ayun kepalan berapi ke belakang, 3 pukulan lurus, 4 pukulan api + ledakan, 6 pulih.
                // Frame ACTIVE selalu pose dengan kepalan di depan, sama dengan posisi hitbox.
                int step = action instanceof ComboAction ? ((ComboAction) action).getStepIndex() : 0;
                boolean startup = phase == null || phase == Hitbox.Phase.STARTUP;
                if (step == 0) return abbotFrame(am, key, startup ? 1 : 3);
                if (step == 1) return abbotFrame(am, key, startup ? 2 : 3);
                if (startup) return abbotFrame(am, key, 2);
                return abbotFrame(am, key, phase == Hitbox.Phase.ACTIVE ? 4 : 6);
            }
            case "abbot_palm": {
                // 1 tarik, 2 dorong telapak, 6 telapak terbuka (api digambar terpisah & diputar), 4 pulih
                if (action instanceof FlameBlastAction) {
                    FlameBlastAction fb = (FlameBlastAction) action;
                    if (fb.getPhase() == FlameBlastAction.Phase.WINDUP) return abbotFrame(am, key, t < 0.35f ? 1 : 2);
                    if (fb.getPhase() == FlameBlastAction.Phase.ACTIVE) return abbotFrame(am, key, 6);
                    return abbotFrame(am, key, fb.getPhaseTime() < 0.15f ? 6 : 4);
                }
                if (phase == null || phase == Hitbox.Phase.STARTUP) return abbotFrame(am, key, t < 0.35f ? 1 : 2);
                return abbotFrame(am, key, phase == Hitbox.Phase.ACTIVE ? 3 : (t < 0.2f ? 3 : 4));
            }
            case "abbot_charge": {
                // 0 ancang-ancang + debu, 1/2/4 menerjang (loop), 5 berhenti + ledakan
                if (phase == null || phase == Hitbox.Phase.STARTUP) return abbotFrame(am, key, 0);
                if (phase == Hitbox.Phase.ACTIVE) {
                    int[] loop = {1, 2, 4};
                    return abbotFrame(am, key, loop[(int) (t / 0.09f) % loop.length]);
                }
                return abbotFrame(am, key, 5);
            }
            case "abbot_pillar": {
                if (action instanceof LeapSlamAction) {
                    // Meteor Drop: jongkok -> melambung (uppercut) -> mendarat meninju tanah
                    LeapSlamAction leap = (LeapSlamAction) action;
                    if (leap.isWindingUp()) return abbotFrame(am, key, 1);
                    if (leap.isAirborne()) return abbotFrame(am, key, 6);
                    return abbotFrame(am, key, t < 0.15f ? 5 : 3);
                }
                // Fire Pillars: meninju tanah tiap pilar muncul (pilar setiap ~0.375 dtk di fase 2)
                int[] seq = {1, 2, 3, 5, 3, 5, 6, 7};
                float[] until = {0.10f, 0.25f, 0.38f, 0.58f, 0.75f, 0.95f, 1.15f, 99f};
                for (int i = 0; i < seq.length; i++) {
                    if (t < until[i]) return abbotFrame(am, key, seq[i]);
                }
                return abbotFrame(am, key, 7);
            }
            default:
                return am.getAnimation("abbot_idle").getKeyFrame(t, true);
        }
    }

    /** Diving Harpy: pose miring saat menukik, kepak sayap selain itu. */
    private void drawHarpySprite(DivingHarpy harpy, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("harpy_fly") == null) return;

        String key = "harpy_fly";
        if (harpy.isDiving() && am.getAnimation("harpy_dive") != null) {
            key = "harpy_dive";
        }

        float t = advanceEnemyAnim(harpy, key, delta);
        TextureRegion frame = am.getAnimation(key).getKeyFrame(t, true);

        tintForStatus(harpy);
        float w = frame.getRegionWidth() * HARPY_SCALE;
        float h = frame.getRegionHeight() * HARPY_SCALE;
        // Titik pusat badan di sel ditempel ke tengah hitbox; flip bertumpu di titik itu
        float originX = HARPY_BODY_CX * HARPY_SCALE;
        float originY = h - HARPY_BODY_CY * HARPY_SCALE; // y libGDX naik ke atas
        float centerX = harpy.getX() + harpy.getWidth() / 2f;
        float centerY = harpy.getY() + harpy.getHeight() / 2f;
        batch.draw(frame, centerX - originX, centerY - originY, originX, originY, w, h,
                harpy.isFacingRight() ? 1f : -1f, 1f, 0f);
        batch.setColor(Color.WHITE);
    }

    private void renderCharacterSprites(float delta) {
        batch.setProjectionMatrix(worldCamera.combined);
        batch.begin();

        // Kosongkan data animasi milik musuh yang sudah tidak aktif
        enemyLastAnimMap.keySet().retainAll(activeEnemies);
        enemyAnimTimeMap.keySet().retainAll(activeEnemies);
        enemyPrevXMap.keySet().retainAll(activeEnemies);

        for (Enemy enemy : activeEnemies) {
            if (!enemy.isAlive()) continue;
            if (enemy instanceof TempleMonk) {
                drawMonkSprite((TempleMonk) enemy, delta);
            } else if (enemy instanceof ShurikenNinja) {
                drawNinjaSprite((ShurikenNinja) enemy, delta);
            } else if (enemy instanceof DivingHarpy) {
                drawHarpySprite((DivingHarpy) enemy, delta);
            } else if (enemy instanceof FallenAbbotBoss) {
                drawAbbotSprite((FallenAbbotBoss) enemy, delta);
            }
        }

        drawAbbotCorpse(delta);
        drawBossVfx(delta);

        // Sprite proyektil (shuriken)
        for (Projectile proj : activeWorldProjectiles) {
            ProjectileSprites.draw(batch, proj);
        }

        String animKey = "Meong_Idle";
        PlayerState state = player.getStateMachine().getCurrentState();
        if (state instanceof AttackState) {
            AttackState attackState = (AttackState) state;
            String sequence = player.getComboManager().getSequenceString();
            String baseAttackKey;
            if (attackState.getAttackData() != null && attackState.getAttackData().isHeavy()) {
                if (sequence.endsWith("L, L, H")) {
                    baseAttackKey = "Meong_LLH_3";
                } else if (sequence.endsWith("H, H")) {
                    baseAttackKey = "Meong_HH_2";
                } else {
                    baseAttackKey = "Meong_Heavy";
                }
            } else if (sequence.endsWith("L, L, L")) {
                baseAttackKey = "Meong_LLL_3";
            } else if (sequence.endsWith("L, L")) {
                baseAttackKey = "Meong_LLL_2";
            } else {
                baseAttackKey = "Meong_Light";
            }
            animKey = baseAttackKey + "#" + sequence;
        } else if (state instanceof DashState) {
            animKey = "Meong_Dash";
        } else if (state instanceof JumpState || state instanceof SeismicSlamState) {
            animKey = player.getVelocityY() > -60f ? "Meong_MauLompat" : "Meong_Lompat";
        } else if (state instanceof MoveState) {
            animKey = "Meong_Run";
        }

        if (!animKey.equals(lastAnimKey)) {
            playerAnimTime = 0f;
            lastAnimKey = animKey;
        } else {
            playerAnimTime += delta;
        }

        String lookupKey = animKey.contains("#") ? animKey.substring(0, animKey.indexOf("#")) : animKey;
        Animation<TextureRegion> animation = AssetManager.getInstance().getAnimation(lookupKey);
        if (animation == null) {
            animation = AssetManager.getInstance().getAnimation("Meong_Idle");
        }

        if (animation != null) {
            TextureRegion frame = animation.getKeyFrame(playerAnimTime);
            if (player.isInvincible()) {
                batch.setColor(Color.CYAN);
            } else if (state instanceof RootedState) {
                batch.setColor(Color.BROWN);
            } else {
                batch.setColor(Color.WHITE);
            }

            boolean isJumpAnimation = lookupKey.equals("Meong_MauLompat") || lookupKey.equals("Meong_Lompat");
            boolean isAttackAnimation = lookupKey.equals("Meong_Light")
                    || lookupKey.equals("Meong_Heavy")
                    || lookupKey.startsWith("Meong_LLL")
                    || lookupKey.startsWith("Meong_HH")
                    || lookupKey.startsWith("Meong_LLH");
            float drawWidth;
            float drawHeight;
            float xOffset;
            float drawY;

            if (isJumpAnimation) {
                drawWidth = 62f;
                drawHeight = 78f;
                xOffset = player.isFacingRight() ? 2f : -2f;
                drawY = player.getY() - 2f;
            } else if (isAttackAnimation) {
                drawWidth = 140f;
                drawHeight = 140f;
                xOffset = player.isFacingRight() ? 14f : -14f;
                drawY = player.getY() - 36f;
            } else if (lookupKey.equals("Meong_Dash")) {
                // Sheet dash memakai sel yang sama dengan Run (339x306), jadi ukurannya disamakan
                drawWidth = 140f;
                drawHeight = 140f;
                xOffset = player.isFacingRight() ? 14f : -14f;
                drawY = player.getY() - 24f;
            } else {
                drawWidth = 140f;
                drawHeight = 140f;
                xOffset = player.isFacingRight() ? 14f : -14f;
                drawY = player.getY() - (lookupKey.equals("Meong_Run") ? 20f : 28f);
            }

            float drawX = player.getX() + player.getWidth() / 2f - drawWidth / 2f + xOffset;
            if (player.isFacingRight()) {
                batch.draw(frame, drawX, drawY, drawWidth, drawHeight);
            } else {
                batch.draw(frame, drawX + drawWidth, drawY, -drawWidth, drawHeight);
            }
            batch.setColor(Color.WHITE);
        }
        batch.end();
    }

    private void renderHUD() {
        PlayerAttributes attr = player.getAttributes();
        float barX = 20f;
        float barY = uiCamera.viewportHeight - 40f;

        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(Color.BLACK);
        shapeRenderer.rect(barX, barY, 200, 16);
        shapeRenderer.setColor(Color.FIREBRICK);
        shapeRenderer.rect(barX, barY, 200 * ((float) attr.getCurrentHP() / attr.getMaxHP()), 16);

        shapeRenderer.setColor(Color.BLACK);
        shapeRenderer.rect(barX, barY - 20, 200, 12);
        shapeRenderer.setColor(Color.FOREST);
        shapeRenderer.rect(barX, barY - 20, 200 * (attr.getCurrentStamina() / attr.getMaxStamina()), 12);

        float flaskX = barX;
        float flaskY = barY - 38;
        for (int i = 0; i < attr.getMaxHealCharges(); i++) {
            shapeRenderer.setColor(Color.BLACK);
            shapeRenderer.rect(flaskX + (i * 22), flaskY, 18, 12);
            if (i < attr.getHealCharges()) {
                shapeRenderer.setColor(Color.LIME);
                shapeRenderer.rect(flaskX + (i * 22) + 2, flaskY + 2, 14, 8);
            }
        }

        // Bar HP boss di bawah layar
        boolean showBossBar = activeBoss != null && activeBoss.isAwake() && activeBoss.isAlive();
        float bossBarW = 520f;
        float bossBarX = (uiCamera.viewportWidth - bossBarW) / 2f;
        float bossBarY = 48f;
        if (showBossBar) {
            shapeRenderer.setColor(Color.BLACK);
            shapeRenderer.rect(bossBarX - 2, bossBarY - 2, bossBarW + 4, 18);
            shapeRenderer.setColor(activeBoss.isInvulnerable() ? Color.GRAY : Color.FIREBRICK);
            shapeRenderer.rect(bossBarX, bossBarY, bossBarW * ((float) activeBoss.getHp() / activeBoss.getMaxHp()), 14);
            // Penanda ambang fase 2 (50%)
            shapeRenderer.setColor(Color.WHITE);
            shapeRenderer.rect(bossBarX + bossBarW * 0.5f - 1, bossBarY, 2, 14);
            // Poise: kalau penuh, boss stagger
            shapeRenderer.setColor(Color.BLACK);
            shapeRenderer.rect(bossBarX - 2, bossBarY - 9, bossBarW + 4, 6);
            shapeRenderer.setColor(Color.GOLD);
            shapeRenderer.rect(bossBarX, bossBarY - 8, bossBarW * Math.min(1f, activeBoss.getPoiseRatio()), 4);
        }

        if (upgradeStation != null && upgradeStation.isMenuOpen()) {
            float modalW = 460f;
            float modalH = 210f;
            float modalX = (uiCamera.viewportWidth - modalW) / 2f;
            float modalY = (uiCamera.viewportHeight - modalH) / 2f;

            shapeRenderer.setColor(new Color(0.06f, 0.08f, 0.12f, 0.95f));
            shapeRenderer.rect(modalX, modalY, modalW, modalH);

            shapeRenderer.setColor(Color.FOREST);
            shapeRenderer.rect(modalX, modalY + modalH - 6, modalW, 6);
        }
        shapeRenderer.end();

        batch.setProjectionMatrix(uiCamera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        font.draw(batch, "HP: " + attr.getCurrentHP() + "/" + attr.getMaxHP(), barX + 5, barY + 13);
        font.draw(batch, "SP: " + (int) attr.getCurrentStamina() + "/" + (int) attr.getMaxStamina(), barX + 5,
                barY - 10);
        font.draw(batch, "Flasks: " + attr.getHealCharges() + "/" + attr.getMaxHealCharges() + " [E/H: Heal]",
                flaskX + 74, flaskY + 11);

        font.setColor(Color.GOLD);
        font.draw(batch, "LVL " + attr.getLevel() + " | XP: " + attr.getCurrentXP() + "/" + attr.getNextLevelXP() +
                " | Unspent Points: " + attr.getAttributePoints(), barX, barY - 48);

        font.setColor(Color.ORANGE);
        String account = AuthSession.getInstance().isLoggedIn()
                ? AuthSession.getInstance().getUsername()
                : "Guest (offline)";
        long pending = ScoreTracker.getInstance().getPendingScore();
        String scoreText = "Score: " + ScoreTracker.getInstance().getCurrentScore()
                + (pending > 0 ? " (+" + pending + " pending)" : "");
        font.draw(batch, scoreText + " | " + account + " | F9 submit | ESC pause", barX, barY - 30);

        font.setColor(Color.WHITE);
        font.draw(batch, "State: " + player.getStateMachine().getCurrentStateName(), barX, barY - 68);
        font.draw(batch, "Weapon: " + player.getAttackStrategy().getWeaponName(), barX, barY - 86);
        font.setColor(Color.CYAN);
        font.draw(batch, "Combo: [" + player.getComboManager().getSequenceString() + "]", barX, barY - 104);
        if (player.isGodMode()) {
            font.setColor(Color.GOLD);
            font.draw(batch, "GOD MODE (F10)", barX, barY - 122);
        }

        if (showBossBar) {
            font.setColor(Color.WHITE);
            font.draw(batch, activeBoss.getName() + "  -  " + activeBoss.getPhaseName(), bossBarX, bossBarY + 32);
        }
        if (bossBannerTimer > 0f && bossBannerText != null) {
            bossBannerTimer -= Gdx.graphics.getDeltaTime();
            font.setColor(Color.GOLD);
            font.draw(batch, bossBannerText, uiCamera.viewportWidth / 2f - bossBannerText.length() * 4f,
                    uiCamera.viewportHeight / 2f + 120f);
        }

        GameManager gm = GameManager.getInstance();
        float rightX = uiCamera.viewportWidth - 360f;
        font.setColor(Color.WHITE);
        font.draw(batch, "REGION: " + gm.getCurrentRegion().getDisplayName(), rightX, barY);
        font.draw(batch,
                "[F1] Temple (Monk Dash): "
                        + (gm.isRegionCompleted(GameManager.Region.FORGOTTEN_TEMPLE) ? "CLEARED" : "LOCKED"),
                rightX, barY - 20);
        font.draw(batch,
                "[F2] Foundry (Seismic Slam): "
                        + (gm.isRegionCompleted(GameManager.Region.ASHEN_FOUNDRY) ? "CLEARED" : "LOCKED"),
                rightX, barY - 40);
        font.draw(batch,
                "[F3] Spire (Glacial Orb): "
                        + (gm.isRegionCompleted(GameManager.Region.OVERGROWN_SPIRE) ? "CLEARED" : "LOCKED"),
                rightX, barY - 60);
        font.draw(batch,
                "[F4] Final Region: " + (gm.isFinalRegionUnlocked() ? "PORTAL UNLOCKED" : "SEALED (Need 3 regions)"),
                rightX, barY - 80);

        if (upgradeStation != null && upgradeStation.isMenuOpen()) {
            float modalW = 460f;
            float modalH = 210f;
            float modalX = (uiCamera.viewportWidth - modalW) / 2f;
            float modalY = (uiCamera.viewportHeight - modalH) / 2f;

            font.setColor(Color.GREEN);
            font.draw(batch, "=== CHARACTER UPGRADE ALTAR ===", modalX + 90f, modalY + modalH - 20f);
            font.setColor(Color.GOLD);
            font.draw(batch,
                    "Available Attribute Points: " + attr.getAttributePoints() + " | Level: " + attr.getLevel(),
                    modalX + 30f, modalY + modalH - 45f);

            font.setColor(Color.WHITE);
            font.draw(batch, "[1] Vitality:  " + attr.getVitality() + " -> Increases Max HP (" + attr.getMaxHP() + ")",
                    modalX + 30f, modalY + modalH - 75f);
            font.draw(batch,
                    "[2] Strength:  " + attr.getStrength() + " -> Primary Phys Dmg ("
                            + String.format("%.0f%%", attr.getPhysicalDamageScaling() * 100) + ")",
                    modalX + 30f, modalY + modalH - 95f);
            font.draw(batch,
                    "[3] Endurance: " + attr.getEndurance() + " -> Max Stamina (" + (int) attr.getMaxStamina() + ")",
                    modalX + 30f, modalY + modalH - 115f);
            font.draw(batch,
                    "[4] Dexterity: " + attr.getDexterity() + " -> Reduces Recovery ("
                            + String.format("%.0f%% speed", attr.getRecoverySpeedMultiplier() * 100) + ")",
                    modalX + 30f, modalY + modalH - 135f);

            font.setColor(Color.LIGHT_GRAY);
            font.draw(batch, "Press [1 - 4] to Allocate Points | [F / ESC] Close Altar", modalX + 40f, modalY + 30f);
        }

        float botY = groundY - 15f;
        font.setColor(Color.LIGHT_GRAY);
        font.draw(batch, "A/D: Move | W/UP: JUMP | S/DOWN: Drop Platform | SPACE: Dash | F/ENTER: Interact", 20, botY);
        font.draw(batch, "J: Light | K: Heavy | E/H: Heal | U: Slam | I: Orb | T: Hub | F12: Debug | ESC: Pause", 20,
                botY - 20);

        font.setColor(Color.YELLOW);
        float logY = groundY + 140f;
        for (int i = 0; i < recentLogs.size(); i++) {
            font.draw(batch, recentLogs.get(i), 20, logY - (i * 18));
        }

        batch.end();
    }

    private void showBossBanner(String text) {
        bossBannerText = text;
        bossBannerTimer = 2.5f;
    }

    /** Boss wilayah kalah: wilayah selesai dan upgrade wilayah itu terbuka (menggantikan jalan pintas F1-F3). */
    private void onRegionBossDefeated(BossEnemy boss) {
        if (boss instanceof FallenAbbotBoss) {
            abbotCorpseActive = true;
            abbotCorpseTime = 0f;
            abbotCorpseCenterX = boss.getX() + boss.getWidth() / 2f;
            abbotCorpseY = boss.getGroundY();
            abbotCorpseFacingRight = boss.isFacingRight();
        }
        GameManager gm = GameManager.getInstance();
        GameManager.Region region = gm.getCurrentRegion();
        GameManager.Ability reward = null;
        switch (region) {
            case FORGOTTEN_TEMPLE:
                reward = GameManager.Ability.MONK_DASH;
                break;
            case ASHEN_FOUNDRY:
                reward = GameManager.Ability.SEISMIC_SLAM;
                break;
            case OVERGROWN_SPIRE:
                reward = GameManager.Ability.GLACIAL_ORB;
                break;
            default:
                break;
        }
        gm.completeRegion(region);
        showBossBanner("REGION CLEARED");
        if (reward != null && !gm.hasAbility(reward)) {
            gm.unlockAbility(reward);
            notificationPopup.showAbilityUnlocked(reward.getAbilityName());
            player.getAttributes().notifyCombatLog("Defeated " + boss.getName() + "! Unlocked " + reward.getAbilityName() + ".");
        } else {
            player.getAttributes().notifyCombatLog("Defeated " + boss.getName() + "!");
        }
        SaveManager.getInstance().saveGame(player, null);
    }

    private void handlePlayerDeath() {
        submitRunScore("Run ended (death)");
        player.getAttributes().notifyCombatLog("You have perished! Respawning at last activated checkpoint...");
        if (lastActivatedCheckpoint != null && lastActivatedCheckpoint.getRegion() != GameManager.Region.TUTORIAL_HUB) {
            setRegion(lastActivatedCheckpoint.getRegion());
            player.respawn(lastActivatedCheckpoint.getRespawnX(), lastActivatedCheckpoint.getRespawnY());
        } else {
            setRegion(GameManager.Region.TUTORIAL_HUB);
            player.respawn(hubSpawnX, hubSpawnY);
        }
        snapCameraToPlayer();
    }

    /**
     * Submits unsubmitted run score safely without erasing guest or failed scores.
     */
    private void submitRunScore(final String reason) {
        long total = ScoreTracker.getInstance().finalizeRunScore();
        if (total <= 0L) {
            return;
        }
        if (!AuthSession.getInstance().isLoggedIn()) {
            player.getAttributes().notifyCombatLog(reason + ": score " + total + " saved locally (sign in to submit)");
            return;
        }
        final long scoreToSubmit = ScoreTracker.getInstance().beginSubmission();
        if (scoreToSubmit <= 0L) {
            return;
        }
        player.getAttributes().notifyCombatLog(reason + ": uploading score " + scoreToSubmit + "...");
        ApiClient.getInstance().submitScore(scoreToSubmit, new ApiClient.ApiCallback() {
            @Override
            public void onComplete(boolean success, String responseBody, String errorMessage) {
                if (success) {
                    ScoreTracker.getInstance().confirmSubmissionSuccess(scoreToSubmit);
                    player.getAttributes().notifyCombatLog("Score " + scoreToSubmit + " saved to leaderboard.");
                    notificationPopup.show("SCORE SUBMITTED", scoreToSubmit + " pts uploaded", Color.LIME);
                } else {
                    ScoreTracker.getInstance().markSubmissionFailed();
                    player.getAttributes().notifyCombatLog(
                            "Score upload failed (" + errorMessage + "). " + scoreToSubmit + " pts kept for retry.");
                }
            }
        });
    }

    private void handleDebugKeys() {
        if (player.getStateMachine().getCurrentState() instanceof ComboRecoveryState)
            return;
        GameManager gm = GameManager.getInstance();

        if (upgradeStation != null && upgradeStation.isMenuOpen()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
                if (upgradeStation.upgrade(player, AttributeType.VITALITY))
                    SaveManager.getInstance().saveGame(player, null);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
                if (upgradeStation.upgrade(player, AttributeType.STRENGTH))
                    SaveManager.getInstance().saveGame(player, null);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
                if (upgradeStation.upgrade(player, AttributeType.ENDURANCE))
                    SaveManager.getInstance().saveGame(player, null);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) {
                if (upgradeStation.upgrade(player, AttributeType.DEXTERITY))
                    SaveManager.getInstance().saveGame(player, null);
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.T) || Gdx.input.isKeyJustPressed(Input.Keys.B)) {
            setRegion(GameManager.Region.TUTORIAL_HUB);
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
            SaveManager.getInstance().saveGame(player, null);
            player.getAttributes().notifyCombatLog("Progression saved locally!");
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
            gm.completeRegion(GameManager.Region.FORGOTTEN_TEMPLE);
            gm.unlockAbility(GameManager.Ability.MONK_DASH);
            player.getAttributes().notifyCombatLog("Cleared Forgotten Temple! Unlocked Monk Dash.");
            notificationPopup.showAbilityUnlocked(GameManager.Ability.MONK_DASH.getAbilityName());
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
            gm.completeRegion(GameManager.Region.ASHEN_FOUNDRY);
            gm.unlockAbility(GameManager.Ability.SEISMIC_SLAM);
            player.getAttributes().notifyCombatLog("Cleared Ashen Foundry! Unlocked Seismic Slam.");
            notificationPopup.showAbilityUnlocked(GameManager.Ability.SEISMIC_SLAM.getAbilityName());
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
            gm.completeRegion(GameManager.Region.OVERGROWN_SPIRE);
            gm.unlockAbility(GameManager.Ability.GLACIAL_ORB);
            player.getAttributes().notifyCombatLog("Cleared Overgrown Spire! Unlocked Glacial Orb.");
            notificationPopup.showAbilityUnlocked(GameManager.Ability.GLACIAL_ORB.getAbilityName());
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) {
            if (gm.isFinalRegionUnlocked()) {
                setRegion(GameManager.Region.HOLLOW_ALTARS);
            } else {
                player.getAttributes().notifyCombatLog("The Hollow Altars remain sealed! Clear all 3 regions first.");
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            GameManager.Region curRegion = gm.getCurrentRegion();
            if (curRegion != GameManager.Region.TUTORIAL_HUB && activeArenaMap != null) {
                loadArenaMap(curRegion, activeArenaMap.getMapPath());
            }
            setRegion(curRegion);
            player.getAttributes().refillHealCharges();
            player.getAttributes().notifyCombatLog("Reloaded Tiled map, respawned entities & refilled flasks (3/3)!");
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F9)) {
            submitRunScore("Manual submit");
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F10)) {
            player.setGodMode(!player.isGodMode());
            player.getAttributes().notifyCombatLog("God Mode: " + (player.isGodMode() ? "ON (no damage)" : "OFF"));
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F12)) {
            debugRender = !debugRender;
            player.getAttributes().notifyCombatLog("Debug overlay: " + (debugRender ? "ON" : "OFF"));
        }
    }

    @Override
    public void dispose() {
        hubMapManager.dispose();
        for (ArenaMapManager arena : arenaMaps.values()) {
            arena.dispose();
        }
        arenaMaps.clear();
        for (ParallaxBackground bg : regionBackgrounds.values()) {
            bg.dispose();
        }
        regionBackgrounds.clear();
        notificationPopup.dispose();
        pauseStage.dispose();
        checkpointStage.dispose();
    }
}
