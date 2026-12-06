package com.Blasphemeows;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.Blasphemeows.combat.GreatswordAttackStrategy;
import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.combat.SpearAttackStrategy;
import com.Blasphemeows.combat.SwordAttackStrategy;
import com.Blasphemeows.command.InputHandler;
import com.Blasphemeows.core.Checkpoint;
import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.core.SaveData;
import com.Blasphemeows.core.SaveManager;
import com.Blasphemeows.enemy.DivingHarpy;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.enemy.ForgeBrute;
import com.Blasphemeows.enemy.Pyromancer;
import com.Blasphemeows.enemy.ShieldBulwark;
import com.Blasphemeows.enemy.ShurikenNinja;
import com.Blasphemeows.enemy.SlagHurler;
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
import com.Blasphemeows.observer.CombatLogObserver;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.state.AttackState;
import com.Blasphemeows.state.DashState;
import com.Blasphemeows.state.JumpState;
import com.Blasphemeows.state.MoveState;
import com.Blasphemeows.state.PlayerState;
import com.Blasphemeows.state.RootedState;
import com.Blasphemeows.state.SeismicSlamState;
import com.Blasphemeows.systems.AssetManager;
import com.Blasphemeows.world.Platform;
import com.Blasphemeows.world.RegionPortal;
import com.Blasphemeows.world.UpgradeStation;
import com.Blasphemeows.world.WeaponStation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main extends ApplicationAdapter {
    private SpriteBatch batch;
    private ShapeRenderer shapeRenderer;
    private BitmapFont font;

    // Dual cameras: World (smooth follow) and UI (fixed screen space)
    private OrthographicCamera worldCamera;
    private OrthographicCamera uiCamera;

    private Player player;
    private InputHandler inputHandler;
    private EnemyFactory currentEnemyFactory;

    // Player & Enemy Animation state
    private float playerAnimTime = 0f;
    private String lastAnimKey = "";
    private final Map<Enemy, Float> enemyPrevXMap = new HashMap<Enemy, Float>();
    private final Map<Enemy, String> enemyLastAnimMap = new HashMap<Enemy, String>();
    private final Map<Enemy, Float> enemyAnimTimeMap = new HashMap<Enemy, Float>();

    // World entities
    private final List<Enemy> activeEnemies = new ArrayList<Enemy>();
    private final List<Projectile> activeWorldProjectiles = new ArrayList<Projectile>();
    private final List<RegionPortal> activePortals = new ArrayList<RegionPortal>();
    private final List<Platform> activePlatforms = new ArrayList<Platform>();
    private final List<Checkpoint> activeCheckpoints = new ArrayList<Checkpoint>();
    private final List<WeaponStation> activeWeaponStations = new ArrayList<WeaponStation>();
    private UpgradeStation upgradeStation;
    private TrainingDummy hubTrainingDummy;

    private Checkpoint lastActivatedCheckpoint;
    private final List<String> recentLogs = new ArrayList<String>();
    private final float groundY = 80f;

    // Skala sprite Corrupted Monk. Semua animasi (idle/walk/attack/dash) memakai sel yang sama,
    // jadi cukup ubah angka ini kalau mau monk lebih besar / kecil.
    private static final float MONK_SCALE = 0.66f;
    // Jarak (px sprite asli) dari garis kaki ke tepi bawah sel sprite.
    private static final float MONK_FEET_PAD = 12f;
    // Sprite idle monk digambar lebih kecil di sheet-nya (kepala sedikit lebih kecil dari di sheet walk),
    // jadi di-zoom supaya kepalanya sama besar dengan pas jalan. Acuan = animasi walk.
    // Kalau kepala idle masih kelihatan beda, naikin/turunin angka ini (1.1 = +10%).
    private static final float MONK_IDLE_SCALE_MULT = 1.1f;
    // Posisi tengah badan (px sel asli, sprite menghadap kanan) buat nyamain posisi horizontal idle vs walk.
    private static final float MONK_WALK_BODY_CX = 146f;
    private static final float MONK_IDLE_BODY_CX = 150f;

    // Skala sprite Bull Ninja (Shuriken Ninja). Idle/attack/roll/run memakai sel yang sama (92x76),
    // jadi cukup ubah angka ini kalau mau ninja lebih besar / kecil.
    private static final float NINJA_SCALE = 1.1f; // disamakan proporsi kepalanya dengan Corrupted Monk
    // Jarak (px sprite asli) dari garis kaki ke tepi bawah sel sprite.
    private static final float NINJA_FEET_PAD = 4f;

    // Skala sprite Diving Harpy. Semua frame memakai sel yang sama (210x173), jadi cukup ubah angka ini
    // kalau mau harpy lebih besar / kecil.
    private static final float HARPY_SCALE = 0.42f;
    // Titik pusat badan harpy di dalam sel (px sprite asli, dari kiri-atas sel). Titik ini ditempel ke
    // tengah hitbox musuh, jadi hitbox 36x36 selalu pas di badan harpy.
    private static final float HARPY_BODY_CX = 135f;
    private static final float HARPY_BODY_CY = 94f;

    // Skala sprite Seismic Slam (sheet 1152x576, sel 288x288). Skala seragam (nggak di-stretch),
    // 0.32 = tinggi badan Meong kira-kira sama dengan Meong_Idle. Naik/turunkan kalau kegedean/kekecilan.
    private static final float SLAM_SCALE = 0.32f;
    // Titik kaki + tengah badan di dalam sel (px sheet, dari kiri-atas sel). Titik ini ditempel ke
    // tengah-bawah hitbox player, jadi kaki Meong selalu pas di lantai di semua frame.
    // ---- Monk Dash (Meong_MonkDash.png, sheet asli 1069x597, 5 frame beda lebar) ----
    // Skala 0.82 = kepala Meong sama besar dengan Idle (kepala di sheet ini ~41 px, Idle ~33 px).
    // Skala X/Y mengikuti peregangan Idle (140/339 dan 140/306) supaya proporsinya sama.
    private static final float MONK_DASH_K = 0.82f;
    // Per frame: tengah kepala (x, dari kiri frame) dan garis kaki (y, dari atas frame), px sheet.
    private static final float[] MONK_DASH_HEAD_X = { 144f, 179.5f, 194.5f, 213f, 135f };
    private static final float[] MONK_DASH_FEET_Y = { 385f, 386f, 384f, 386f, 384f };

    private static final float SLAM_ANCHOR_X = 150f;
    private static final float SLAM_ANCHOR_Y = 249f;

    // Skala sprite Forge Brute (Lionhead Blacksmith). Idle/walk/attack memakai sel yang sama (247x172),
    // jadi cukup ubah angka ini kalau mau brute lebih besar / kecil. 0.7 = tinggi badan +-80 px.
    private static final float LION_SCALE = 0.7f;
    // Titik anchor di dalam sel (px sprite asli, dari kiri-atas sel): tengah badan & garis kaki.
    // Titik ini ditempel ke tengah-bawah hitbox brute, jadi kaki selalu napak di lantai.
    private static final float LION_BODY_X = 85f;
    private static final float LION_FEET_Y = 163f;
    // Pembagian frame animasi attack (lihat ForgeBrute.WINDUP_TIME / RECOVER_TIME)
    private static final int LION_WINDUP_FRAMES = 11;   // frame 0..10
    private static final int LION_ATTACK_FRAMES = 28;   // total frame di sheet

    // Slag Hurler (golem lava). Sel 180x130, anchor = tengah badan & garis kaki. 0.8 = tinggi +-83 px.
    private static final float SLAG_SCALE = 0.8f;
    private static final float SLAG_BODY_X = 75f;
    private static final float SLAG_FEET_Y = 125f;
    private static final float SLAG_HP_BAR_Y = 90f; // health bar di atas kepala golem
    // Proyektil lava: skala & titik pusat bola di dalam sel
    private static final float SLAG_PROJ_SCALE = 0.9f;
    private static final float SLAG_PROJ_CX = 100f;
    private static final float SLAG_PROJ_CY = 30f;

    // Shield Bulwark (rhino + perisai menara). Sel seragam 173x159 untuk idle/walk/attack.
    // 0.7 = tinggi badan +-98 px. BODY_X/FEET_Y = titik tengah badan & garis kaki di dalam sel (px sprite asli).
    private static final float BULWARK_SCALE = 0.7f;
    private static final float BULWARK_BODY_X = 95f;
    private static final float BULWARK_FEET_Y = 152f;
    private static final float BULWARK_HP_BAR_Y = 104f; // health bar di atas cerobong asap
    // Nature Wizard (Pyromancer). Sel 256x256, titik tengah badan di (118,130) -> ditempel ke tengah hitbox.
    // 0.38 = tinggi badan +-70 px. Naik/turunkan kalau kegedean/kekecilan.
    private static final float WIZ_SCALE = 0.38f;
    private static final float WIZ_BODY_CX = 118f;
    private static final float WIZ_BODY_CY = 130f;
    private static final float WIZ_HP_BAR_DY = 42f;   // health bar di atas kepala (dari tengah badan)
    // Orb: sel 64x64, pusat bola di (40,33). Ekor energi menghadap ke belakang -> diputar sesuai arah terbang.
    private static final float WIZ_ORB_SCALE = 0.7f;
    private static final float WIZ_ORB_CX = 40f;
    private static final float WIZ_ORB_CY = 33f;
    // per orb wizard: {sudut terbang (derajat), umur (detik)}
    private final Map<Projectile, float[]> wizOrbState = new HashMap<Projectile, float[]>();

    // per proyektil: {sudut terbang (derajat), umur (detik)}
    private final Map<Projectile, float[]> slagProjState = new HashMap<Projectile, float[]>();
    // per ledakan: {x tengah, y tengah, umur (detik)}
    private final List<float[]> slagImpacts = new ArrayList<float[]>();

    @Override
    public void create() {
        batch = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
        font = new BitmapFont();

        // 0. Load Sprite Assets
        AssetManager.getInstance().init();

        // 1. Initialize Cameras
        worldCamera = new OrthographicCamera();
        worldCamera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        uiCamera = new OrthographicCamera();
        uiCamera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        // 2. Initialize Player & Attributes (Observer Pattern)
        PlayerAttributes attributes = new PlayerAttributes(10, 10, 10, 10);
        player = new Player(attributes, new SwordAttackStrategy());
        player.setGroundY(groundY);
        player.setY(groundY);

        attributes.registerObserver(new CombatLogObserver() {
            @Override
            public void onCombatLog(String message) {
                super.onCombatLog(message);
                recentLogs.add(message);
                if (recentLogs.size() > 7) {
                    recentLogs.remove(0);
                }
            }
        });

        // 3. Initialize InputHandler & Contextual Interaction Routing
        inputHandler = new InputHandler();
        inputHandler.setInteractionHandler(p -> handleContextualInteraction());

        // 4. Load saved game if exists, otherwise boot into Main Hub
        boolean loaded = SaveManager.getInstance().loadGame(player);
        if (loaded) {
            SaveData save = SaveManager.getInstance().getCurrentSaveData();
            try {
                GameManager.Region savedRegion = GameManager.Region.valueOf(save.lastCheckpointRegion);
                setRegion(savedRegion);
                player.setX(save.respawnX);
                player.setY(save.respawnY);
            } catch (Exception e) {
                setRegion(GameManager.Region.TUTORIAL_HUB);
            }
        } else {
            setRegion(GameManager.Region.TUTORIAL_HUB);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        worldCamera.setToOrtho(false, width, height);
        uiCamera.setToOrtho(false, width, height);
    }

    public void setRegion(GameManager.Region region) {
        GameManager.getInstance().setCurrentRegion(region);
        activePortals.clear();
        activeEnemies.clear();
        activeWorldProjectiles.clear();
        slagProjState.clear();
        slagImpacts.clear();
        wizOrbState.clear();
        activePlatforms.clear();
        activeCheckpoints.clear();
        activeWeaponStations.clear();
        enemyPrevXMap.clear();
        enemyLastAnimMap.clear();
        enemyAnimTimeMap.clear();
        upgradeStation = null;
        hubTrainingDummy = null;

        if (region == GameManager.Region.TUTORIAL_HUB) {
            setupMainHubEnvironment();
        } else {
            setupCombatRegion(region);
        }

        player.getAttributes().notifyCombatLog("Entered: " + region.getDisplayName());
    }

    private void setupMainHubEnvironment() {
        currentEnemyFactory = new TutorialHubEnemyFactory();

        // 1. Central Checkpoint (Red element)
        Checkpoint centralCheckpoint = new Checkpoint("hub_central", "Grand Sanctuary Monolith",
            GameManager.Region.TUTORIAL_HUB, -40f, groundY, 80f, 195f);
        centralCheckpoint.setActivated(true);
        activeCheckpoints.add(centralCheckpoint);
        lastActivatedCheckpoint = centralCheckpoint;

        // 2. Character Upgrade Altar (Green element)
        upgradeStation = new UpgradeStation(-350f, groundY, 120f, 50f);

        // 3. Three Weapon Selection Stations (Three Blue elements)
        activeWeaponStations.add(new WeaponStation(130f, groundY, 32f, 56f, new SwordAttackStrategy()));
        activeWeaponStations.add(new WeaponStation(195f, groundY, 32f, 56f, new GreatswordAttackStrategy()));
        activeWeaponStations.add(new WeaponStation(260f, groundY, 32f, 56f, new SpearAttackStrategy()));

        // 4. Sanctuary Platforms inside the building
        activePlatforms.add(new Platform(-220f, 175f, 110f, 16f, new Color(0.12f, 0.12f, 0.14f, 1f)));
        activePlatforms.add(new Platform(-360f, 265f, 110f, 16f, new Color(0.12f, 0.12f, 0.14f, 1f)));
        activePlatforms.add(new Platform(-50f, 320f, 430f, 16f, new Color(0.12f, 0.12f, 0.14f, 1f)));

        // 5. Target Practice Station (Yellow element)
        hubTrainingDummy = new TrainingDummy(310f, 320f + 16f);
        activeEnemies.add(hubTrainingDummy);

        // --- PATH 1 (Top Left): Mountain Pagoda Parkour -> The Forgotten Temple ---
        activePlatforms.add(new Platform(-540f, 330f, 85f, 16f, new Color(0.16f, 0.20f, 0.22f, 1f)));
        activePlatforms.add(new Platform(-690f, 400f, 80f, 16f, new Color(0.16f, 0.20f, 0.22f, 1f)));
        activePlatforms.add(new Platform(-840f, 470f, 85f, 16f, new Color(0.16f, 0.20f, 0.22f, 1f)));
        activePlatforms.add(new Platform(-1070f, 530f, 180f, 20f, new Color(0.18f, 0.24f, 0.26f, 1f)));
        activePortals.add(new RegionPortal(-1020f, 550f, 56f, 88f,
            GameManager.Region.FORGOTTEN_TEMPLE, Color.TEAL, "Forgotten Temple (Top-Left)"));

        // --- PATH 2 (Left Side): Sunken Botanical Root Parkour -> Overgrown Spire ---
        activePlatforms.add(new Platform(-540f, 120f, 100f, 16f, new Color(0.14f, 0.22f, 0.16f, 1f)));
        activePlatforms.add(new Platform(-700f, 160f, 90f, 16f, new Color(0.14f, 0.22f, 0.16f, 1f)));
        activePlatforms.add(new Platform(-860f, 200f, 100f, 16f, new Color(0.14f, 0.22f, 0.16f, 1f)));
        activePlatforms.add(new Platform(-1080f, 230f, 180f, 20f, new Color(0.15f, 0.25f, 0.18f, 1f)));
        activePortals.add(new RegionPortal(-1030f, 250f, 56f, 88f,
            GameManager.Region.OVERGROWN_SPIRE, Color.CHARTREUSE, "Overgrown Spire (Left)"));

        // --- PATH 3 (Bottom Right): Molten Smelter Girder Path -> Ashen Foundry ---
        activePlatforms.add(new Platform(520f, 95f, 100f, 16f, new Color(0.24f, 0.16f, 0.12f, 1f)));
        activePlatforms.add(new Platform(680f, 120f, 110f, 16f, new Color(0.24f, 0.16f, 0.12f, 1f)));
        activePlatforms.add(new Platform(840f, 95f, 110f, 16f, new Color(0.24f, 0.16f, 0.12f, 1f)));
        activePlatforms.add(new Platform(1020f, 80f, 190f, 20f, new Color(0.26f, 0.18f, 0.14f, 1f)));
        activePortals.add(new RegionPortal(1080f, 80f, 56f, 88f,
            GameManager.Region.ASHEN_FOUNDRY, Color.ORANGE, "Ashen Foundry (Bottom-Right)"));

        // --- PATH 4 (Upper / Far Right): Grand Gothic Buttress Parkour -> The Hollow Altars ---
        activePlatforms.add(new Platform(530f, 350f, 90f, 16f, new Color(0.22f, 0.15f, 0.24f, 1f)));
        activePlatforms.add(new Platform(690f, 420f, 85f, 16f, new Color(0.22f, 0.15f, 0.24f, 1f)));
        activePlatforms.add(new Platform(850f, 480f, 85f, 16f, new Color(0.22f, 0.15f, 0.24f, 1f)));
        activePlatforms.add(new Platform(1040f, 540f, 210f, 20f, new Color(0.24f, 0.16f, 0.26f, 1f)));
        activePortals.add(new RegionPortal(1110f, 560f, 62f, 98f,
            GameManager.Region.HOLLOW_ALTARS, Color.PURPLE, "The Hollow Altars (Right Side)"));
    }

    private void setupCombatRegion(GameManager.Region region) {
        player.setX(160f);
        player.setY(groundY);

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

        // Return portal to Main Hub
        activePortals.add(new RegionPortal(20f, groundY, 46f, 76f,
            GameManager.Region.TUTORIAL_HUB, Color.LIGHT_GRAY, "Return to Main Hub"));

        // Regional Checkpoint
        Checkpoint regionCheckpoint = new Checkpoint(region.name().toLowerCase() + "_checkpoint",
            region.getDisplayName() + " Sanctuary", region, 90f, groundY, 40f, 68f);
        activeCheckpoints.add(regionCheckpoint);
        lastActivatedCheckpoint = regionCheckpoint;

        // Combat platforms for aerial engagement
        activePlatforms.add(new Platform(320f, 140f, 180f, 14f));
        activePlatforms.add(new Platform(560f, 210f, 180f, 14f));
        activePlatforms.add(new Platform(800f, 150f, 180f, 14f));

        // Spawn regional foes (Melee: Corrupted Monk, Ranged: Shadow Ninja, Special: Diving Harpy)
        float spawnStartX = 420f;
        activeEnemies.add(currentEnemyFactory.createMeleeEnemy(spawnStartX, groundY));
        activeEnemies.add(currentEnemyFactory.createRangedEnemy(spawnStartX + 160f, groundY));
        activeEnemies.add(currentEnemyFactory.createSpecialEnemy(spawnStartX + 320f, groundY));
    }

    private void handleContextualInteraction() {
        float px = player.getX();
        float py = player.getY();

        // 1. Checkpoint interaction
        for (Checkpoint cp : activeCheckpoints) {
            if (cp.isPlayerNearby(px, py)) {
                cp.activate(player);
                lastActivatedCheckpoint = cp;
                return;
            }
        }

        // 2. Upgrade Altar interaction
        if (upgradeStation != null && upgradeStation.isPlayerNearby(px, py)) {
            upgradeStation.toggleMenu();
            return;
        }

        // 3. Target Practice dummy mode toggle
        if (hubTrainingDummy != null && Math.abs(px - hubTrainingDummy.getX()) < 65f && Math.abs(py - hubTrainingDummy.getY()) < 65f) {
            hubTrainingDummy.toggleMode();
            player.getAttributes().notifyCombatLog("🎯 Target Practice Mode: " +
                (hubTrainingDummy.isAggressiveMode() ? "AGGRESSIVE (Will Strike Back)" : "PASSIVE (Training Dummy)"));
            return;
        }

        // 4. Weapon Selection Stations
        for (WeaponStation ws : activeWeaponStations) {
            if (ws.isPlayerNearby(px, py)) {
                ws.interact(player);
                SaveManager.getInstance().saveGame(player, lastActivatedCheckpoint);
                return;
            }
        }

        // 5. Portal interactions
        for (RegionPortal portal : activePortals) {
            if (portal.isPlayerNearby(px, py)) {
                if (portal.isLocked()) {
                    player.getAttributes().notifyCombatLog("⛔ " + portal.getLabel() + " is sealed! Clear all 3 branch regions first.");
                    return;
                }
                setRegion(portal.getDestination());
                return;
            }
        }
    }

    @Override
    public void render() {
        float delta = Gdx.graphics.getDeltaTime();
        handleDebugKeys();

        // Check player death and respawn
        if (player.getAttributes().isDead()) {
            handlePlayerDeath();
            return;
        }

        // 1. Update Player Input & Movement/Jump
        float prevY = player.getY();
        inputHandler.handleInput(player);
        player.update(delta);

        // Platform collisions
        for (Platform platform : activePlatforms) {
            platform.resolveCollision(player, prevY);
        }

        // 2. Camera Smoothly Follows the Player (Lerp)
        float targetCamX = player.getX() + player.getWidth() / 2f;
        float targetCamY = Math.max(groundY + (Gdx.graphics.getHeight() / 2f) - 60f, player.getY() + 30f);
        worldCamera.position.x += (targetCamX - worldCamera.position.x) * 5.5f * delta;
        worldCamera.position.y += (targetCamY - worldCamera.position.y) * 5.5f * delta;
        worldCamera.update();
        uiCamera.update();

        // 3. Collect Player Projectiles
        if (!player.getActiveProjectiles().isEmpty()) {
            activeWorldProjectiles.addAll(player.getActiveProjectiles());
            player.getActiveProjectiles().clear();
        }

        // 4. Update Enemies & Collect Enemy Projectiles
        for (int i = activeEnemies.size() - 1; i >= 0; i--) {
            Enemy enemy = activeEnemies.get(i);
            enemy.update(delta, player);

            enemy.drainPendingProjectiles(activeWorldProjectiles);

            for (Hitbox hitbox : player.getActiveHitboxes()) {
                if (hitbox.canHitEnemy(enemy) && hitbox.overlaps(enemy.getX(), enemy.getY(), enemy.getWidth(), enemy.getHeight())) {
                    boolean hitProcessed = enemy.takeHit(hitbox.getDamage(), hitbox.canBreakShield(), player.getX());
                    if (hitProcessed) {
                        hitbox.registerHit(enemy);
                    }
                }
            }

            if (!enemy.isAlive()) {
                int xpEarned = enemy.getXpReward();
                player.getAttributes().addXP(xpEarned);
                player.getAttributes().notifyCombatLog("☠️ Defeated " + enemy.getName() + "! (+" + xpEarned + " XP)");
                enemyPrevXMap.remove(enemy);
                enemyLastAnimMap.remove(enemy);
                enemyAnimTimeMap.remove(enemy);
                activeEnemies.remove(i);
            }
        }

        // 5. Update and Resolve All Projectiles
        for (int i = activeWorldProjectiles.size() - 1; i >= 0; i--) {
            Projectile proj = activeWorldProjectiles.get(i);
            float oldProjX = proj.getX();
            float oldProjY = proj.getY();
            proj.update(delta, groundY);

            if (proj.getType() == Projectile.Type.MOLTEN_SLAG) {
                float[] st = slagProjState.get(proj);
                if (st == null) {
                    st = new float[] {0f, 0f};
                    slagProjState.put(proj, st);
                }
                float mx = proj.getX() - oldProjX;
                float my = proj.getY() - oldProjY;
                // Putar sprite mengikuti arah lintasan
                if (mx != 0f || my != 0f) st[0] = (float) Math.toDegrees(Math.atan2(my, mx));
                st[1] += delta;
            }

            // Orb Nature Wizard (proyektil FIREBALL musuh): simpan arah terbang buat rotasi sprite
            if (proj.getType() == Projectile.Type.FIREBALL && proj.isHostile()) {
                float[] ws = wizOrbState.get(proj);
                if (ws == null) {
                    ws = new float[] {0f, 0f};
                    wizOrbState.put(proj, ws);
                }
                float mx = proj.getX() - oldProjX;
                float my = proj.getY() - oldProjY;
                if (mx != 0f || my != 0f) ws[0] = (float) Math.toDegrees(Math.atan2(my, mx));
                ws[1] += delta;
            }

            if (proj.isActive()) {
                if (proj.isHostile()) {
                    if (proj.overlaps(player.getX(), player.getY(), player.getWidth(), player.getHeight())) {
                        proj.onHitPlayer(player);
                    }
                } else {
                    for (Enemy enemy : activeEnemies) {
                        if (enemy.isAlive() && proj.overlaps(enemy.getX(), enemy.getY(), enemy.getWidth(), enemy.getHeight())) {
                            proj.onHitEnemy(enemy);
                            break;
                        }
                    }
                }
            }

            if (!proj.isActive()) {
                if (proj.getType() == Projectile.Type.MOLTEN_SLAG) {
                    slagImpacts.add(new float[] {
                        proj.getX() + proj.getWidth() / 2f,
                        Math.max(proj.getY() + proj.getHeight() / 2f, groundY + 16f), 0f });
                    slagProjState.remove(proj);
                }
                wizOrbState.remove(proj);
                activeWorldProjectiles.remove(i);
            }
        }

        // Clear Screen with Background color based on current region
        GameManager.Region cur = GameManager.getInstance().getCurrentRegion();
        if (cur == GameManager.Region.TUTORIAL_HUB) {
            ScreenUtils.clear(0.09f, 0.11f, 0.15f, 1f);
        } else if (cur == GameManager.Region.FORGOTTEN_TEMPLE) {
            ScreenUtils.clear(0.12f, 0.16f, 0.14f, 1f);
        } else if (cur == GameManager.Region.ASHEN_FOUNDRY) {
            ScreenUtils.clear(0.18f, 0.11f, 0.08f, 1f);
        } else if (cur == GameManager.Region.OVERGROWN_SPIRE) {
            ScreenUtils.clear(0.08f, 0.15f, 0.12f, 1f);
        } else {
            ScreenUtils.clear(0.15f, 0.08f, 0.18f, 1f);
        }

        // ==========================================
        // 1. RENDER WORLD SHAPES (Lantai, Platform, Musuh, Proyektil)
        // ==========================================
        shapeRenderer.setProjectionMatrix(worldCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Ground platform
        shapeRenderer.setColor(0.18f, 0.18f, 0.20f, 1f);
        shapeRenderer.rect(-10000, 0, 20000, groundY);

        // Floor markers
        shapeRenderer.setColor(0.25f, 0.25f, 0.28f, 1f);
        for (int gx = -4000; gx <= 4000; gx += 200) {
            shapeRenderer.rect(gx, groundY - 10, 4, 10);
        }

        // Render Sanctuary Building Frame when in Main Hub
        if (cur == GameManager.Region.TUTORIAL_HUB) {
            shapeRenderer.setColor(0.06f, 0.06f, 0.08f, 1f);
            shapeRenderer.rect(-410f, 520f, 830f, 20f);
            shapeRenderer.rect(-410f, 370f, 18f, 150f);
            shapeRenderer.rect(-410f, 160f, 18f, 105f);
            shapeRenderer.rect(400f, 430f, 18f, 90f);
            shapeRenderer.rect(400f, 160f, 18f, 160f);
        }

        // Render Platforms
        for (Platform platform : activePlatforms) {
            shapeRenderer.setColor(platform.getColor());
            shapeRenderer.rect(platform.getX(), platform.getY(), platform.getWidth(), platform.getHeight());
            shapeRenderer.setColor(0.35f, 0.35f, 0.40f, 1f);
            shapeRenderer.rect(platform.getX(), platform.getY() + platform.getHeight() - 3, platform.getWidth(), 3);
        }

        // Render Portals in World
        for (RegionPortal portal : activePortals) {
            Color pColor = portal.isLocked() ? Color.DARK_GRAY : portal.getColor();
            shapeRenderer.setColor(0.30f, 0.30f, 0.35f, 1f);
            shapeRenderer.rect(portal.getX() - 6, portal.getY(), 6, portal.getHeight());
            shapeRenderer.rect(portal.getX() + portal.getWidth(), portal.getY(), 6, portal.getHeight());
            shapeRenderer.rect(portal.getX() - 6, portal.getY() + portal.getHeight(), portal.getWidth() + 12, 8);
            shapeRenderer.setColor(pColor);
            shapeRenderer.rect(portal.getX(), portal.getY(), portal.getWidth(), portal.getHeight());
        }

        // Render Checkpoints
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

        // Render Character Upgrade Station
        if (upgradeStation != null) {
            shapeRenderer.setColor(upgradeStation.getColor());
            shapeRenderer.rect(upgradeStation.getX(), upgradeStation.getY(), upgradeStation.getWidth(), upgradeStation.getHeight());
            shapeRenderer.setColor(Color.LIME);
            shapeRenderer.rect(upgradeStation.getX() + 6, upgradeStation.getY() + 10, upgradeStation.getWidth() - 12, 12);
        }

        // Render Weapon Stations
        for (WeaponStation ws : activeWeaponStations) {
            shapeRenderer.setColor(ws.getColor());
            shapeRenderer.rect(ws.getX(), ws.getY(), ws.getWidth(), ws.getHeight());
            shapeRenderer.setColor(Color.WHITE);
            shapeRenderer.rect(ws.getX() + 8, ws.getY() + 12, ws.getWidth() - 16, ws.getHeight() - 24);
        }

        // Render Projectiles
        for (Projectile proj : activeWorldProjectiles) {
            // Lava slag digambar pakai sprite (lihat bagian 2A-6)
            if (proj.getType() == Projectile.Type.MOLTEN_SLAG
                && AssetManager.getInstance().getAnimation("slag_proj") != null) continue;
            // Orb Nature Wizard digambar pakai sprite (lihat bagian 2A-7)
            if (proj.getType() == Projectile.Type.FIREBALL && proj.isHostile()
                && AssetManager.getInstance().getAnimation("wiz_orb") != null) continue;
            shapeRenderer.setColor(proj.getType().getColor());
            if (proj.getType() == Projectile.Type.GLACIAL_ORB || proj.getType() == Projectile.Type.FIREBALL) {
                shapeRenderer.circle(proj.getX() + proj.getWidth() / 2f, proj.getY() + proj.getHeight() / 2f, proj.getWidth() / 2f);
            } else {
                shapeRenderer.rect(proj.getX(), proj.getY(), proj.getWidth(), proj.getHeight());
            }
        }

        // Render Enemies (Kotak untuk Shadow Ninja, Diving Harpy, TrainingDummy; Corrupted Monk & Shuriken Ninja pakai sprite)
        for (Enemy enemy : activeEnemies) {
            boolean isMonk = enemy.getName().toLowerCase().contains("monk");
            boolean hasMonkSprite = isMonk && AssetManager.getInstance().getAnimation("monk_idle") != null;

            boolean hasNinjaSprite = enemy instanceof ShurikenNinja
                && AssetManager.getInstance().getAnimation("ninja_idle") != null;

            boolean hasHarpySprite = enemy instanceof DivingHarpy
                && AssetManager.getInstance().getAnimation("harpy_fly") != null;

            boolean hasLionSprite = enemy instanceof ForgeBrute
                && AssetManager.getInstance().getAnimation("lion_idle") != null;

            boolean hasSlagSprite = enemy instanceof SlagHurler
                && AssetManager.getInstance().getAnimation("slag_idle") != null;

            boolean hasBulwarkSprite = enemy instanceof ShieldBulwark
                && AssetManager.getInstance().getAnimation("bulwark_idle") != null;

            boolean hasWizSprite = enemy instanceof Pyromancer
                && AssetManager.getInstance().getAnimation("wiz_idle") != null;

            if (!hasMonkSprite && !hasNinjaSprite && !hasHarpySprite && !hasLionSprite && !hasSlagSprite && !hasBulwarkSprite && !hasWizSprite) {
                if (enemy.isFrozen()) {
                    shapeRenderer.setColor(Color.SKY);
                } else if (enemy.isStunnedOrFrozen()) {
                    shapeRenderer.setColor(Color.YELLOW);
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

            // Health bar (tetap muncul untuk semua musuh)
            float barW = enemy.getWidth();
            float hpPct = (float) enemy.getHp() / enemy.getMaxHp();
            float barY = enemy.getY() + (hasSlagSprite ? SLAG_HP_BAR_Y : (hasBulwarkSprite ? BULWARK_HP_BAR_Y
                : (hasWizSprite ? enemy.getHeight() / 2f + WIZ_HP_BAR_DY : enemy.getHeight() + 6)));
            shapeRenderer.setColor(Color.BLACK);
            shapeRenderer.rect(enemy.getX(), barY, barW, 5);
            shapeRenderer.setColor(enemy instanceof TrainingDummy ? Color.GREEN : Color.RED);
            shapeRenderer.rect(enemy.getX(), barY, barW * hpPct, 5);
        }
        shapeRenderer.end();

        // ==========================================
        // 2. RENDER PLAYER & ENEMY SPRITES
        // ==========================================
        batch.setProjectionMatrix(worldCamera.combined);
        batch.begin();

        // --- 2A. RENDER ENEMY SPRITES (Khusus Corrupted Monk) ---
        for (Enemy enemy : activeEnemies) {
            if (!enemy.isAlive()) continue;

            // Hanya render sprite ini untuk Corrupted Monk
            if (!enemy.getName().toLowerCase().contains("monk")) continue;

            float prevX = enemyPrevXMap.getOrDefault(enemy, enemy.getX());
            float dx = Math.abs(enemy.getX() - prevX);

            // PERBAIKAN 1: Naikkan sensitivitas. Kalau nabrak player (geser tipis),
            // jangan dianggap "jalan", biar animasinya masuk ke IDLE.
            boolean isMoving = dx > 1.0f;
            enemyPrevXMap.put(enemy, enemy.getX());

            // Pilih animasi: dash > serang > jalan > idle
            Hitbox ehb = enemy.getCurrentAttackHitbox();
            boolean isTempleMonk = enemy instanceof TempleMonk;
            boolean monkDashing = isTempleMonk ? ((TempleMonk) enemy).isDashing() : dx > 6.0f;
            boolean monkPunching = isTempleMonk ? ((TempleMonk) enemy).isPunching() : (ehb != null && !ehb.isFinished());

            String enemyAnimKey = "monk_idle";
            if (monkDashing && AssetManager.getInstance().getAnimation("monk_dash") != null) {
                enemyAnimKey = "monk_dash";
            } else if (monkPunching && AssetManager.getInstance().getAnimation("monk_attack") != null) {
                enemyAnimKey = "monk_attack";
            } else if (isMoving) {
                enemyAnimKey = "monk_walk";
            }

            String prevAnimKey = enemyLastAnimMap.getOrDefault(enemy, "");
            float animTime = enemyAnimTimeMap.getOrDefault(enemy, 0f);
            if (!enemyAnimKey.equals(prevAnimKey)) {
                animTime = 0f;
                enemyLastAnimMap.put(enemy, enemyAnimKey);
            } else {
                animTime += delta;
            }
            enemyAnimTimeMap.put(enemy, animTime);

            Animation<TextureRegion> eAnim = AssetManager.getInstance().getAnimation(enemyAnimKey);
            if (eAnim == null) {
                enemyAnimKey = "monk_idle";
                eAnim = AssetManager.getInstance().getAnimation("monk_idle");
            }

            if (eAnim != null) {
                boolean loop = enemyAnimKey.equals("monk_idle") || enemyAnimKey.equals("monk_walk");
                TextureRegion eFrame = eAnim.getKeyFrame(animTime, loop);

                if (enemy.isFrozen()) {
                    batch.setColor(Color.SKY);
                } else if (enemy.isStunnedOrFrozen()) {
                    batch.setColor(Color.YELLOW);
                } else {
                    batch.setColor(Color.WHITE);
                }

                boolean enemyFacingRight = player.getX() >= enemy.getX();

                // Semua sheet monk berukuran sel sama & badan sudah di-anchor di tengah sel,
                // jadi ukuran + posisi kaki otomatis konsisten di idle / walk / attack / dash.
                // Idle di-zoom (MONK_IDLE_SCALE_MULT) biar kepalanya sama besar dengan walk.
                // Zoom dilakukan dari titik kaki + tengah badan, jadi kaki tetap napak & nggak geser.
                boolean isIdleAnim = enemyAnimKey.equals("monk_idle");
                float drawScale = MONK_SCALE * (isIdleAnim ? MONK_IDLE_SCALE_MULT : 1f);
                float srcBodyCx = isIdleAnim ? MONK_IDLE_BODY_CX : MONK_WALK_BODY_CX;
                float cellHalf = eFrame.getRegionWidth() / 2f;
                float eDrawW = eFrame.getRegionWidth() * drawScale;
                float eDrawH = eFrame.getRegionHeight() * drawScale;
                float anchorX = enemy.getX() + (enemy.getWidth() / 2f);
                // Posisi tengah badan target = posisi tengah badan walk (acuan)
                float walkOffset = (MONK_WALK_BODY_CX - cellHalf) * MONK_SCALE;
                float eDrawX = enemyFacingRight
                    ? (anchorX + walkOffset) - srcBodyCx * drawScale
                    : (anchorX - walkOffset) + srcBodyCx * drawScale - eDrawW;
                float eDrawY = enemy.getY() - (MONK_FEET_PAD * drawScale);

                // Sprite asli menghadap kanan -> flip kalau menghadap kiri
                if (enemyFacingRight) {
                    batch.draw(eFrame, eDrawX, eDrawY, eDrawW, eDrawH);
                } else {
                    batch.draw(eFrame, eDrawX + eDrawW, eDrawY, -eDrawW, eDrawH);
                }
                batch.setColor(Color.WHITE);
            }
        }

        // --- 2A-2. RENDER ENEMY SPRITES (Shuriken Ninja / Bull Ninja) ---
        for (Enemy enemy : activeEnemies) {
            if (!enemy.isAlive() || !(enemy instanceof ShurikenNinja)) continue;
            if (AssetManager.getInstance().getAnimation("ninja_idle") == null) continue;

            ShurikenNinja ninja = (ShurikenNinja) enemy;

            // Pilih animasi: guling hindar > lempar > lari > idle
            String nKey = "ninja_idle";
            if (ninja.isRolling() && AssetManager.getInstance().getAnimation("ninja_roll") != null) {
                nKey = "ninja_roll";
            } else if (ninja.isThrowing() && AssetManager.getInstance().getAnimation("ninja_attack") != null) {
                nKey = "ninja_attack";
            } else if (ninja.isMoving() && AssetManager.getInstance().getAnimation("ninja_walk") != null) {
                nKey = "ninja_walk";
            }

            String nPrevKey = enemyLastAnimMap.getOrDefault(enemy, "");
            float nAnimTime = enemyAnimTimeMap.getOrDefault(enemy, 0f);
            if (!nKey.equals(nPrevKey)) {
                nAnimTime = 0f;
                enemyLastAnimMap.put(enemy, nKey);
            } else {
                nAnimTime += delta;
            }
            enemyAnimTimeMap.put(enemy, nAnimTime);

            Animation<TextureRegion> nAnim = AssetManager.getInstance().getAnimation(nKey);
            TextureRegion nFrame = nAnim.getKeyFrame(nAnimTime, nKey.equals("ninja_idle") || nKey.equals("ninja_walk"));

            if (enemy.isFrozen()) {
                batch.setColor(Color.SKY);
            } else if (enemy.isStunnedOrFrozen()) {
                batch.setColor(Color.YELLOW);
            } else {
                batch.setColor(Color.WHITE);
            }

            // Menghadap player; saat guling/jalan, menghadap arah gerak (sprite menghadap arah lari)
            boolean nFacingRight;
            if (ninja.isRolling()) {
                nFacingRight = ninja.getRollDir() > 0f;
            } else if (ninja.isMoving()) {
                nFacingRight = ninja.getMoveDir() > 0f;
            } else {
                nFacingRight = player.getX() >= enemy.getX();
            }

            // Semua sheet ninja berukuran sel sama & badan sudah di-anchor di tengah sel
            float nDrawW = nFrame.getRegionWidth() * NINJA_SCALE;
            float nDrawH = nFrame.getRegionHeight() * NINJA_SCALE;
            float nDrawX = enemy.getX() + (enemy.getWidth() / 2f) - (nDrawW / 2f);
            float nDrawY = enemy.getY() - (NINJA_FEET_PAD * NINJA_SCALE);

            // Sprite asli menghadap kanan -> flip (scaleX = -1) kalau menghadap kiri.
            // Origin di tengah-bawah (kaki) supaya flip bertumpu di kaki.
            float nOriginX = nDrawW / 2f;
            float nOriginY = NINJA_FEET_PAD * NINJA_SCALE;
            batch.draw(nFrame, nDrawX, nDrawY, nOriginX, nOriginY, nDrawW, nDrawH,
                nFacingRight ? 1f : -1f, 1f, 0f);
            batch.setColor(Color.WHITE);
        }

        // --- 2A-3. RENDER ENEMY SPRITES (Diving Harpy) ---
        for (Enemy enemy : activeEnemies) {
            if (!enemy.isAlive() || !(enemy instanceof DivingHarpy)) continue;
            if (AssetManager.getInstance().getAnimation("harpy_fly") == null) continue;

            DivingHarpy harpy = (DivingHarpy) enemy;

            // Menukik pakai pose miring, selain itu kepak sayap biasa
            String hKey = "harpy_fly";
            if (harpy.isDiving() && AssetManager.getInstance().getAnimation("harpy_dive") != null) {
                hKey = "harpy_dive";
            }

            String hPrevKey = enemyLastAnimMap.getOrDefault(enemy, "");
            float hAnimTime = enemyAnimTimeMap.getOrDefault(enemy, 0f);
            if (!hKey.equals(hPrevKey)) {
                hAnimTime = 0f;
                enemyLastAnimMap.put(enemy, hKey);
            } else {
                hAnimTime += delta;
            }
            enemyAnimTimeMap.put(enemy, hAnimTime);

            TextureRegion hFrame = AssetManager.getInstance().getAnimation(hKey).getKeyFrame(hAnimTime, true);

            if (enemy.isFrozen()) {
                batch.setColor(Color.SKY);
            } else if (enemy.isStunnedOrFrozen()) {
                batch.setColor(Color.YELLOW);
            } else {
                batch.setColor(Color.WHITE);
            }

            // Sprite asli menghadap kanan -> flip kalau player ada di kiri harpy
            boolean hFacingRight = player.getX() >= enemy.getX();

            float hDrawW = hFrame.getRegionWidth() * HARPY_SCALE;
            float hDrawH = hFrame.getRegionHeight() * HARPY_SCALE;
            // Titik pusat badan di sel -> ditempel ke tengah hitbox
            float hOriginX = HARPY_BODY_CX * HARPY_SCALE;
            float hOriginY = hDrawH - (HARPY_BODY_CY * HARPY_SCALE); // y libGDX naik ke atas
            float hCenterX = enemy.getX() + enemy.getWidth() / 2f;
            float hCenterY = enemy.getY() + enemy.getHeight() / 2f;
            batch.draw(hFrame, hCenterX - hOriginX, hCenterY - hOriginY, hOriginX, hOriginY, hDrawW, hDrawH,
                hFacingRight ? 1f : -1f, 1f, 0f);
            batch.setColor(Color.WHITE);
        }

        // --- 2A-4. RENDER ENEMY SPRITES (Forge Brute / Lionhead Blacksmith) ---
        for (Enemy enemy : activeEnemies) {
            if (!enemy.isAlive() || !(enemy instanceof ForgeBrute)) continue;
            if (AssetManager.getInstance().getAnimation("lion_idle") == null) continue;

            ForgeBrute brute = (ForgeBrute) enemy;

            // Pilih animasi: serang (ancang-ancang / hantam) > jalan > idle
            boolean attacking = (brute.isWindingUp() || brute.isRecovering())
                && AssetManager.getInstance().getAnimation("lion_attack") != null;
            String lKey = "lion_idle";
            if (attacking) {
                lKey = "lion_attack";
            } else if (brute.isMoving() && AssetManager.getInstance().getAnimation("lion_walk") != null) {
                lKey = "lion_walk";
            }

            String lPrevKey = enemyLastAnimMap.getOrDefault(enemy, "");
            float lAnimTime = enemyAnimTimeMap.getOrDefault(enemy, 0f);
            if (!lKey.equals(lPrevKey)) {
                lAnimTime = 0f;
                enemyLastAnimMap.put(enemy, lKey);
            } else {
                lAnimTime += delta;
            }
            enemyAnimTimeMap.put(enemy, lAnimTime);

            Animation<TextureRegion> lAnim = AssetManager.getInstance().getAnimation(lKey);
            TextureRegion lFrame;
            if (attacking) {
                // Frame attack diambil dari timer brute, jadi gada kena tanah tepat saat damage masuk
                TextureRegion[] atk = lAnim.getKeyFrames();
                int idx;
                if (brute.isWindingUp()) {
                    idx = (int) (brute.getWindupProgress() * LION_WINDUP_FRAMES);
                    idx = Math.min(idx, LION_WINDUP_FRAMES - 1);
                } else {
                    int recoverFrames = LION_ATTACK_FRAMES - LION_WINDUP_FRAMES;
                    idx = LION_WINDUP_FRAMES + Math.min((int) (brute.getRecoverProgress() * recoverFrames), recoverFrames - 1);
                }
                lFrame = atk[Math.min(idx, atk.length - 1)];
            } else {
                lFrame = lAnim.getKeyFrame(lAnimTime, true);
            }

            if (enemy.isFrozen()) {
                batch.setColor(Color.SKY);
            } else if (enemy.isStunnedOrFrozen()) {
                batch.setColor(Color.YELLOW);
            } else {
                batch.setColor(Color.WHITE);
            }

            // Sprite asli menghadap kanan -> flip kalau menghadap kiri.
            // Arah hadap ikut brute (dikunci selama serangan).
            boolean lFacingRight = brute.facesRight();

            float lDrawW = lFrame.getRegionWidth() * LION_SCALE;
            float lDrawH = lFrame.getRegionHeight() * LION_SCALE;
            // Titik tengah badan + kaki di sel -> ditempel ke tengah-bawah hitbox (y libGDX naik ke atas)
            float lOriginX = LION_BODY_X * LION_SCALE;
            float lOriginY = (lFrame.getRegionHeight() - LION_FEET_Y) * LION_SCALE;
            float lAnchorX = enemy.getX() + enemy.getWidth() / 2f;
            float lAnchorY = enemy.getY();
            batch.draw(lFrame, lAnchorX - lOriginX, lAnchorY - lOriginY, lOriginX, lOriginY, lDrawW, lDrawH,
                lFacingRight ? 1f : -1f, 1f, 0f);
            batch.setColor(Color.WHITE);
        }

        // --- 2A-5. RENDER ENEMY SPRITES (Slag Hurler) ---
        for (Enemy enemy : activeEnemies) {
            if (!enemy.isAlive() || !(enemy instanceof SlagHurler)) continue;
            if (AssetManager.getInstance().getAnimation("slag_idle") == null) continue;

            SlagHurler slag = (SlagHurler) enemy;

            boolean sAttacking = (slag.isWindingUp() || slag.isRecovering())
                && AssetManager.getInstance().getAnimation("slag_attack") != null;
            String sKey = "slag_idle";
            if (sAttacking) {
                sKey = "slag_attack";
            } else if (slag.isMoving() && AssetManager.getInstance().getAnimation("slag_walk") != null) {
                sKey = "slag_walk";
            }

            String sPrevKey = enemyLastAnimMap.getOrDefault(enemy, "");
            float sAnimTime = enemyAnimTimeMap.getOrDefault(enemy, 0f);
            if (!sKey.equals(sPrevKey)) {
                sAnimTime = 0f;
                enemyLastAnimMap.put(enemy, sKey);
            } else {
                sAnimTime += delta;
            }
            enemyAnimTimeMap.put(enemy, sAnimTime);

            Animation<TextureRegion> sAnim = AssetManager.getInstance().getAnimation(sKey);
            TextureRegion sFrame;
            if (sAttacking) {
                // Frame diambil dari timer, jadi lava muncrat pas proyektil keluar
                int idx;
                if (slag.isWindingUp()) {
                    idx = slag.getWindupProgress() < 0.5f ? 0 : 1;
                } else {
                    float p = slag.getRecoverProgress();
                    idx = p < 0.35f ? 2 : (p < 0.7f ? 3 : 4);
                }
                sFrame = sAnim.getKeyFrames()[idx];
            } else {
                sFrame = sAnim.getKeyFrame(sAnimTime, true);
            }

            if (enemy.isFrozen()) {
                batch.setColor(Color.SKY);
            } else if (enemy.isStunnedOrFrozen()) {
                batch.setColor(Color.YELLOW);
            } else {
                batch.setColor(Color.WHITE);
            }

            float sDrawW = sFrame.getRegionWidth() * SLAG_SCALE;
            float sDrawH = sFrame.getRegionHeight() * SLAG_SCALE;
            float sOriginX = SLAG_BODY_X * SLAG_SCALE;
            float sOriginY = (sFrame.getRegionHeight() - SLAG_FEET_Y) * SLAG_SCALE;
            float sAnchorX = enemy.getX() + enemy.getWidth() / 2f;
            float sAnchorY = enemy.getY();
            batch.draw(sFrame, sAnchorX - sOriginX, sAnchorY - sOriginY, sOriginX, sOriginY, sDrawW, sDrawH,
                slag.facesRight() ? 1f : -1f, 1f, 0f);
            batch.setColor(Color.WHITE);
        }

        // --- 2A-5B. RENDER ENEMY SPRITES (Shield Bulwark) ---
        for (Enemy enemy : activeEnemies) {
            if (!enemy.isAlive() || !(enemy instanceof ShieldBulwark)) continue;
            if (AssetManager.getInstance().getAnimation("bulwark_idle") == null) continue;

            ShieldBulwark bulwark = (ShieldBulwark) enemy;

            boolean bHasAttackAnim = AssetManager.getInstance().getAnimation("bulwark_attack") != null;
            boolean bAttacking = bHasAttackAnim
                && (bulwark.isWindingUp() || bulwark.isBashing() || bulwark.isRecovering());
            // Kena stun (stance pecah): pose perisai miring/terbuka dari sheet attack
            boolean bStaggered = bHasAttackAnim && enemy.isStunnedOrFrozen() && !enemy.isFrozen();

            String bKey = "bulwark_idle";
            if (bAttacking || bStaggered) {
                bKey = "bulwark_attack";
            } else if (bulwark.isMoving() && AssetManager.getInstance().getAnimation("bulwark_walk") != null) {
                bKey = "bulwark_walk";
            }

            String bPrevKey = enemyLastAnimMap.getOrDefault(enemy, "");
            float bAnimTime = enemyAnimTimeMap.getOrDefault(enemy, 0f);
            if (!bKey.equals(bPrevKey)) {
                bAnimTime = 0f;
                enemyLastAnimMap.put(enemy, bKey);
            } else {
                bAnimTime += delta;
            }
            enemyAnimTimeMap.put(enemy, bAnimTime);

            Animation<TextureRegion> bAnim = AssetManager.getInstance().getAnimation(bKey);
            TextureRegion bFrame;
            if (bAttacking || bStaggered) {
                // Frame diambil dari progres fase, jadi tebasan api pas dengan momen damage
                int idx;
                if (bStaggered) {
                    idx = 3;                                   // perisai miring, terbuka lebar
                } else if (bulwark.isWindingUp()) {
                    float p = bulwark.getWindupProgress();     // perisai turun, pedang naik
                    idx = p < 0.15f ? 0 : (p < 0.30f ? 1 : (p < 0.50f ? 2 : (p < 0.75f ? 3 : 4)));
                } else if (bulwark.isBashing()) {
                    float p = bulwark.getBashProgress();       // tebasan api + hantaman tanah
                    idx = p < 0.34f ? 5 : (p < 0.67f ? 6 : 7);
                } else {
                    float p = bulwark.getRecoverProgress();    // balik ke posisi jaga
                    idx = p < 0.25f ? 8 : (p < 0.50f ? 9 : (p < 0.75f ? 10 : 11));
                }
                bFrame = bAnim.getKeyFrames()[idx];
            } else {
                bFrame = bAnim.getKeyFrame(bAnimTime, true);
            }

            if (enemy.isFrozen()) {
                batch.setColor(Color.SKY);
            } else if (enemy.isStunnedOrFrozen()) {
                batch.setColor(Color.YELLOW);
            } else {
                batch.setColor(Color.WHITE);
            }

            float bDrawW = bFrame.getRegionWidth() * BULWARK_SCALE;
            float bDrawH = bFrame.getRegionHeight() * BULWARK_SCALE;
            float bOriginX = BULWARK_BODY_X * BULWARK_SCALE;
            float bOriginY = (bFrame.getRegionHeight() - BULWARK_FEET_Y) * BULWARK_SCALE;
            float bAnchorX = enemy.getX() + enemy.getWidth() / 2f;
            float bAnchorY = enemy.getY();
            // Sprite asli menghadap kanan (perisai di kanan) -> flip kalau player ada di kiri
            batch.draw(bFrame, bAnchorX - bOriginX, bAnchorY - bOriginY, bOriginX, bOriginY, bDrawW, bDrawH,
                bulwark.facesRight() ? 1f : -1f, 1f, 0f);
            batch.setColor(Color.WHITE);
        }

        // --- 2A-7. RENDER ENEMY SPRITES (Nature Wizard / Pyromancer) + ORB-nya ---
        for (Enemy enemy : activeEnemies) {
            if (!enemy.isAlive() || !(enemy instanceof Pyromancer)) continue;
            if (AssetManager.getInstance().getAnimation("wiz_idle") == null) continue;

            Pyromancer wiz = (Pyromancer) enemy;

            boolean wCasting = wiz.isCasting() && AssetManager.getInstance().getAnimation("wiz_cast") != null;
            String wKey = "wiz_idle";
            if (wCasting) {
                wKey = "wiz_cast";
            } else if (wiz.isMoving() && AssetManager.getInstance().getAnimation("wiz_fly") != null) {
                wKey = "wiz_fly";
            }

            String wPrevKey = enemyLastAnimMap.getOrDefault(enemy, "");
            float wAnimTime = enemyAnimTimeMap.getOrDefault(enemy, 0f);
            if (!wKey.equals(wPrevKey)) {
                wAnimTime = 0f;
                enemyLastAnimMap.put(enemy, wKey);
            } else {
                wAnimTime += delta;
            }
            enemyAnimTimeMap.put(enemy, wAnimTime);

            Animation<TextureRegion> wAnim = AssetManager.getInstance().getAnimation(wKey);
            TextureRegion wFrame;
            if (wCasting) {
                // Frame dari progres cast: orb membesar (0-3), lalu lepas tepat saat proyektil muncul (4-5)
                int idx;
                if (wiz.isCharging()) {
                    idx = Math.min((int) (wiz.getChargeProgress() * 4f), 3);
                } else {
                    idx = wiz.getRecoverProgress() < 0.5f ? 4 : 5;
                }
                wFrame = wAnim.getKeyFrames()[idx];
            } else {
                wFrame = wAnim.getKeyFrame(wAnimTime, true);
            }

            if (enemy.isFrozen()) {
                batch.setColor(Color.SKY);
            } else if (enemy.isStunnedOrFrozen()) {
                batch.setColor(Color.YELLOW);
            } else {
                batch.setColor(Color.WHITE);
            }

            float wDrawW = wFrame.getRegionWidth() * WIZ_SCALE;
            float wDrawH = wFrame.getRegionHeight() * WIZ_SCALE;
            // Tengah badan di sel -> ditempel ke tengah hitbox (y libGDX naik ke atas)
            float wOriginX = WIZ_BODY_CX * WIZ_SCALE;
            float wOriginY = (wFrame.getRegionHeight() - WIZ_BODY_CY) * WIZ_SCALE;
            float wCenterX = enemy.getX() + enemy.getWidth() / 2f;
            float wCenterY = enemy.getY() + enemy.getHeight() / 2f;
            // Sprite asli menghadap kanan -> flip kalau menghadap kiri (dikunci selama cast)
            batch.draw(wFrame, wCenterX - wOriginX, wCenterY - wOriginY, wOriginX, wOriginY, wDrawW, wDrawH,
                wiz.facesRight() ? 1f : -1f, 1f, 0f);
            batch.setColor(Color.WHITE);
        }

        Animation<TextureRegion> wizOrbAnim = AssetManager.getInstance().getAnimation("wiz_orb");
        if (wizOrbAnim != null) {
            for (Projectile proj : activeWorldProjectiles) {
                if (proj.getType() != Projectile.Type.FIREBALL || !proj.isHostile()) continue;
                float[] ws = wizOrbState.get(proj);
                if (ws == null) continue;
                TextureRegion f = wizOrbAnim.getKeyFrame(ws[1], true);
                float w = f.getRegionWidth() * WIZ_ORB_SCALE;
                float h = f.getRegionHeight() * WIZ_ORB_SCALE;
                float ox = WIZ_ORB_CX * WIZ_ORB_SCALE;
                float oy = (f.getRegionHeight() - WIZ_ORB_CY) * WIZ_ORB_SCALE;
                float cx = proj.getX() + proj.getWidth() / 2f;
                float cy = proj.getY() + proj.getHeight() / 2f;
                batch.draw(f, cx - ox, cy - oy, ox, oy, w, h, 1f, 1f, ws[0]);
            }
        }

        // --- 2A-6. RENDER PROYEKTIL LAVA & LEDAKANNYA ---
        Animation<TextureRegion> slagProjAnim = AssetManager.getInstance().getAnimation("slag_proj");
        if (slagProjAnim != null) {
            for (Projectile proj : activeWorldProjectiles) {
                if (proj.getType() != Projectile.Type.MOLTEN_SLAG) continue;
                float[] st = slagProjState.get(proj);
                if (st == null) continue;
                TextureRegion f = slagProjAnim.getKeyFrame(st[1], true);
                float w = f.getRegionWidth() * SLAG_PROJ_SCALE;
                float h = f.getRegionHeight() * SLAG_PROJ_SCALE;
                float ox = SLAG_PROJ_CX * SLAG_PROJ_SCALE;
                float oy = (f.getRegionHeight() - SLAG_PROJ_CY) * SLAG_PROJ_SCALE;
                float cx = proj.getX() + proj.getWidth() / 2f;
                float cy = proj.getY() + proj.getHeight() / 2f;
                batch.draw(f, cx - ox, cy - oy, ox, oy, w, h, 1f, 1f, st[0]);
            }
        }
        Animation<TextureRegion> slagImpactAnim = AssetManager.getInstance().getAnimation("slag_impact");
        for (int i = slagImpacts.size() - 1; i >= 0; i--) {
            float[] fx = slagImpacts.get(i);
            fx[2] += delta;
            if (slagImpactAnim == null || slagImpactAnim.isAnimationFinished(fx[2])) {
                slagImpacts.remove(i);
                continue;
            }
            TextureRegion f = slagImpactAnim.getKeyFrame(fx[2]);
            float w = f.getRegionWidth() * SLAG_PROJ_SCALE;
            float h = f.getRegionHeight() * SLAG_PROJ_SCALE;
            batch.draw(f, fx[0] - w / 2f, fx[1] - h / 2f, w, h);
        }

        // --- 2B. RENDER PLAYER SPRITE (Si Meong) ---
        String animKey = "Meong_Idle";
        PlayerState state = player.getStateMachine().getCurrentState();

        if (state instanceof AttackState) {
            AttackState atkState = (AttackState) state;
            String seq = player.getComboManager().getSequenceString();
            String baseAttackKey;

            if (atkState.getAttackData().isHeavy()) {
                if (seq.endsWith("L, L, H")) {
                    baseAttackKey = "Meong_LLH_3"; // Finisher LLH
                } else if (seq.endsWith("H, H")) {
                    baseAttackKey = "Meong_HH_2";  // Hit ke-2 HH
                } else {
                    baseAttackKey = "Meong_Heavy"; // Heavy awal tetap pakai Meong_Heavy
                }
            } else {
                if (seq.endsWith("L, L, L")) {
                    baseAttackKey = "Meong_LLL_3"; // Hit ke-3 LLL
                } else if (seq.endsWith("L, L")) {
                    baseAttackKey = "Meong_LLL_2"; // Hit ke-2 LLL
                } else {
                    baseAttackKey = "Meong_Light"; // Light awal tetap pakai Meong_Light
                }
            }

            animKey = baseAttackKey + "#" + seq;

        } else if (state instanceof DashState) {
            // Dash biasa = Meong_Dash. Setelah Forgotten Temple clear (Monk Dash ter-unlock) = Meong_MonkDash (efek cyan).
            boolean monkDashUnlocked = GameManager.getInstance().isRegionCompleted(GameManager.Region.FORGOTTEN_TEMPLE)
                && AssetManager.getInstance().getAnimation("Meong_MonkDash") != null;
            animKey = monkDashUnlocked ? "Meong_MonkDash" : "Meong_Dash";
        } else if (state instanceof SeismicSlamState
            && AssetManager.getInstance().getAnimation("Meong_Slam") != null) {
            animKey = "Meong_Slam";
        } else if (state instanceof JumpState || state instanceof SeismicSlamState) {
            animKey = (player.getVelocityY() > -60f) ? "Meong_MauLompat" : "Meong_Lompat";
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
        Animation<TextureRegion> currentAnim = AssetManager.getInstance().getAnimation(lookupKey);
        if (currentAnim == null) {
            currentAnim = AssetManager.getInstance().getAnimation("Meong_Idle");
        }

        if (currentAnim != null) {
            TextureRegion frame = currentAnim.getKeyFrame(playerAnimTime);

            // Seismic Slam: frame dipilih berdasarkan fase (naik / menukik / impact / recovery)
            boolean isSlamAnim = lookupKey.equals("Meong_Slam") && state instanceof SeismicSlamState;
            if (isSlamAnim) {
                TextureRegion[] slamFrames = currentAnim.getKeyFrames();
                frame = slamFrames[Math.min(((SeismicSlamState) state).getSlamFrame(), slamFrames.length - 1)];
            }

            if (player.isInvincible() && !isSlamAnim) { // slam kebal selama animasi, jangan di-tint biar sprite-nya kelihatan
                batch.setColor(Color.CYAN);
            } else if (state instanceof RootedState) {
                batch.setColor(Color.BROWN);
            } else {
                batch.setColor(Color.WHITE);
            }

            boolean isLompatAnim = lookupKey.equals("Meong_MauLompat") || lookupKey.equals("Meong_Lompat");
            boolean isAttackAnim = lookupKey.equals("Meong_Light")
                || lookupKey.equals("Meong_Heavy")
                || lookupKey.startsWith("Meong_LLL")
                || lookupKey.startsWith("Meong_HH")
                || lookupKey.startsWith("Meong_LLH");

            float drawW;
            float drawH;
            float xOffset;
            float drawY;

            if (isSlamAnim) {
                // Skala seragam; titik kaki/badan (SLAM_ANCHOR) ditempel ke tengah-bawah player.
                // xOffset dihitung supaya titik itu tetap di tengah player walau sprite di-flip.
                drawW = frame.getRegionWidth() * SLAM_SCALE;
                drawH = frame.getRegionHeight() * SLAM_SCALE;
                float anchorOffX = (drawW / 2f) - (SLAM_ANCHOR_X * SLAM_SCALE);
                xOffset = player.isFacingRight() ? anchorOffX : -anchorOffX;
                drawY = player.getY() - (drawH - (SLAM_ANCHOR_Y * SLAM_SCALE));
            } else if (isLompatAnim) {
                drawW = 62f;
                drawH = 78f;
                xOffset = player.isFacingRight() ? 2f : -2f;
                drawY = player.getY() - 2f;
            } else if (isAttackAnim) {
                // Attack & Combo: kaki menapak lantai
                drawW = 140f;
                drawH = 140f;
                xOffset = player.isFacingRight() ? 14f : -14f;
                drawY = player.getY() - 36f;
            } else if (lookupKey.equals("Meong_MonkDash")) {
                // Sheet Monk Dash dipakai apa adanya -> tiap frame di-anchor: kepala di posisi kepala Idle, kaki di lantai.
                int fi = Math.min(currentAnim.getKeyFrameIndex(playerAnimTime), MONK_DASH_HEAD_X.length - 1);
                float sx = (140f / 339f) * MONK_DASH_K;
                float sy = (140f / 306f) * MONK_DASH_K;
                drawW = frame.getRegionWidth() * sx;
                drawH = frame.getRegionHeight() * sy;
                float headFromCenter = MONK_DASH_HEAD_X[fi] * sx - drawW / 2f; // kepala relatif tengah sprite (hadap kanan)
                float xOff = -1.1f - headFromCenter;                           // -1.1 = posisi kepala Idle relatif tengah player
                xOffset = player.isFacingRight() ? xOff : -xOff;
                drawY = player.getY() - 1f - (frame.getRegionHeight() - MONK_DASH_FEET_Y[fi]) * sy;
            } else {
                // Meong_Idle / Meong_Run / Meong_Dash: sheet Run & Dash sudah dinormalisasi
                // (sel 339x306, kaki di y=247, tengah kepala di x=133, ukuran badan = Idle),
                // jadi ketiganya digambar dengan parameter yang SAMA -> ukuran selalu konsisten.
                // Meong_Idle: kaki menapak pas di garis hijau
                drawW = 140f;
                drawH = 140f;
                xOffset = player.isFacingRight() ? 14f : -14f;
                drawY = player.getY() - 28f;
            }

            float drawX = player.getX() + (player.getWidth() / 2f) - (drawW / 2f) + xOffset;

            if (player.isFacingRight()) {
                batch.draw(frame, drawX, drawY, drawW, drawH);
            } else {
                batch.draw(frame, drawX + drawW, drawY, -drawW, drawH);
            }
            batch.setColor(Color.WHITE);
        }
        batch.end();

        // ==========================================
        // 3. RENDER DEBUG HITBOX & HURTBOX DI ATAS SPRITE
        // ==========================================
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.setProjectionMatrix(worldCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Player attack hitboxes (semi-transparan)
        for (Hitbox hb : player.getActiveHitboxes()) {
            if (!hb.isFinished()) {
                Color c = hb.getDebugColor();
                shapeRenderer.setColor(c.r, c.g, c.b, 0.45f);
                shapeRenderer.rect(hb.getX(), hb.getY(), hb.getWidth(), hb.getHeight());
            }
        }

        // Enemy attack hitboxes (semi-transparan)
        for (Enemy enemy : activeEnemies) {
            Hitbox ehb = enemy.getCurrentAttackHitbox();
            if (ehb != null && !ehb.isFinished()) {
                Color c = ehb.getDebugColor();
                shapeRenderer.setColor(c.r, c.g, c.b, 0.45f);
                shapeRenderer.rect(ehb.getX(), ehb.getY(), ehb.getWidth(), ehb.getHeight());
            }
        }
        shapeRenderer.end();

        // Hurtbox & Hitbox outlines (Line mode - selalu tajam di paling depan)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        for (Enemy enemy : activeEnemies) {
            if (enemy.isAlive()) {
                shapeRenderer.setColor(Color.ORANGE);
                shapeRenderer.rect(enemy.getX() - 1, enemy.getY() - 1, enemy.getWidth() + 2, enemy.getHeight() + 2);
                shapeRenderer.setColor(Color.GOLD);
                shapeRenderer.rect(enemy.getX() - 3, enemy.getY() - 3, enemy.getWidth() + 6, enemy.getHeight() + 6);
            }
        }
        // Player body hurtbox outline
        shapeRenderer.setColor(Color.LIME);
        shapeRenderer.rect(player.getX(), player.getY(), player.getWidth(), player.getHeight());

        // Outline hitbox serangan player
        for (Hitbox hb : player.getActiveHitboxes()) {
            if (!hb.isFinished()) {
                shapeRenderer.setColor(hb.getDebugColor());
                shapeRenderer.rect(hb.getX(), hb.getY(), hb.getWidth(), hb.getHeight());
            }
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // ==========================================
        // 4. RENDER WORLD TEXT LABELS
        // ==========================================
        batch.setProjectionMatrix(worldCamera.combined);
        batch.begin();

        // Checkpoint prompts
        for (Checkpoint cp : activeCheckpoints) {
            font.setColor(Color.RED);
            font.draw(batch, cp.getName(), cp.getX() - 25f, cp.getY() + cp.getHeight() + 22f);
            if (cp.isPlayerNearby(player.getX(), player.getY())) {
                font.setColor(Color.GOLD);
                font.draw(batch, "🔥 [F / ENTER] Activate Checkpoint & Save", cp.getX() - 65f, cp.getY() + cp.getHeight() + 40f);
            }
        }

        // Upgrade Station prompt
        if (upgradeStation != null) {
            font.setColor(Color.GREEN);
            font.draw(batch, "Upgrade Altar", upgradeStation.getX() - 10f, upgradeStation.getY() + upgradeStation.getHeight() + 22f);
            if (upgradeStation.isPlayerNearby(player.getX(), player.getY())) {
                font.setColor(Color.GOLD);
                font.draw(batch, upgradeStation.getPromptText(), upgradeStation.getX() - 50f, upgradeStation.getY() + upgradeStation.getHeight() + 40f);
            }
        }

        // Weapon Stations prompts
        for (WeaponStation ws : activeWeaponStations) {
            font.setColor(Color.SKY);
            font.draw(batch, ws.getWeaponStrategy().getWeaponName(), ws.getX() - 30f, ws.getY() + ws.getHeight() + 22f);
            if (ws.isPlayerNearby(player.getX(), player.getY())) {
                font.setColor(Color.GOLD);
                font.draw(batch, ws.getPromptText(), ws.getX() - 50f, ws.getY() + ws.getHeight() + 40f);
            }
        }

        // Target Practice prompt
        if (hubTrainingDummy != null) {
            font.setColor(Color.YELLOW);
            String modeStr = hubTrainingDummy.isAggressiveMode() ? "Aggressive Mode" : "Passive Mode";
            font.draw(batch, "Target Practice (" + modeStr + ")", hubTrainingDummy.getX() - 35f, hubTrainingDummy.getY() + hubTrainingDummy.getHeight() + 22f);
            if (Math.abs(player.getX() - hubTrainingDummy.getX()) < 65f && Math.abs(player.getY() - hubTrainingDummy.getY()) < 65f) {
                font.setColor(Color.GOLD);
                font.draw(batch, "[F / ENTER] Toggle Practice Mode", hubTrainingDummy.getX() - 50f, hubTrainingDummy.getY() + hubTrainingDummy.getHeight() + 40f);
            }
        }

        // Portals prompts
        for (RegionPortal portal : activePortals) {
            font.setColor(portal.isLocked() ? Color.LIGHT_GRAY : portal.getColor());
            font.draw(batch, portal.getLabel(), portal.getX() - 15f, portal.getY() + portal.getHeight() + 24f);
            if (portal.isPlayerNearby(player.getX(), player.getY())) {
                font.setColor(Color.GOLD);
                font.draw(batch, portal.getPromptText(), portal.getX() - 55f, portal.getY() + portal.getHeight() + 44f);
            }
        }

        // Hitbox text overlays
        for (Enemy enemy : activeEnemies) {
            if (enemy.isAlive()) {
                font.setColor(Color.ORANGE);
                font.draw(batch, "[HURTBOX " + (int) enemy.getWidth() + "x" + (int) enemy.getHeight() + "]",
                    enemy.getX() - 12f, enemy.getY() + enemy.getHeight() + 18f);

                Hitbox ehb = enemy.getCurrentAttackHitbox();
                if (ehb != null && !ehb.isFinished()) {
                    font.setColor(ehb.getDebugColor());
                    font.draw(batch, "⚠️ [ENEMY ATK: " + ehb.getCurrentPhase() + "]",
                        ehb.getX() - 15f, ehb.getY() + ehb.getHeight() + 16f);
                }
            }
        }

        for (Hitbox hb : player.getActiveHitboxes()) {
            if (!hb.isFinished()) {
                font.setColor(hb.getDebugColor());
                font.draw(batch, "⚔️ [PL ATK: " + hb.getCurrentPhase() + "]",
                    hb.getX() - 10f, hb.getY() + hb.getHeight() + 16f);
            }
        }
        batch.end();

        // ==========================================
        // 5. RENDER HUD & UI (Using Fixed UI Camera)
        // ==========================================
        renderHUD();
    }

    private void renderHUD() {
        PlayerAttributes attr = player.getAttributes();
        float barX = 20f;
        float barY = Gdx.graphics.getHeight() - 40f;

        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // HP Bar
        shapeRenderer.setColor(Color.BLACK);
        shapeRenderer.rect(barX, barY, 200, 16);
        shapeRenderer.setColor(Color.FIREBRICK);
        shapeRenderer.rect(barX, barY, 200 * ((float) attr.getCurrentHP() / attr.getMaxHP()), 16);

        // Stamina Bar
        shapeRenderer.setColor(Color.BLACK);
        shapeRenderer.rect(barX, barY - 20, 200, 12);
        shapeRenderer.setColor(Color.FOREST);
        shapeRenderer.rect(barX, barY - 20, 200 * (attr.getCurrentStamina() / attr.getMaxStamina()), 12);

        // Healing Flasks (Max 3)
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

        // Character Upgrade Modal Overlay if open
        if (upgradeStation != null && upgradeStation.isMenuOpen()) {
            float modalW = 460f;
            float modalH = 210f;
            float modalX = (Gdx.graphics.getWidth() - modalW) / 2f;
            float modalY = (Gdx.graphics.getHeight() - modalH) / 2f;

            shapeRenderer.setColor(new Color(0.06f, 0.08f, 0.12f, 0.95f));
            shapeRenderer.rect(modalX, modalY, modalW, modalH);

            shapeRenderer.setColor(Color.FOREST);
            shapeRenderer.rect(modalX, modalY + modalH - 6, modalW, 6);
        }
        shapeRenderer.end();

        // Render UI Text
        batch.setProjectionMatrix(uiCamera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        font.draw(batch, "HP: " + attr.getCurrentHP() + "/" + attr.getMaxHP(), barX + 5, barY + 13);
        font.draw(batch, "SP: " + (int) attr.getCurrentStamina() + "/" + (int) attr.getMaxStamina(), barX + 5, barY - 10);
        font.draw(batch, "Flasks: " + attr.getHealCharges() + "/" + attr.getMaxHealCharges() + " [E/H: Heal]", flaskX + 74, flaskY + 11);

        // Level, XP & Attribute Points
        font.setColor(Color.GOLD);
        font.draw(batch, "LVL " + attr.getLevel() + " | XP: " + attr.getCurrentXP() + "/" + attr.getNextLevelXP() +
            " | Unspent Points: " + attr.getAttributePoints(), barX, barY - 48);

        // State, Anim, Weapon & Active Combo Sequence
        font.setColor(Color.WHITE);
        font.draw(batch, "State: " + player.getStateMachine().getCurrentStateName() + " | Anim: " + lastAnimKey, barX, barY - 68);
        font.draw(batch, "Weapon: " + player.getAttackStrategy().getWeaponName(), barX, barY - 86);
        font.setColor(Color.CYAN);
        font.draw(batch, "Combo: [" + player.getComboManager().getSequenceString() + "]", barX, barY - 104);

        // Region Progression Status
        GameManager gm = GameManager.getInstance();
        float rightX = Gdx.graphics.getWidth() - 360f;
        font.setColor(Color.WHITE);
        font.draw(batch, "REGION: " + gm.getCurrentRegion().getDisplayName(), rightX, barY);
        font.draw(batch, "[F1] Temple (Monk Dash): " + (gm.isRegionCompleted(GameManager.Region.FORGOTTEN_TEMPLE) ? "CLEARED" : "LOCKED"), rightX, barY - 20);
        font.draw(batch, "[F2] Foundry (Seismic Slam): " + (gm.isRegionCompleted(GameManager.Region.ASHEN_FOUNDRY) ? "CLEARED" : "LOCKED"), rightX, barY - 40);
        font.draw(batch, "[F3] Spire (Glacial Orb): " + (gm.isRegionCompleted(GameManager.Region.OVERGROWN_SPIRE) ? "CLEARED" : "LOCKED"), rightX, barY - 60);
        font.draw(batch, "[F4] Final Region: " + (gm.isFinalRegionUnlocked() ? "★ PORTAL UNLOCKED ★" : "SEALED (Need 3 regions)"), rightX, barY - 80);

        // Upgrade Modal Content
        if (upgradeStation != null && upgradeStation.isMenuOpen()) {
            float modalW = 460f;
            float modalH = 210f;
            float modalX = (Gdx.graphics.getWidth() - modalW) / 2f;
            float modalY = (Gdx.graphics.getHeight() - modalH) / 2f;

            font.setColor(Color.GREEN);
            font.draw(batch, "=== CHARACTER UPGRADE ALTAR ===", modalX + 90f, modalY + modalH - 20f);
            font.setColor(Color.GOLD);
            font.draw(batch, "Available Attribute Points: " + attr.getAttributePoints() + " | Level: " + attr.getLevel(), modalX + 30f, modalY + modalH - 45f);

            font.setColor(Color.WHITE);
            font.draw(batch, "[1] Vitality:  " + attr.getVitality() + " -> Increases Max HP (" + attr.getMaxHP() + ")", modalX + 30f, modalY + modalH - 75f);
            font.draw(batch, "[2] Strength:  " + attr.getStrength() + " -> Primary Phys Dmg (" + String.format("%.0f%%", attr.getPhysicalDamageScaling() * 100) + ")", modalX + 30f, modalY + modalH - 95f);
            font.draw(batch, "[3] Endurance: " + attr.getEndurance() + " -> Max Stamina (" + (int) attr.getMaxStamina() + ")", modalX + 30f, modalY + modalH - 115f);
            font.draw(batch, "[4] Dexterity: " + attr.getDexterity() + " -> Reduces Recovery (" + String.format("%.0f%% speed", attr.getRecoverySpeedMultiplier() * 100) + ")", modalX + 30f, modalY + modalH - 135f);

            font.setColor(Color.LIGHT_GRAY);
            font.draw(batch, "Press [1 - 4] to Allocate Points | [F / ESC] Close Altar", modalX + 40f, modalY + 30f);
        }

        // Controls Guide
        float botY = groundY - 15f;
        font.setColor(Color.LIGHT_GRAY);
        font.draw(batch, "A/D: Move | W/UP: JUMP | S/DOWN: Drop Platform | SPACE: Dash | F/ENTER: Interact", 20, botY);
        font.draw(batch, "J: Light | K: Heavy (Combos: LLL, HH, LLH - Zero Recovery Cancel!) | E/H: Heal | U: Slam | I: Orb | T: Hub", 20, botY - 20);

        // Combat Logs
        font.setColor(Color.YELLOW);
        float logY = groundY + 140f;
        for (int i = 0; i < recentLogs.size(); i++) {
            font.draw(batch, recentLogs.get(i), 20, logY - (i * 18));
        }

        batch.end();
    }

    private void handlePlayerDeath() {
        player.getAttributes().notifyCombatLog("💀 You have perished! Respawning at last activated checkpoint...");
        if (lastActivatedCheckpoint != null) {
            setRegion(lastActivatedCheckpoint.getRegion());
            player.respawn(lastActivatedCheckpoint.getX() + 20f, lastActivatedCheckpoint.getY());
        } else {
            setRegion(GameManager.Region.TUTORIAL_HUB);
            player.respawn(-40f, groundY);
        }
    }

    private void handleDebugKeys() {
        GameManager gm = GameManager.getInstance();

        if (upgradeStation != null && upgradeStation.isMenuOpen()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
                upgradeStation.upgrade(player, AttributeType.VITALITY);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
                upgradeStation.upgrade(player, AttributeType.STRENGTH);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
                upgradeStation.upgrade(player, AttributeType.ENDURANCE);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) {
                upgradeStation.upgrade(player, AttributeType.DEXTERITY);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                upgradeStation.closeMenu();
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.T) || Gdx.input.isKeyJustPressed(Input.Keys.B)) {
            setRegion(GameManager.Region.TUTORIAL_HUB);
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
            SaveManager.getInstance().saveGame(player, lastActivatedCheckpoint);
            player.getAttributes().notifyCombatLog("💾 Progression saved to blasphemeows_save.json!");
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
            gm.completeRegion(GameManager.Region.FORGOTTEN_TEMPLE);
            gm.unlockAbility(GameManager.Ability.MONK_DASH);
            player.getAttributes().notifyCombatLog("✨ Cleared Forgotten Temple! Unlocked Monk Dash.");
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
            gm.completeRegion(GameManager.Region.ASHEN_FOUNDRY);
            gm.unlockAbility(GameManager.Ability.SEISMIC_SLAM);
            player.getAttributes().notifyCombatLog("✨ Cleared Ashen Foundry! Unlocked Seismic Slam.");
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
            gm.completeRegion(GameManager.Region.OVERGROWN_SPIRE);
            gm.unlockAbility(GameManager.Ability.GLACIAL_ORB);
            player.getAttributes().notifyCombatLog("✨ Cleared Overgrown Spire! Unlocked Glacial Orb.");
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) {
            if (gm.isFinalRegionUnlocked()) {
                setRegion(GameManager.Region.HOLLOW_ALTARS);
            } else {
                player.getAttributes().notifyCombatLog("⛔ The Hollow Altars remain sealed! Clear all 3 regions first.");
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            setRegion(gm.getCurrentRegion());
            player.getAttributes().refillHealCharges();
            player.getAttributes().notifyCombatLog("Respawned region entities & refilled healing flasks (3/3)!");
        }
    }

    @Override
    public void dispose() {
        batch.dispose();
        shapeRenderer.dispose();
        font.dispose();
        AssetManager.getInstance().dispose();
    }
}
