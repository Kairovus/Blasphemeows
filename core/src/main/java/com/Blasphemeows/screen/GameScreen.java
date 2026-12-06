package com.Blasphemeows.screen;

import com.Blasphemeows.Main;
import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.combat.SwordAttackStrategy;
import com.Blasphemeows.command.InputHandler;
import com.Blasphemeows.command.KeyBindings;
import com.Blasphemeows.core.Checkpoint;
import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.core.SaveData;
import com.Blasphemeows.core.SaveManager;
import com.Blasphemeows.enemy.DivingHarpy;
import com.Blasphemeows.enemy.ForgeBrute;
import com.Blasphemeows.enemy.Pyromancer;
import com.Blasphemeows.enemy.RootWeaver;
import com.Blasphemeows.enemy.SlagHurler;
import com.Blasphemeows.enemy.SporeMinion;
import com.Blasphemeows.enemy.SporeSummoner;
import com.Blasphemeows.enemy.boss.BossEnemy;
import com.Blasphemeows.enemy.boss.FallenAbbotBoss;
import com.Blasphemeows.enemy.boss.RootwardenBoss;
import com.Blasphemeows.enemy.boss.AnvilWardenBoss;
import com.Blasphemeows.enemy.boss.SuperMegaCrazyKillerBoss;
import com.Blasphemeows.enemy.RootNode;
import com.Blasphemeows.world.RewardOrbPickup;
import com.Blasphemeows.enemy.ai.ComboAction;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.FlameBlastAction;
import com.Blasphemeows.enemy.ai.LeapSlamAction;
import com.Blasphemeows.enemy.ai.ProjectileAction;
import com.Blasphemeows.enemy.ai.RootWaveAction;
import com.Blasphemeows.enemy.ai.ZoneBarrageAction;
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
import com.Blasphemeows.systems.AudioManager;
import com.Blasphemeows.systems.ProjectileSprites;
import com.Blasphemeows.ui.AudioSettingsPopup;
import com.Blasphemeows.ui.ControlsPopup;
import com.Blasphemeows.ui.MenuTheme;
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
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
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
    private final MenuTheme theme;

    private final OrthographicCamera worldCamera;
    private final OrthographicCamera uiCamera;

    private final Player player;
    private final InputHandler inputHandler;
    private final HubMapManager hubMapManager;
    private final Map<GameManager.Region, ArenaMapManager> arenaMaps = new EnumMap<GameManager.Region, ArenaMapManager>(
            GameManager.Region.class);
    private final Map<GameManager.Region, Texture> regionBackgrounds = new EnumMap<GameManager.Region, Texture>(
            GameManager.Region.class);
    private final Map<GameManager.Region, ParallaxBackground> regionParallaxBackgrounds = new EnumMap<GameManager.Region, ParallaxBackground>(
            GameManager.Region.class);
    private final Map<GameManager.Region, Texture> portalTextures = new EnumMap<GameManager.Region, Texture>(
            GameManager.Region.class);
    private Texture lockedPortalTexture;
    private Texture checkpointUnlitTexture;
    private Texture checkpointLitTexture;
    private Texture upgradeAltarTexture;
    private Texture weaponRackSwordTexture;
    private Texture weaponRackGreatswordTexture;
    private Texture weaponRackSpearTexture;
    private Texture trainingDummyPassiveTexture;
    private Texture trainingDummyAggressiveTexture;
    private final Map<String, Texture> hubDecorTextures = new HashMap<String, Texture>();
    private float portalAnimTime = 0f;
    private ArenaMapManager activeArenaMap;
    private final NotificationPopup notificationPopup;
    private final Stage pauseStage;
    private final Stage checkpointStage;
    private final Stage upgradeStage;
    private final Stage controlsStage;
    private final ControlsPopup controlsPopup;
    private final Stage audioStage;
    private final AudioSettingsPopup audioSettingsPopup;
    private boolean checkpointPopupOpen = false;
    private boolean controlsPopupOpen = false;
    private boolean audioPopupOpen = false;
    private final GlyphLayout hudLayout = new GlyphLayout();

    private Label upgradePointsLabel;
    private TextButton vitalityBtn;
    private TextButton strengthBtn;
    private TextButton enduranceBtn;
    private TextButton agilityBtn;
    private Label vitalityValueLabel;
    private Label strengthValueLabel;
    private Label enduranceValueLabel;
    private Label agilityValueLabel;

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
    // Hadiah boss yang harus diambil pemain (Frost Heart Rootwarden)
    private RewardOrbPickup rewardOrb;
    // ---- SUPER_MEGA_CRAZY_KILLER_BOSS (final boss Hollow Altars) ----
    private static final float CAT_SCALE = 0.5f;
    private static final float CAT_ANCHOR_X = 180f;
    private static final float CAT_ANCHOR_Y = 292f;
    private static final float CAT_ALTAR_SCALE = 1.25f;
    private static final float CAT_PROP_SCALE = 0.75f;
    private static final float CAT_BOX_SCALE = 1.15f;
    private static final float CAT_BOX_AX = 128.5f;
    private static final float CAT_BOX_AY = 151f;
    /** Titik kaki tiap sheet bayangan (IDLE, PAW, TAIL, ROAR), piksel dari kiri-atas sel. */
    private static final float[][] CAT_SHADOW_ANCHOR = { { 160f, 323f }, { 211f, 314f }, { 331f, 313f }, { 174f, 298f } };
    private static final float[] CAT_RING_AX = { 134f, 139f, 144f, 148.5f, 123.5f, 130f };
    private static final float[] CAT_RING_R = { 30f, 58f, 91f, 104.5f, 123.5f, 106f };
    private static final float CAT_RING_AY = 110f;
    private static final float CAT_CLAW_SCALE = 0.42f;
    private boolean catSleepActive;
    private boolean catPetted;
    private float catSleepTime;
    private float catPetTime;
    private float catSleepX;
    private float catSleepY;
    private float catFxTime;
    private Texture catWhitePixel;
    // ---- Anvil Warden ----
    private static final float ANVIL_SCALE = 0.6f;
    private static final float ANVIL_BODY_X = 200f;
    private static final float ANVIL_FEET_Y = 340f;
    private static final float[] ANVIL_DEATH_TIMES = { 0.35f, 0.40f, 0.40f, 0.45f, 0.40f };
    private boolean anvilCorpseActive;
    private float anvilCorpseTime;
    private float anvilCorpseCenterX;
    private float anvilCorpseY;
    private boolean anvilCorpseFacingRight;
    private boolean anvilCorePending;
    private final List<float[]> anvilImpacts = new ArrayList<float[]>();   // {x, y, umur, skala}
    private final List<float[]> anvilDust = new ArrayList<float[]>();      // {x, y, umur}
    private final List<float[]> anvilTremors = new ArrayList<float[]>();   // {x, y, umur}
    private final List<float[]> anvilEventBuffer = new ArrayList<float[]>();
    private float shakeTime;
    private float anvilFxTime;
    private float shakeStrength;
    private float lastShakeX;
    private float lastShakeY;
    // Root Node yang hancur: {x tengah, y tanah, umur}
    private final java.util.List<float[]> rootNodeBursts = new java.util.ArrayList<float[]>();
    // Mayat Rootwarden: animasi hancur, lalu tumpukan kayu tetap tergeletak
    private boolean rootCorpseActive;
    private float rootCorpseTime;
    private float rootCorpseCenterX;
    private float rootCorpseY;
    private boolean rootCorpseFacingRight;
    private boolean rootOrbPending;
    /** Lama tiap frame animasi kematian Rootwarden (frame 0-5); frame 6 = tumpukan kayu akhir. */
    private static final float[] ROOT_DEATH_TIMES = {0.30f, 0.30f, 0.25f, 0.25f, 0.30f, 0.30f};
    /** Posisi Frost Heart di frame terakhir animasi (relatif tengah badan & tanah, piksel game). */
    private static final float ROOT_HEART_DX = 9f;
    private static final float ROOT_HEART_DY = 78f;
    private static final float VFX_PILLAR_SCALE = 0.8f;
    private static final float VFX_IMPACT_SCALE = 0.8f;

    // Forge Brute (Lionhead Blacksmith): sel 247x172, tengah badan kolom 85, kaki baris 163
    private static final float LION_SCALE = 0.7f;
    private static final float LION_BODY_X = 85f;
    private static final float LION_FEET_Y = 163f;
    private static final int LION_WINDUP_FRAMES = 11;   // frame 0..10
    // Slag Hurler (golem lava): sel 180x130, tengah badan kolom 75, kaki baris 125
    private static final float SLAG_SCALE = 0.8f;
    private static final float SLAG_BODY_X = 75f;
    private static final float SLAG_FEET_Y = 125f;
    // Shield Bulwark (rhino + perisai menara): sel 173x159, tengah badan kolom 95, kaki baris 152
    private static final float BULWARK_SCALE = 0.7f;
    private static final float BULWARK_BODY_X = 95f;
    private static final float BULWARK_FEET_Y = 152f;
    private static final float BULWARK_HP_BAR_Y = 104f;
    // Nature Wizard (Pyromancer): sel 256x256, tengah badan di (118, 130)
    private static final float WIZ_SCALE = 0.38f;
    private static final float WIZ_BODY_CX = 118f;
    private static final float WIZ_BODY_CY = 130f;
    private static final float WIZ_HP_BAR_DY = 42f;
    // Spore Summoner (Overgrown Spire): sel 192x192, 4 frame snappy, badan kolom 94, kaki baris 180
    private static final float SPORE_SCALE = 0.56f;
    private static final float SPORE_BODY_X = 94f;
    private static final float SPORE_FEET_Y = 180f;
    private static final float SPORE_HP_BAR_Y = 92f;
    // Spore Minion (Overgrown Spire): sel 64x64, 4 frame snappy, badan kolom 32, kaki baris 53
    private static final float MINION_SCALE = 0.72f;
    private static final float MINION_BODY_X = 32f;
    private static final float MINION_FEET_Y = 53f;
    private static final float MINION_HP_BAR_Y = 30f;
    // Root Weaver (Overgrown Spire): sel 192x192, 4 frame snappy, badan kolom 86, kaki baris 166
    private static final float WEAVER_SCALE = 0.56f;
    private static final float WEAVER_BODY_X = 86f;
    private static final float WEAVER_FEET_Y = 166f;
    private static final float WEAVER_HP_BAR_Y = 82f;
    // Monk Dash (Meong_MonkDash.png, sheet 1069x597, 5 frame beda lebar)
    private static final float MONK_DASH_K = 0.82f;
    private static final float[] MONK_DASH_HEAD_X = { 144f, 179.5f, 194.5f, 213f, 135f };
    private static final float[] MONK_DASH_FEET_Y = { 385f, 386f, 384f, 386f, 384f };
    // Rootwarden (golem kayu): sel 224x224, tengah badan kolom 112, kaki baris 213
    private static final float ROOT_SCALE = 0.8f;
    private static final float ROOT_BODY_X = 112f;
    private static final float ROOT_FEET_Y = 213f;
    private static final float ROOT_TAKE_BODY_X = 160f;   // sheet Take Root lebih lebar ke kiri untuk akar
    // Ledakan lava saat bola lava kena tanah/pemain: {x tengah, y tengah, umur}
    private final List<float[]> slagImpacts = new ArrayList<float[]>();
    // Seismic Slam: sel 288x288, titik kaki & tengah badan di (150, 249)
    private static final float SLAM_SCALE = 0.32f;
    private static final float SLAM_ANCHOR_X = 150f;
    private static final float SLAM_ANCHOR_Y = 249f;
    private String lastAnimKey = "";

    // World entities
    private final List<Enemy> activeEnemies = new ArrayList<Enemy>();
    private final List<Enemy> spawnedEnemyBuffer = new ArrayList<Enemy>();

    // ---- Regional boss ----
    private BossEnemy activeBoss;
    private String bossBannerText;
    private float bossBannerTimer;
    private boolean hasDefeatedBossPosition;
    private float defeatedBossCenterX;
    private float defeatedBossGroundY;
    private boolean bossReturnPortalSpawned;
    // Observer Pattern: GameScreen mendengarkan kejadian boss untuk HUD, kunci arena, dan hadiah wilayah
    private final BossObserver bossObserver = new BossObserver() {
        @Override
        public void onBossAwakened(BossEnemy boss) {
            showBossBanner(boss.getName().toUpperCase());
            player.getAttributes().notifyCombatLog(boss.getName());
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.BOSS_AWAKEN);
            AudioManager.getInstance().playBossMusic(boss, GameManager.getInstance().getCurrentRegion());
        }

        @Override
        public void onBossPhaseChanged(BossEnemy boss, int phaseNumber, String phaseName) {
            if (phaseNumber > 1) {
                showBossBanner(phaseName);
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.BOSS_PHASE_SHIFT);
            }
            player.getAttributes().notifyCombatLog(phaseName);
        }

        @Override
        public void onBossStaggered(BossEnemy boss) {
            player.getAttributes().notifyCombatLog("Boss Staggered");
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.BOSS_STAGGER);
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

    private static final class HudLogEntry {
        String text;
        final Color color;
        float timer;

        HudLogEntry(String text, Color color, float timer) {
            this.text = text;
            this.color = new Color(color);
            this.timer = timer;
        }
    }

    private Checkpoint lastActivatedCheckpoint;
    private final List<HudLogEntry> hudCombatLogs = new ArrayList<HudLogEntry>();
    private final float groundY = 80f;
    private float activeGroundY = 80f;

    public GameScreen(Main game, boolean continueSave) {
        this.game = game;
        this.batch = game.getBatch();
        this.shapeRenderer = game.getShapeRenderer();
        this.font = game.getFont();
        this.skin = game.getSkin();
        this.theme = game.getMenuTheme();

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
                pushHudCombatLog(message);
            }

            @Override
            public void onAbilityUnlocked(GameManager.Ability ability) {
                super.onAbilityUnlocked(ability);
                if (ability != null) {
                    notificationPopup.showAbilityUnlocked(ability.getAbilityName());
                }
            }

            @Override
            public void onLevelUp(int newLevel, int levelsGained, int attributePoints) {
                super.onLevelUp(newLevel, levelsGained, attributePoints);
                notificationPopup.showLevelUp(newLevel, levelsGained);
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
        initPortalTextures();
        initHubPropTextures();
        this.pauseStage = buildPauseStage();
        this.checkpointStage = new Stage(new ScreenViewport(), batch);
        this.upgradeStage = buildUpgradeStage();
        this.controlsStage = new Stage(new ScreenViewport(), batch);
        this.controlsPopup = new ControlsPopup(theme, controlsStage, new Runnable() {
            @Override
            public void run() {
                controlsPopupOpen = false;
                controlsPopup.setVisible(false);
                syncInputProcessor();
            }
        });
        this.controlsPopup.setVisible(false);
        this.controlsStage.addActor(this.controlsPopup.getRoot());

        this.audioStage = new Stage(new ScreenViewport(), batch);
        this.audioSettingsPopup = new AudioSettingsPopup(theme, new Runnable() {
            @Override
            public void run() {
                audioPopupOpen = false;
                audioSettingsPopup.setVisible(false);
                syncInputProcessor();
            }
        });
        this.audioSettingsPopup.setVisible(false);
        this.audioStage.addActor(this.audioSettingsPopup.getRoot());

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
                player.getAttributes().notifyCombatLog("Save Reset - Hub");
            }
            GameManager.Region lastRegion = null;
            try {
                lastRegion = GameManager.Region.valueOf(save.lastCheckpointRegion);
            } catch (IllegalArgumentException | NullPointerException e) {
                player.getAttributes().notifyCombatLog("Checkpoint Reset");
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
            setRegion(savedRegion, null);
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
            setRegion(GameManager.Region.TUTORIAL_HUB, null);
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
        loadStaticRegionBackground(GameManager.Region.TUTORIAL_HUB, "main_hub");
        registerParallaxOrStaticBackground(GameManager.Region.FORGOTTEN_TEMPLE, "forgotten_temple", 0.104f);
        registerParallaxOrStaticBackground(GameManager.Region.ASHEN_FOUNDRY, "ashen_foundry", 0.104f);
        registerParallaxOrStaticBackground(GameManager.Region.OVERGROWN_SPIRE, "overgrown_spire", 0.104f);
        registerParallaxOrStaticBackground(GameManager.Region.HOLLOW_ALTARS, "hollow_altars", 0.104f);
    }

    private void registerParallaxOrStaticBackground(GameManager.Region region, String folder, float groundLineFraction) {
        String l1 = "backgrounds/" + folder + "/layer1_background.png";
        String l2 = "backgrounds/" + folder + "/layer2_midground.png";
        String l3 = "backgrounds/" + folder + "/layer3_frontground.png";
        if (Gdx.files != null
                && Gdx.files.internal(l1).exists()
                && Gdx.files.internal(l2).exists()
                && Gdx.files.internal(l3).exists()) {
            ParallaxBackground bg = new ParallaxBackground(groundLineFraction, 540f);
            bg.addLayer(l1, 0.15f, 0.20f, -408f, true)
                    .addLayer(l2, 0.45f, 0.60f, -264f, false)
                    .addLayer(l3, 1.00f, 1.00f, 0f, false);
            if (bg.hasLayers()) {
                regionParallaxBackgrounds.put(region, bg);
                return;
            }
        }
        loadStaticRegionBackground(region, folder);
    }

    private void initPortalTextures() {
        if (Gdx.files == null) {
            return;
        }
        loadPortalTexture(GameManager.Region.TUTORIAL_HUB, "props/portal_hub.png");
        loadPortalTexture(GameManager.Region.FORGOTTEN_TEMPLE, "props/portal_forgotten_temple.png");
        loadPortalTexture(GameManager.Region.ASHEN_FOUNDRY, "props/portal_ashen_foundry.png");
        loadPortalTexture(GameManager.Region.OVERGROWN_SPIRE, "props/portal_overgrown_spire.png");
        loadPortalTexture(GameManager.Region.HOLLOW_ALTARS, "props/portal_hollow_altars.png");
        if (Gdx.files.internal("props/portal_locked.png").exists()) {
            lockedPortalTexture = new Texture(Gdx.files.internal("props/portal_locked.png"));
            lockedPortalTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
    }

    private void loadPortalTexture(GameManager.Region region, String path) {
        if (Gdx.files.internal(path).exists()) {
            Texture tex = new Texture(Gdx.files.internal(path));
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            portalTextures.put(region, tex);
        }
    }

    private Texture getPortalTexture(RegionPortal portal) {
        if (portal.isLocked() && lockedPortalTexture != null) {
            return lockedPortalTexture;
        }
        return portalTextures.get(portal.getDestination());
    }

    private Texture loadNearestPropTexture(String path) {
        if (Gdx.files != null && Gdx.files.internal(path).exists()) {
            Texture tex = new Texture(Gdx.files.internal(path));
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return tex;
        }
        return null;
    }

    private void initHubPropTextures() {
        if (Gdx.files == null) {
            return;
        }
        checkpointUnlitTexture = loadNearestPropTexture("props/checkpoint_unlit.png");
        checkpointLitTexture = loadNearestPropTexture("props/checkpoint_lit.png");
        upgradeAltarTexture = loadNearestPropTexture("props/upgrade_altar.png");
        weaponRackSwordTexture = loadNearestPropTexture("props/weapon_rack_sword.png");
        weaponRackGreatswordTexture = loadNearestPropTexture("props/weapon_rack_greatsword.png");
        weaponRackSpearTexture = loadNearestPropTexture("props/weapon_rack_spear.png");
        trainingDummyPassiveTexture = loadNearestPropTexture("props/training_dummy_passive.png");
        trainingDummyAggressiveTexture = loadNearestPropTexture("props/training_dummy_aggressive.png");

        String[] decorKeys = {
            "hub_lamp_post", "hub_candle_cluster", "hub_crates_barrel", "hub_mossy_urn",
            "hub_stone_bench", "hub_tattered_banner", "hub_signpost", "hub_lectern",
            "hub_glowing_mushrooms", "hub_brazier"
        };
        for (String key : decorKeys) {
            Texture tex = loadNearestPropTexture("props/" + key + ".png");
            if (tex != null) {
                hubDecorTextures.put(key, tex);
            }
        }
    }

    private Texture getWeaponRackTexture(WeaponStation ws) {
        if (ws == null || ws.getWeaponStrategy() == null) {
            return null;
        }
        String name = ws.getWeaponStrategy().getWeaponName().toLowerCase();
        if (name.contains("great")) {
            return weaponRackGreatswordTexture;
        }
        if (name.contains("spear")) {
            return weaponRackSpearTexture;
        }
        return weaponRackSwordTexture;
    }

    /** Curated Main Hub decorative prop placements: {key, x, y, warmGlowFlag ("1" = subtle fire/candle flicker)}. */
    private static final String[][] HUB_DECOR_PLACEMENTS = {
        // Western courtyard (y = 304)
        { "hub_glowing_mushrooms", "86",  "304", "0" },
        { "hub_stone_bench",       "140", "304", "0" },
        { "hub_lamp_post",         "206", "304", "1" },
        { "hub_mossy_urn",         "244", "304", "0" },
        { "hub_crates_barrel",     "336", "304", "0" },
        { "hub_tattered_banner",   "392", "304", "0" },
        // Sanctuary Dais ground floor (y = 320)
        { "hub_lectern",           "452", "320", "1" },
        { "hub_candle_cluster",    "584", "320", "1" },
        { "hub_candle_cluster",    "696", "320", "1" },
        { "hub_brazier",           "844", "320", "1" },
        // Waterfall bridge approach (y = 304)
        { "hub_tattered_banner",   "894", "304", "0" },
        { "hub_signpost",          "930", "304", "0" },
        { "hub_glowing_mushrooms", "1078","304", "0" },
        { "hub_lamp_post",         "1112","304", "1" },
        // 2nd Floor Training Deck (y = 480)
        { "hub_crates_barrel",     "516", "480", "0" },
        { "hub_candle_cluster",    "574", "480", "1" },
        { "hub_brazier",           "784", "480", "1" },
        // Pavilion Roof (y = 592)
        { "hub_tattered_banner",   "442", "592", "0" },
        { "hub_lamp_post",         "522", "592", "1" },
        { "hub_candle_cluster",    "734", "592", "1" },
        // Lower Cave path to Ashen Foundry (y = 48)
        { "hub_glowing_mushrooms", "1274","48",  "0" },
        { "hub_mossy_urn",         "1316","48",  "0" },
        { "hub_brazier",           "1368","48",  "1" },
        { "hub_crates_barrel",     "1422","48",  "0" },
        { "hub_brazier",           "1480","48",  "1" }
    };

    private void renderHubAndStationProps(GameManager.Region cur) {
        batch.setProjectionMatrix(worldCamera.combined);
        batch.begin();
        float pulse = 0.90f + 0.10f * (float) Math.sin(portalAnimTime * 3.5f);
        float fireFlicker = 0.94f + 0.06f * (float) Math.sin(portalAnimTime * 7.5f);

        // 1. Main Hub small decorative props ("perintilan kecil") behind interactables & entities
        if (cur == GameManager.Region.TUTORIAL_HUB && !hubDecorTextures.isEmpty()) {
            for (int i = 0; i < HUB_DECOR_PLACEMENTS.length; i++) {
                String[] spec = HUB_DECOR_PLACEMENTS[i];
                Texture tex = hubDecorTextures.get(spec[0]);
                if (tex == null) continue;
                float px = Float.parseFloat(spec[1]);
                float py = Float.parseFloat(spec[2]);
                if ("1".equals(spec[3])) {
                    batch.setColor(1f, fireFlicker, fireFlicker * 0.96f, 1f);
                } else {
                    batch.setColor(Color.WHITE);
                }
                batch.draw(tex, px, py, tex.getWidth(), tex.getHeight());
            }
            batch.setColor(Color.WHITE);
        }

        // 2. Gothic Portal Archways
        for (RegionPortal portal : activePortals) {
            Texture pTex = getPortalTexture(portal);
            if (pTex != null) {
                if (portal.isLocked()) {
                    batch.setColor(0.85f, 0.85f, 0.88f, 1f);
                } else {
                    batch.setColor(pulse, pulse, 1f, 1f);
                }
                float drawW = portal.getWidth() + 20f;
                float drawH = portal.getHeight() + 14f;
                float drawX = portal.getX() - 10f;
                float drawY = portal.getY();
                batch.draw(pTex, drawX, drawY, drawW, drawH);
            }
        }
        batch.setColor(Color.WHITE);

        // 3. Checkpoints (Sanctuary Monolith Shrine)
        for (Checkpoint cp : activeCheckpoints) {
            Texture cpTex = cp.isActivated() ? checkpointLitTexture : checkpointUnlitTexture;
            if (cpTex != null) {
                if (cp.isActivated()) {
                    batch.setColor(1f, fireFlicker, fireFlicker * 0.96f, 1f);
                } else {
                    batch.setColor(Color.WHITE);
                }
                float drawW = Math.max(cpTex.getWidth(), cp.getWidth());
                float drawH = cpTex.getHeight() * (drawW / cpTex.getWidth());
                float drawX = cp.getX() + (cp.getWidth() - drawW) * 0.5f;
                batch.draw(cpTex, drawX, cp.getY(), drawW, drawH);
            }
        }
        batch.setColor(Color.WHITE);

        // 4. Upgrade Altar
        if (upgradeStation != null && upgradeAltarTexture != null) {
            float glow = 0.94f + 0.06f * (float) Math.sin(portalAnimTime * 4.2f);
            batch.setColor(glow, 1f, glow, 1f);
            float drawW = Math.max(upgradeAltarTexture.getWidth(), upgradeStation.getWidth());
            float drawH = upgradeAltarTexture.getHeight();
            float drawX = upgradeStation.getX() + (upgradeStation.getWidth() - drawW) * 0.5f;
            batch.draw(upgradeAltarTexture, drawX, upgradeStation.getY(), drawW, drawH);
            batch.setColor(Color.WHITE);
        }

        // 5. Weapon Racks (Sword / Greatsword / Spear)
        for (WeaponStation ws : activeWeaponStations) {
            Texture rackTex = getWeaponRackTexture(ws);
            if (rackTex != null) {
                float drawW = rackTex.getWidth();
                float drawH = rackTex.getHeight();
                float drawX = ws.getX() + (ws.getWidth() - drawW) * 0.5f;
                batch.draw(rackTex, drawX, ws.getY(), drawW, drawH);
            }
        }

        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void loadStaticRegionBackground(GameManager.Region region, String folder) {
        if (Gdx.files == null) {
            return;
        }
        String primary = "backgrounds/" + folder + "/background.png";
        String fallback = "backgrounds/" + folder + "/layer1_background.png";
        String path = Gdx.files.internal(primary).exists() ? primary
                : (Gdx.files.internal(fallback).exists() ? fallback : null);
        if (path == null) {
            return;
        }
        Texture bg = new Texture(Gdx.files.internal(path));
        bg.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        regionBackgrounds.put(region, bg);
    }

    private void renderStaticBackground(Texture bg, float mapWidth, float mapHeight) {
        if (bg == null) {
            return;
        }
        batch.setProjectionMatrix(worldCamera.combined);
        batch.begin();
        batch.setColor(Color.WHITE);
        float texAspect = (float) bg.getWidth() / (float) bg.getHeight();
        float mapAspect = mapHeight > 0f ? (mapWidth / mapHeight) : texAspect;
        if (Math.abs(texAspect - mapAspect) <= 0.35f) {
            batch.draw(bg, 0f, 0f, mapWidth, mapHeight);
        } else {
            float drawH = Math.max(mapHeight, worldCamera.viewportHeight);
            float tileW = drawH * texAspect;
            for (float x = 0f; x < mapWidth; x += tileW) {
                batch.draw(bg, x, 0f, tileW, drawH);
            }
        }
        batch.end();
    }

    private TextButton createFloatingPopupButton(String text, TextButton.TextButtonStyle style) {
        TextButton button = new TextButton(text, style);
        button.align(Align.left);
        button.getLabel().setAlignment(Align.left);
        return button;
    }

    private void addFloatingPopupRow(Table parent, final TextButton button, float bottomPad) {
        final Label marker = new Label("-", theme.createLabelStyle(theme.getPopupItemFont(), MenuTheme.BONE_HOVER));
        marker.setAlignment(Align.left);
        marker.setVisible(false);

        button.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (!button.isDisabled()) {
                    marker.setVisible(true);
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_HOVER);
                }
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                marker.setVisible(false);
            }
        });

        parent.add(marker).width(18f).left().padBottom(bottomPad);
        parent.add(button).left().padBottom(bottomPad).row();
    }

    private Stage buildPauseStage() {
        Stage stage = new Stage(new ScreenViewport(), batch);
        Table root = new Table();
        root.setFillParent(true);
        stage.addActor(root);

        Table panel = new Table();
        panel.setBackground(theme.createPopupPanelDrawable());
        panel.pad(28f, 38f, 26f, 38f);
        panel.left();

        Label title = new Label("PAUSED", theme.createLabelStyle(theme.getMenuItemFont(), MenuTheme.BONE_HOVER));
        title.setAlignment(Align.left);

        Label identity = new Label("Account: " + AuthSession.getInstance().getDisplayIdentity(),
                theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        identity.setAlignment(Align.left);

        Image divider = new Image(theme.getWhitePixelDrawable());
        divider.setColor(new Color(0.87f, 0.84f, 0.77f, 0.45f));

        TextButton.TextButtonStyle btnStyle = theme.createFloatingPopupButtonStyle();
        TextButton resumeBtn = createFloatingPopupButton("Resume", btnStyle);
        TextButton saveBtn = createFloatingPopupButton("Save Progress", btnStyle);
        TextButton controlsBtn = createFloatingPopupButton("Controls", btnStyle);
        TextButton audioBtn = createFloatingPopupButton("Audio", btnStyle);
        TextButton menuBtn = createFloatingPopupButton("Save & Main Menu", btnStyle);

        Label hint = new Label("ESC - Resume", theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        hint.setAlignment(Align.left);

        panel.add(title).colspan(2).left().padBottom(4f).row();
        panel.add(identity).colspan(2).left().padBottom(10f).row();
        panel.add(divider).colspan(2).width(290f).height(2f).left().padBottom(16f).row();
        addFloatingPopupRow(panel, resumeBtn, 12f);
        addFloatingPopupRow(panel, saveBtn, 12f);
        addFloatingPopupRow(panel, controlsBtn, 12f);
        addFloatingPopupRow(panel, audioBtn, 12f);
        addFloatingPopupRow(panel, menuBtn, 14f);
        panel.add(hint).colspan(2).left().row();

        root.add(panel).center();

        resumeBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
                setPaused(false);
            }
        });

        saveBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                SaveManager.getInstance().saveGame(player, null);
                notificationPopup.show("PROGRESS SAVED", "Local save updated", Color.LIME);
                setPaused(false);
            }
        });

        controlsBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                controlsPopupOpen = true;
                controlsPopup.setVisible(true);
                syncInputProcessor();
            }
        });

        audioBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                audioPopupOpen = true;
                audioSettingsPopup.setVisible(true);
                syncInputProcessor();
            }
        });

        menuBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
                SaveManager.getInstance().saveGame(player, null);
                ScoreTracker.getInstance().finalizeRunScore();
                setPaused(false);
                game.showMainMenuScreen(null);
            }
        });

        return stage;
    }

    private Stage buildUpgradeStage() {
        Stage stage = new Stage(new ScreenViewport(), batch);
        Table root = new Table();
        root.setFillParent(true);
        stage.addActor(root);

        Table panel = new Table();
        panel.setBackground(theme.createPopupPanelDrawable());
        panel.pad(26f, 36f, 24f, 36f);
        panel.left();

        Label title = new Label("UPGRADE ALTAR", theme.createLabelStyle(theme.getMenuItemFont(), MenuTheme.BONE_HOVER));
        title.setAlignment(Align.left);

        upgradePointsLabel = new Label("Available Points: 0   -   Level 1",
                theme.createLabelStyle(theme.getInfoFont(), MenuTheme.MUTED_TEXT));
        upgradePointsLabel.setAlignment(Align.left);

        Image divider = new Image(theme.getWhitePixelDrawable());
        divider.setColor(MenuTheme.CONN_GREEN_BAR);

        TextButton.TextButtonStyle btnStyle = theme.createFloatingPopupButtonStyle();
        vitalityBtn = createFloatingPopupButton("[1] Vitality", btnStyle);
        strengthBtn = createFloatingPopupButton("[2] Strength", btnStyle);
        enduranceBtn = createFloatingPopupButton("[3] Endurance", btnStyle);
        agilityBtn = createFloatingPopupButton("[4] Agility", btnStyle);

        vitalityValueLabel = new Label("", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.MUTED_TEXT));
        strengthValueLabel = new Label("", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.MUTED_TEXT));
        enduranceValueLabel = new Label("", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.MUTED_TEXT));
        agilityValueLabel = new Label("", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.MUTED_TEXT));

        TextButton closeBtn = createFloatingPopupButton("Close Altar", btnStyle);
        Label hint = new Label("Keys [1-4] Allocate   -   [F / ESC] Close",
                theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        hint.setAlignment(Align.left);

        panel.add(title).colspan(3).left().padBottom(4f).row();
        panel.add(upgradePointsLabel).colspan(3).left().padBottom(10f).row();
        panel.add(divider).colspan(3).width(470f).height(2f).left().padBottom(14f).row();

        addUpgradeStatRow(panel, vitalityBtn, vitalityValueLabel, AttributeType.VITALITY, 10f);
        addUpgradeStatRow(panel, strengthBtn, strengthValueLabel, AttributeType.STRENGTH, 10f);
        addUpgradeStatRow(panel, enduranceBtn, enduranceValueLabel, AttributeType.ENDURANCE, 10f);
        addUpgradeStatRow(panel, agilityBtn, agilityValueLabel, AttributeType.AGILITY, 16f);

        final Label closeMarker = new Label("-", theme.createLabelStyle(theme.getPopupItemFont(), MenuTheme.BONE_HOVER));
        closeMarker.setAlignment(Align.left);
        closeMarker.setVisible(false);
        closeBtn.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                closeMarker.setVisible(true);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                closeMarker.setVisible(false);
            }
        });
        closeBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
                if (upgradeStation != null) {
                    upgradeStation.closeMenu();
                    syncInputProcessor();
                }
            }
        });

        panel.add(closeMarker).width(18f).left().padBottom(12f);
        panel.add(closeBtn).colspan(2).left().padBottom(12f).row();
        panel.add(hint).colspan(3).left().row();

        root.add(panel).center();
        return stage;
    }

    private void addUpgradeStatRow(Table parent, final TextButton statBtn, Label valueLabel,
            final AttributeType type, float bottomPad) {
        final Label marker = new Label("-", theme.createLabelStyle(theme.getPopupItemFont(), MenuTheme.BONE_HOVER));
        marker.setAlignment(Align.left);
        marker.setVisible(false);

        statBtn.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (!statBtn.isDisabled()) {
                    marker.setVisible(true);
                }
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                marker.setVisible(false);
            }
        });
        statBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!statBtn.isDisabled()) {
                    applyStatUpgrade(type);
                }
            }
        });

        valueLabel.setAlignment(Align.right);
        parent.add(marker).width(18f).left().padBottom(bottomPad);
        parent.add(statBtn).left().padRight(24f).padBottom(bottomPad);
        parent.add(valueLabel).expandX().right().padBottom(bottomPad).row();
    }

    private void refreshUpgradePopup() {
        PlayerAttributes attr = player.getAttributes();
        int points = attr.getAttributePoints();
        upgradePointsLabel.setText("Available Points: " + points + "   -   Level " + attr.getLevel());
        upgradePointsLabel.setColor(points > 0 ? MenuTheme.CONN_CHECKING : MenuTheme.MUTED_TEXT);

        vitalityValueLabel.setText(attr.getVitality() + "  -  Max HP " + attr.getMaxHP());
        strengthValueLabel.setText(attr.getStrength() + "  -  Phys Dmg "
                + String.format("%.0f%%", attr.getPhysicalDamageScaling() * 100));
        enduranceValueLabel.setText(attr.getEndurance() + "  -  Max SP " + (int) attr.getMaxStamina());
        agilityValueLabel.setText(attr.getAgility() + "  -  Spd/Dash "
                + String.format("%.0f%%", attr.getMoveSpeedMultiplier() * 100)
                + " | Jump "
                + String.format("%.0f%%", attr.getJumpHeightMultiplier() * 100));

        boolean noPoints = points <= 0;
        vitalityBtn.setDisabled(noPoints);
        strengthBtn.setDisabled(noPoints);
        enduranceBtn.setDisabled(noPoints);
        agilityBtn.setDisabled(noPoints);
    }

    private void applyStatUpgrade(AttributeType type) {
        if (upgradeStation != null && upgradeStation.upgrade(player, type)) {
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.STAT_UPGRADE);
            SaveManager.getInstance().saveGame(player, null);
            refreshUpgradePopup();
        }
    }

    private void syncInputProcessor() {
        if (paused) {
            if (controlsPopupOpen) {
                Gdx.input.setInputProcessor(controlsStage);
            } else if (audioPopupOpen) {
                Gdx.input.setInputProcessor(audioStage);
            } else {
                Gdx.input.setInputProcessor(checkpointPopupOpen ? checkpointStage : pauseStage);
            }
        } else if (upgradeStation != null && upgradeStation.isMenuOpen()) {
            Gdx.input.setInputProcessor(upgradeStage);
        } else {
            Gdx.input.setInputProcessor(null);
        }
    }

    private void setPaused(boolean paused) {
        this.paused = paused;
        if (!paused) {
            controlsPopupOpen = false;
            controlsPopup.setVisible(false);
            audioPopupOpen = false;
            audioSettingsPopup.setVisible(false);
        }
        AudioManager.getInstance().setMusicDucked(paused);
        syncInputProcessor();
    }

    @Override
    public void show() {
        syncInputProcessor();
    }

    @Override
    public void hide() {
        AudioManager.getInstance().setMusicDucked(false);
        if (Gdx.input.getInputProcessor() == pauseStage
                || Gdx.input.getInputProcessor() == checkpointStage
                || Gdx.input.getInputProcessor() == upgradeStage
                || Gdx.input.getInputProcessor() == controlsStage
                || Gdx.input.getInputProcessor() == audioStage) {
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
        upgradeStage.getViewport().update(width, height, true);
        controlsStage.getViewport().update(width, height, true);
        audioStage.getViewport().update(width, height, true);
        if (player != null)
            snapCameraToPlayer();
    }

    public void setRegion(GameManager.Region region) {
        setRegion(region, GameManager.getInstance().getCurrentRegion());
    }

    private void setRegion(GameManager.Region region, GameManager.Region arrivalFromRegion) {
        GameManager.getInstance().setCurrentRegion(region);
        activePortals.clear();
        activeEnemies.clear();
        spawnedEnemyBuffer.clear();
        activeBoss = null;
        bossBannerTimer = 0f;
        hasDefeatedBossPosition = false;
        bossReturnPortalSpawned = false;
        abbotCorpseActive = false;
        abbotImpacts.clear();
        rewardOrb = null;
        rootCorpseActive = false;
        rootOrbPending = false;
        anvilCorpseActive = false;
        anvilCorePending = false;
        catSleepActive = false;
        catPetted = false;
        anvilImpacts.clear();
        anvilDust.clear();
        anvilTremors.clear();
        shakeTime = 0f;
        rootNodeBursts.clear();
        slagImpacts.clear();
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
            // Hub map provides full Tiled terrain collision down to y=48.5 (and fall rescue below -80).
            player.setGroundY(-200f);
            setupMainHubEnvironment();
            RegionPortal returnPortal = (arrivalFromRegion != null && arrivalFromRegion != GameManager.Region.TUTORIAL_HUB)
                    ? findPortalByDestination(arrivalFromRegion)
                    : null;
            if (returnPortal != null) {
                spawnPlayerAtPortal(returnPortal);
            } else {
                player.setX(hubSpawnX);
                player.setY(hubSpawnY);
            }
        } else {
            activeArenaMap = arenaMaps.get(region);
            activeGroundY = activeArenaMap != null ? activeArenaMap.getGroundY() : groundY;
            player.setGroundY(activeArenaMap != null && activeArenaMap.hasSolidCollision() ? -200f : activeGroundY);
            setupCombatRegion(region);
        }

        player.setVelocityY(0f);
        player.setGrounded(true);

        snapCameraToPlayer();
        syncInputProcessor();
        AudioManager.getInstance().playRegionMusic(region);
        player.getAttributes().notifyCombatLog("Entered: " + region.getDisplayName());
    }

    private RegionPortal findPortalByDestination(GameManager.Region destination) {
        for (RegionPortal portal : activePortals) {
            if (portal.getDestination() == destination) {
                return portal;
            }
        }
        return null;
    }

    private void spawnPlayerAtPortal(RegionPortal portal) {
        float spawnX = portal.getX() + (portal.getWidth() - player.getWidth()) * 0.5f;
        float spawnY = portal.getY();
        player.setX(spawnX);
        player.setY(spawnY);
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

        // Spawn player directly at the region's entry portal
        RegionPortal entryPortal = findPortalByDestination(GameManager.Region.TUTORIAL_HUB);
        if (entryPortal == null && !activePortals.isEmpty()) {
            entryPortal = activePortals.get(0);
        }
        if (entryPortal != null) {
            spawnPlayerAtPortal(entryPortal);
        } else if (activeArenaMap != null) {
            player.setX(activeArenaMap.getPlayerSpawnX());
            player.setY(activeArenaMap.getPlayerSpawnY());
        } else {
            player.setX(160f);
            player.setY(activeGroundY);
        }

        // Regional Checkpoints (prefer Tiled Interactables, fallback to default
        // checkpoint)
        if (activeArenaMap != null && !activeArenaMap.getCheckpoints().isEmpty()) {
            for (Checkpoint cp : activeArenaMap.getCheckpoints()) {
                if (lastActivatedCheckpoint != null
                        && lastActivatedCheckpoint.getRegion() == region
                        && lastActivatedCheckpoint.getId() != null
                        && lastActivatedCheckpoint.getId().equals(cp.getId())) {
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
                    float spawnY = es.y;
                    if (activeArenaMap != null) {
                        float contourY = activeArenaMap.sampleGroundContourY(es.x + 36f);
                        if (!Float.isNaN(contourY) && Math.abs(es.y - contourY) <= 160f) {
                            spawnY = contourY;
                        }
                    }
                    Enemy boss = currentEnemyFactory.createBoss(es.x, spawnY);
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

        // 0. Mengelus kucing final boss yang sudah tertidur = akhir pertarungan
        if (isNearSleepingCat()) {
            petSleepingCat();
            return;
        }

        // 1. Checkpoint interaction
        for (Checkpoint cp : activeCheckpoints) {
            if (cp.isPlayerNearby(px, py)) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                showCheckpointOptions(cp);
                return;
            }
        }

        // 2. Upgrade Altar interaction
        if (upgradeStation != null && upgradeStation.isPlayerNearby(px, py)) {
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
            upgradeStation.toggleMenu();
            if (upgradeStation.isMenuOpen()) {
                refreshUpgradePopup();
            }
            syncInputProcessor();
            return;
        }

        // 3. Target Practice dummy mode toggle
        if (hubTrainingDummy != null && Math.abs(px - hubTrainingDummy.getX()) < 65f
                && Math.abs(py - hubTrainingDummy.getY()) < 65f) {
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
            hubTrainingDummy.toggleMode();
            player.getAttributes().notifyCombatLog(
                    hubTrainingDummy.isAggressiveMode() ? "Practice - Aggressive" : "Practice - Passive");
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
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
                    player.getAttributes().notifyCombatLog("Locked - " + portal.getLabel());
                    return;
                }
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.PORTAL_ENTER);
                setRegion(portal.getDestination());
                return;
            }
        }
    }

    private void showCheckpointOptions(final Checkpoint checkpoint) {
        checkpointStage.clear();
        Table root = new Table();
        root.setFillParent(true);
        checkpointStage.addActor(root);

        Table panel = new Table();
        panel.setBackground(theme.createPopupPanelDrawable());
        panel.pad(28f, 38f, 26f, 38f);
        panel.left();

        Label title = new Label("CHECKPOINT", theme.createLabelStyle(theme.getMenuItemFont(), MenuTheme.BONE_HOVER));
        title.setAlignment(Align.left);

        Label nameLabel = new Label(checkpoint.getName(),
                theme.createLabelStyle(theme.getInfoFont(), MenuTheme.CONN_CHECKING));
        nameLabel.setAlignment(Align.left);

        String promptText = lastActivatedCheckpoint == null
                ? "Save your progress at this checkpoint?"
                : "Save here or travel to " + lastActivatedCheckpoint.getName() + "?";
        Label prompt = new Label(promptText, theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        prompt.setWrap(true);
        prompt.setAlignment(Align.left);

        Image divider = new Image(theme.getWhitePixelDrawable());
        divider.setColor(MenuTheme.CONN_CHECKING);

        TextButton.TextButtonStyle btnStyle = theme.createFloatingPopupButtonStyle();
        TextButton saveBtn = createFloatingPopupButton("Save Here", btnStyle);
        TextButton travelBtn = lastActivatedCheckpoint != null
                ? createFloatingPopupButton("Teleport to Last Checkpoint", btnStyle)
                : null;
        TextButton hubBtn = checkpoint.getRegion() != GameManager.Region.TUTORIAL_HUB
                ? createFloatingPopupButton("Teleport to Main Hub", btnStyle)
                : null;
        TextButton cancelBtn = createFloatingPopupButton("Cancel", btnStyle);

        Label hint = new Label("ESC - Close", theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        hint.setAlignment(Align.left);

        panel.add(title).colspan(2).left().padBottom(4f).row();
        panel.add(nameLabel).colspan(2).left().padBottom(4f).row();
        panel.add(prompt).colspan(2).width(360f).left().padBottom(10f).row();
        panel.add(divider).colspan(2).width(360f).height(2f).left().padBottom(14f).row();

        addFloatingPopupRow(panel, saveBtn, 10f);
        if (travelBtn != null) {
            addFloatingPopupRow(panel, travelBtn, 10f);
        }
        if (hubBtn != null) {
            addFloatingPopupRow(panel, hubBtn, 10f);
        }
        addFloatingPopupRow(panel, cancelBtn, 14f);
        panel.add(hint).colspan(2).left().row();

        root.add(panel).center();

        saveBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                closeCheckpointPopup();
                saveAtCheckpoint(checkpoint);
            }
        });
        if (travelBtn != null) {
            travelBtn.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    closeCheckpointPopup();
                    teleportToLastCheckpoint();
                }
            });
        }
        if (hubBtn != null) {
            hubBtn.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    closeCheckpointPopup();
                    teleportToMainHubCheckpoint();
                }
            });
        }
        cancelBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
                closeCheckpointPopup();
            }
        });

        checkpointPopupOpen = true;
        setPaused(true);
    }

    private void closeCheckpointPopup() {
        checkpointPopupOpen = false;
        checkpointStage.clear();
        setPaused(false);
    }

    private void saveAtCheckpoint(Checkpoint checkpoint) {
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.CHECKPOINT_ACTIVATE);
        if (checkpoint.getRegion() == GameManager.Region.TUTORIAL_HUB) {
            checkpoint.setActivated(true);
            player.getAttributes().restoreFullHealthAndStamina();
            SaveManager.getInstance().saveGame(player, checkpoint);
            player.getAttributes().notifyCombatLog("Saved - Sanctuary");
            notificationPopup.show("SANCTUARY RESTORED", "HP, Stamina & Flasks Replenished", Color.GOLD);
        } else {
            lastActivatedCheckpoint = checkpoint;
            checkpoint.activate(player);
            notificationPopup.showCheckpointActivated(checkpoint.getName());
        }

        submitRunScore("Checkpoint");
    }

    private void teleportToLastCheckpoint() {
        if (lastActivatedCheckpoint == null) {
            return;
        }
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.PORTAL_ENTER);
        SaveManager.getInstance().saveGame(player, null);
        String targetName = lastActivatedCheckpoint.getName();
        setRegion(lastActivatedCheckpoint.getRegion(), null);
        player.setX(lastActivatedCheckpoint.getRespawnX());
        player.setY(lastActivatedCheckpoint.getRespawnY());
        snapCameraToPlayer();
        player.getAttributes().notifyCombatLog("Warped - " + targetName);
        notificationPopup.show("CHECKPOINT TRAVEL", targetName, Color.GOLD);
    }

    private void teleportToMainHubCheckpoint() {
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.PORTAL_ENTER);
        SaveManager.getInstance().saveGame(player, null);
        setRegion(GameManager.Region.TUTORIAL_HUB, null);
        player.setX(hubMapManager.getCheckpointSpawnX());
        player.setY(hubMapManager.getCheckpointSpawnY());
        snapCameraToPlayer();
        player.getAttributes().notifyCombatLog("Warped - Main Hub");
        notificationPopup.show("CHECKPOINT TRAVEL", "Main Hub Checkpoint", Color.GOLD);
    }

    private void updateCameraZoomForActiveMap() {
        float mapW;
        float mapH;
        GameManager.Region cur = GameManager.getInstance().getCurrentRegion();
        if (cur == GameManager.Region.TUTORIAL_HUB && hubMapManager != null) {
            mapW = hubMapManager.getMapWidth();
            mapH = hubMapManager.getMapHeight();
        } else if (activeArenaMap != null) {
            mapW = Math.max(1f, activeArenaMap.getMaxX() - activeArenaMap.getMinX());
            mapH = activeArenaMap.getMapHeight();
        } else {
            worldCamera.zoom = 1f;
            return;
        }
        if (worldCamera.viewportWidth > 0f && worldCamera.viewportHeight > 0f && mapW > 0f && mapH > 0f) {
            float maxZoomW = mapW / worldCamera.viewportWidth;
            float maxZoomH = mapH / worldCamera.viewportHeight;
            worldCamera.zoom = Math.min(1f, Math.min(maxZoomW, maxZoomH));
        } else {
            worldCamera.zoom = 1f;
        }
    }

    private float cameraTargetX() {
        float desiredX = player.getX() + player.getWidth() / 2f;
        float visW = worldCamera.viewportWidth * worldCamera.zoom;
        if (GameManager.getInstance().getCurrentRegion() == GameManager.Region.TUTORIAL_HUB) {
            if (hubMapManager != null) {
                return hubMapManager.clampCameraX(desiredX, visW);
            }
            return desiredX;
        }
        if (activeArenaMap != null) {
            return activeArenaMap.clampCameraX(desiredX, visW);
        }
        float arenaW = DEFAULT_ARENA_MAX_X - DEFAULT_ARENA_MIN_X;
        if (arenaW <= visW) {
            return (DEFAULT_ARENA_MIN_X + DEFAULT_ARENA_MAX_X) * 0.5f;
        }
        float halfW = visW * 0.5f;
        return Math.max(DEFAULT_ARENA_MIN_X + halfW, Math.min(DEFAULT_ARENA_MAX_X - halfW, desiredX));
    }

    private float cameraTargetY() {
        float visH = worldCamera.viewportHeight * worldCamera.zoom;
        if (GameManager.getInstance().getCurrentRegion() == GameManager.Region.TUTORIAL_HUB) {
            if (hubMapManager != null) {
                return hubMapManager.clampCameraY(player.getY() + 40f, visH);
            }
            return Math.max(activeGroundY + visH * 0.195f, player.getY() + 30f);
        }
        if (activeArenaMap != null) {
            return activeArenaMap.clampCameraY(player.getY() + 40f, visH);
        }
        return Math.max(activeGroundY + visH * 0.195f, player.getY() + 30f);
    }

    private void snapCameraToPlayer() {
        updateCameraZoomForActiveMap();
        worldCamera.position.x = cameraTargetX();
        worldCamera.position.y = cameraTargetY();
        worldCamera.update();
    }

    private void drawModalScrim(float alpha) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0f, 0f, 0f, alpha);
        shapeRenderer.rect(0, 0, uiCamera.viewportWidth, uiCamera.viewportHeight);
        shapeRenderer.end();
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (controlsPopupOpen) {
                controlsPopup.handleEscape();
                return;
            } else if (audioPopupOpen) {
                audioSettingsPopup.handleEscape();
                return;
            } else if (checkpointPopupOpen) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
                closeCheckpointPopup();
                return;
            } else if (upgradeStation != null && upgradeStation.isMenuOpen()) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
                upgradeStation.closeMenu();
                syncInputProcessor();
                return;
            } else {
                AudioManager.getInstance().playSfx(paused ? AudioManager.SoundEffect.UI_BACK : AudioManager.SoundEffect.UI_CLICK);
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
        notificationPopup.render(shapeRenderer, batch, theme.getPopupItemFont(), theme.getInfoFont(), uiCamera);

        if (paused) {
            drawModalScrim(0.78f);
            if (controlsPopupOpen) {
                controlsStage.act(delta);
                controlsStage.draw();
            } else if (audioPopupOpen) {
                audioStage.act(delta);
                audioStage.draw();
            } else if (checkpointPopupOpen) {
                checkpointStage.act(delta);
                checkpointStage.draw();
            } else {
                pauseStage.act(delta);
                pauseStage.draw();
            }
        } else if (upgradeStation != null && upgradeStation.isMenuOpen()) {
            refreshUpgradePopup();
            drawModalScrim(0.72f);
            upgradeStage.act(delta);
            upgradeStage.draw();
        }
    }

    private void updateWorld(float delta) {
        // Clamp large frame spikes (e.g. window drag / pause) to prevent collision tunneling
        delta = Math.min(delta, 0.05f);
        updateHudCombatLogs(delta);
        handleDebugKeys();

        if (player.getAttributes().isDead()) {
            handlePlayerDeath();
            return;
        }

        GameManager.Region cur = GameManager.getInstance().getCurrentRegion();

        float prevX = player.getX();
        float prevY = player.getY();
        if (isPlayerAsleepByPurr()) {
            player.move(0f);          // tertidur oleh dengkuran kucing: tidak bisa bergerak/menyerang
        } else {
            inputHandler.handleInput(player);
        }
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

        float visW = worldCamera.viewportWidth * worldCamera.zoom;
        float visH = worldCamera.viewportHeight * worldCamera.zoom;
        float targetCamX = cameraTargetX();
        float targetCamY = cameraTargetY();
        // lepas guncangan frame sebelumnya dulu supaya tidak menumpuk ke posisi kamera
        worldCamera.position.x -= lastShakeX;
        worldCamera.position.y -= lastShakeY;
        worldCamera.position.x += (targetCamX - worldCamera.position.x) * 5.5f * delta;
        if (cur == GameManager.Region.TUTORIAL_HUB && hubMapManager != null) {
            worldCamera.position.x = hubMapManager.clampCameraX(worldCamera.position.x, visW);
        } else if (cur != GameManager.Region.TUTORIAL_HUB && activeArenaMap != null) {
            worldCamera.position.x = activeArenaMap.clampCameraX(worldCamera.position.x, visW);
        }
        worldCamera.position.y += (targetCamY - worldCamera.position.y) * 5.5f * delta;
        if (cur == GameManager.Region.TUTORIAL_HUB && hubMapManager != null) {
            worldCamera.position.y = hubMapManager.clampCameraY(worldCamera.position.y, visH);
        } else if (cur != GameManager.Region.TUTORIAL_HUB && activeArenaMap != null) {
            worldCamera.position.y = activeArenaMap.clampCameraY(worldCamera.position.y, visH);
        }
        lastShakeX = 0f;
        lastShakeY = 0f;
        if (shakeTime > 0f) {
            shakeTime -= delta;
            float k = shakeStrength * Math.max(0f, shakeTime) / 0.35f;
            lastShakeY = MathUtils.cos(shakeTime * 75f) * k;     // hentakan: naik-turun saja
            worldCamera.position.y += lastShakeY;
        }
        worldCamera.update();
        uiCamera.update();

        if (!player.getActiveProjectiles().isEmpty()) {
            activeWorldProjectiles.addAll(player.getActiveProjectiles());
            player.getActiveProjectiles().clear();
        }

        for (int i = activeEnemies.size() - 1; i >= 0; i--) {
            Enemy enemy = activeEnemies.get(i);
            float prevEx = enemy.getX();
            float prevEy = enemy.getY();
            enemy.update(delta, player);
            if (cur != GameManager.Region.TUTORIAL_HUB) {
                if (activeArenaMap != null) {
                    activeArenaMap.resolveEnemyCollisions(enemy, prevEx, prevEy, delta);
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
                if (enemy instanceof RootNode) {
                    rootNodeBursts.add(new float[] { enemy.getX() + enemy.getWidth() / 2f, enemy.getY(), 0f });
                }
                if (enemy.awardsReward()) {
                    if (!(enemy instanceof BossEnemy)) {
                        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_DEATH);
                    }
                    int xpEarned = enemy.getXpReward();
                    player.getAttributes().addXP(xpEarned);
                    ScoreTracker.getInstance().addKill(enemy);
                    SaveManager.getInstance().saveGame(player, null);
                    player.getAttributes().notifyCombatLog(
                            "Killed " + enemy.getName() + " +" + enemy.getScoreType().getPoints());
                }
                activeEnemies.remove(i);
            }
        }

        // Musuh yang dipanggil musuh lain (mis. Spore Minion) bergabung ke daftar musuh aktif
        if (!spawnedEnemyBuffer.isEmpty()) {
            activeEnemies.addAll(spawnedEnemyBuffer);
            spawnedEnemyBuffer.clear();
        }

        if (rewardOrb != null) {
            rewardOrb.update(delta, player);
            if (rewardOrb.isClaimed()) rewardOrb = null;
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
                if (proj.getType() == Projectile.Type.IRON_CHUNK) {
                    anvilDust.add(new float[] { proj.getX() + proj.getWidth() / 2f, Math.max(proj.getY(), activeGroundY), 0f });
                }
                if (proj.getType() == Projectile.Type.MOLTEN_SLAG) {
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_EXPLODE);
                    slagImpacts.add(new float[] { proj.getX() + proj.getWidth() / 2f,
                            Math.max(proj.getY() + proj.getHeight() / 2f, activeGroundY + 16f), 0f });
                }
                activeWorldProjectiles.remove(i);
            }
        }
    }

    private void renderWorld(float delta) {
        GameManager.Region cur = GameManager.getInstance().getCurrentRegion();

        Texture regionBg = regionBackgrounds.get(cur);
        ParallaxBackground parallaxBg = regionParallaxBackgrounds.get(cur);

        if (cur == GameManager.Region.TUTORIAL_HUB) {
            ScreenUtils.clear(0.043f, 0.110f, 0.157f, 1f);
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
            if (parallaxBg != null) {
                parallaxBg.render(batch, worldCamera, activeGroundY);
            } else {
                renderStaticBackground(regionBg, hubMapManager.getMapWidth(), hubMapManager.getMapHeight());
            }
            hubMapManager.render(worldCamera);
        } else {
            if (parallaxBg != null) {
                float baseGroundY = activeArenaMap != null
                        ? activeArenaMap.getBaseGroundContourY()
                        : activeGroundY;
                parallaxBg.render(batch, worldCamera, baseGroundY);
            } else {
                float bgMapW = activeArenaMap != null ? activeArenaMap.getMapWidth() : DEFAULT_ARENA_MAX_X;
                float bgMapH = activeArenaMap != null ? activeArenaMap.getMapHeight() : worldCamera.viewportHeight;
                renderStaticBackground(regionBg, bgMapW, bgMapH);
            }
            if (activeArenaMap != null) {
                activeArenaMap.render(worldCamera);
            }
        }

        portalAnimTime += delta;
        renderHubAndStationProps(cur);

        shapeRenderer.setProjectionMatrix(worldCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        if (cur != GameManager.Region.TUTORIAL_HUB) {
            if (parallaxBg == null && regionBg == null) {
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

        // Portals (fallback colored rectangle only when no portal texture is loaded)
        for (RegionPortal portal : activePortals) {
            if (getPortalTexture(portal) != null) {
                continue;
            }
            Color pColor = portal.isLocked() ? Color.DARK_GRAY : portal.getColor();
            shapeRenderer.setColor(0.30f, 0.30f, 0.35f, 1f);
            shapeRenderer.rect(portal.getX() - 6, portal.getY(), 6, portal.getHeight());
            shapeRenderer.rect(portal.getX() + portal.getWidth(), portal.getY(), 6, portal.getHeight());
            shapeRenderer.rect(portal.getX() - 6, portal.getY() + portal.getHeight(), portal.getWidth() + 12, 8);
            shapeRenderer.setColor(pColor);
            shapeRenderer.rect(portal.getX(), portal.getY(), portal.getWidth(), portal.getHeight());
        }

        // Checkpoints (fallback shape only when sprite missing)
        for (Checkpoint cp : activeCheckpoints) {
            if ((cp.isActivated() ? checkpointLitTexture : checkpointUnlitTexture) != null) {
                continue;
            }
            shapeRenderer.setColor(0.15f, 0.15f, 0.18f, 1f);
            shapeRenderer.rect(cp.getX() - 6f, cp.getY(), cp.getWidth() + 12f, 14f);

            shapeRenderer.setColor(cp.getColor());
            shapeRenderer.rect(cp.getX(), cp.getY() + 14f, cp.getWidth(), cp.getHeight() - 14f);

            shapeRenderer.setColor(cp.isActivated() ? Color.GOLD : Color.GRAY);
            shapeRenderer.circle(cp.getX() + cp.getWidth() / 2f, cp.getY() + cp.getHeight() - 24f, 14f);
            shapeRenderer.setColor(cp.isActivated() ? Color.FIREBRICK : Color.DARK_GRAY);
            shapeRenderer.circle(cp.getX() + cp.getWidth() / 2f, cp.getY() + cp.getHeight() - 24f, 8f);
        }

        // Upgrade Station (fallback shape only when sprite missing)
        if (upgradeStation != null && upgradeAltarTexture == null) {
            shapeRenderer.setColor(upgradeStation.getColor());
            shapeRenderer.rect(upgradeStation.getX(), upgradeStation.getY(), upgradeStation.getWidth(),
                    upgradeStation.getHeight());
            shapeRenderer.setColor(Color.LIME);
            shapeRenderer.rect(upgradeStation.getX() + 6, upgradeStation.getY() + 10, upgradeStation.getWidth() - 12,
                    12);
        }

        // Weapon Stations (fallback shape only when sprite missing)
        for (WeaponStation ws : activeWeaponStations) {
            if (getWeaponRackTexture(ws) != null) {
                continue;
            }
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

        // Petak es Rootwarden (Frost Bloom): pemain di atasnya melambat
        if (activeBoss instanceof RootwardenBoss
                && (debugRender || AssetManager.getInstance().getFrames("vfx_frostfield") == null)) {
            for (float[] f : ((RootwardenBoss) activeBoss).getFrostFields()) {
                shapeRenderer.setColor(0.55f, 0.85f, 1f, 1f);
                shapeRenderer.rect(f[0], f[1], f[2], f[3]);
                shapeRenderer.setColor(0.85f, 0.97f, 1f, 1f);
                shapeRenderer.rect(f[0], f[1] + f[3] - 3f, f[2], 3f);
            }
        }
        // Frost Heart yang menunggu diambil pemain
        if (rewardOrb != null && !rewardOrb.isClaimed()
                && AssetManager.getInstance().getFrames("root_heart") == null
                && AssetManager.getInstance().getFrames("vfx_heart") == null) {
            float ocx = rewardOrb.getX() + RewardOrbPickup.SIZE / 2f;
            float ocy = rewardOrb.getY() + RewardOrbPickup.SIZE / 2f;
            float glow = 1f + 0.15f * (float) Math.sin(rewardOrb.getAge() * 6f);
            shapeRenderer.setColor(0.25f, 0.55f, 0.95f, 1f);
            shapeRenderer.circle(ocx, ocy, 15f * glow);
            shapeRenderer.setColor(0.55f, 0.85f, 1f, 1f);
            shapeRenderer.circle(ocx, ocy, 10f);
            shapeRenderer.setColor(Color.WHITE);
            shapeRenderer.circle(ocx - 3f, ocy + 3f, 3f);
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

            boolean hasLionSprite = enemy instanceof ForgeBrute
                    && AssetManager.getInstance().getAnimation("lion_idle") != null;
            boolean hasSlagSprite = enemy instanceof SlagHurler
                    && AssetManager.getInstance().getAnimation("slag_idle") != null;
            boolean hasBulwarkSprite = enemy instanceof ShieldBulwark
                    && AssetManager.getInstance().getAnimation("bulwark_idle") != null;
            boolean hasWizSprite = enemy instanceof Pyromancer
                    && AssetManager.getInstance().getAnimation("wiz_idle") != null;
            boolean hasSporeSprite = enemy instanceof SporeSummoner
                    && AssetManager.getInstance().getAnimation("spore_idle") != null;
            boolean hasMinionSprite = enemy instanceof SporeMinion
                    && AssetManager.getInstance().getAnimation("minion_idle") != null;
            boolean hasWeaverSprite = enemy instanceof RootWeaver
                    && AssetManager.getInstance().getAnimation("rootweaver_idle") != null;
            boolean hasDummySprite = enemy instanceof TrainingDummy
                    && trainingDummyPassiveTexture != null;
            boolean hasAnvilSprite = enemy instanceof AnvilWardenBoss
                    && AssetManager.getInstance().getAnimation("anvil_idle") != null;
            boolean hasCatSprite = enemy instanceof SuperMegaCrazyKillerBoss
                    && AssetManager.getInstance().getFrames("cat_stare") != null;
            boolean hasRootSprite = hasAnvilSprite || hasCatSprite || (enemy instanceof RootwardenBoss
                    && AssetManager.getInstance().getAnimation("root_idle") != null)
                    || (enemy instanceof RootNode && AssetManager.getInstance().getFrames("vfx_rootnode") != null);

            if (!hasMonkSprite && !hasNinjaSprite && !hasHarpySprite && !hasAbbotSprite
                    && !hasLionSprite && !hasSlagSprite && !hasBulwarkSprite && !hasWizSprite
                    && !hasSporeSprite && !hasMinionSprite && !hasWeaverSprite && !hasDummySprite
                    && !hasRootSprite) {
                if (enemy.isFrozen()) {
                    shapeRenderer.setColor(Color.SKY);
                } else if (enemy.isStunnedOrFrozen()) {
                    shapeRenderer.setColor(Color.YELLOW);
                } else if (enemy instanceof BossEnemy && ((BossEnemy) enemy).isInvulnerable()) {
                    shapeRenderer.setColor(Color.LIGHT_GRAY);
                } else if (enemy instanceof RootwardenBoss && ((RootwardenBoss) enemy).isRootedOrRooting()) {
                    shapeRenderer.setColor(Color.FOREST);       // tertanam: pertahanan naik
                } else if (enemy instanceof RootwardenBoss && ((RootwardenBoss) enemy).isVulnerable()) {
                    shapeRenderer.setColor(Color.ORANGE);       // tercabut paksa: rentan
                } else if (enemy instanceof RootNode) {
                    shapeRenderer.setColor(Color.BROWN);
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
            float barY = enemy.getY() + (hasBulwarkSprite ? BULWARK_HP_BAR_Y
                    : (hasWizSprite ? enemy.getHeight() / 2f + WIZ_HP_BAR_DY
                    : (hasSporeSprite ? SPORE_HP_BAR_Y
                    : (hasMinionSprite ? MINION_HP_BAR_Y
                    : (hasWeaverSprite ? WEAVER_HP_BAR_Y : enemy.getHeight() + 6)))));
            shapeRenderer.setColor(Color.BLACK);
            shapeRenderer.rect(enemy.getX(), barY, barW, 5);
            shapeRenderer.setColor(enemy instanceof TrainingDummy ? Color.GREEN : Color.RED);
            shapeRenderer.rect(enemy.getX(), barY, barW * hpPct, 5);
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
            boolean rootVfx = enemy instanceof RootwardenBoss && !debugRender && rootwardenHasVfx((RootwardenBoss) enemy);
            if (rootVfx && RootwardenBoss.BRAMBLE_GRAB.equals(enemy.getStateName())) ehb = null; // digambar sebagai jerat akar
            if (enemy instanceof RootWeaver && !debugRender
                    && AssetManager.getInstance().getFrames("vfx_bramble") != null) {
                ehb = null; // jerat akar Root Weaver digambar sebagai sprite bramble di renderCharacterSprites
            }
            if (ehb != null && !ehb.isFinished()) {
                shapeRenderer.setColor(ehb.getDebugColor());
                shapeRenderer.rect(ehb.getX(), ehb.getY(), ehb.getWidth(), ehb.getHeight());
            }
            // Hitbox tambahan yang aktif bersamaan (mis. pilar boss)
            boolean pillarSprite = (enemy instanceof FallenAbbotBoss
                    && AssetManager.getInstance().getFrames("vfx_pillar") != null) || rootVfx
                    || (enemy instanceof AnvilWardenBoss && AssetManager.getInstance().getFrames("anvil_fissure") != null);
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

        // World Prompts (Interactables only, Saltblack Combat font; debug boxes only in F12 debug mode)
        batch.setProjectionMatrix(worldCamera.combined);
        batch.begin();
        BitmapFont promptFont = theme.getSmallFont();
        String interactKey = KeyBindings.getInstance().getKeyLabel(KeyBindings.Action.INTERACT);

        if (isNearSleepingCat()) {
            drawWorldPrompt(promptFont, "[" + interactKey + "] Pet the kitty",
                    catSleepX, catSleepY + 270f, MenuTheme.CONN_CHECKING);
        }

        for (Checkpoint cp : activeCheckpoints) {
            if (cp.isPlayerNearby(player.getX(), player.getY())) {
                drawWorldPrompt(promptFont, "[" + interactKey + "] Checkpoint",
                        cp.getX() + cp.getWidth() * 0.5f, cp.getY() + cp.getHeight() + 34f, MenuTheme.CONN_CHECKING);
            }
        }

        if (upgradeStation != null && upgradeStation.isPlayerNearby(player.getX(), player.getY())) {
            drawWorldPrompt(promptFont, upgradeStation.getPromptText(),
                    upgradeStation.getX() + upgradeStation.getWidth() * 0.5f,
                    upgradeStation.getY() + upgradeStation.getHeight() + 34f, MenuTheme.CONN_CHECKING);
        }

        for (WeaponStation ws : activeWeaponStations) {
            if (ws.isPlayerNearby(player.getX(), player.getY())) {
                drawWorldPrompt(promptFont, ws.getPromptText(),
                        ws.getX() + ws.getWidth() * 0.5f,
                        ws.getY() + ws.getHeight() + 34f, MenuTheme.CONN_CHECKING);
            }
        }

        if (hubTrainingDummy != null && Math.abs(player.getX() - hubTrainingDummy.getX()) < 65f
                && Math.abs(player.getY() - hubTrainingDummy.getY()) < 65f) {
            drawWorldPrompt(promptFont, "[" + interactKey + "] Practice Mode",
                    hubTrainingDummy.getX() + hubTrainingDummy.getWidth() * 0.5f,
                    hubTrainingDummy.getY() + hubTrainingDummy.getHeight() + 34f, MenuTheme.CONN_CHECKING);
        }

        for (RegionPortal portal : activePortals) {
            if (portal.isPlayerNearby(player.getX(), player.getY())) {
                drawWorldPrompt(promptFont, portal.getPromptText(),
                        portal.getX() + portal.getWidth() * 0.5f,
                        portal.getY() + portal.getHeight() + 34f,
                        portal.isLocked() ? MenuTheme.CONN_RED : MenuTheme.CONN_CHECKING);
            }
        }

        if (debugRender) {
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
        }
        batch.end();
    }

    private void drawWorldPrompt(BitmapFont promptFont, String text, float centerX, float y, Color color) {
        if (text == null || text.isEmpty()) {
            return;
        }
        hudLayout.setText(promptFont, text);
        float drawX = centerX - hudLayout.width * 0.5f;
        promptFont.setColor(0f, 0f, 0f, 0.85f);
        promptFont.draw(batch, text, drawX + 1f, y - 1f);
        promptFont.setColor(color);
        promptFont.draw(batch, text, drawX, y);
        promptFont.setColor(Color.WHITE);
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
        if (boss.isStunnedOrFrozen()) {
            // stun/stagger: diam di tempat, tanpa getaran kiri-kanan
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

    /** Menggambar sprite bertumpu di titik (bodyX, feetY) dalam sel, ditempel ke tengah-bawah hurtbox musuh. */
    private void drawAnchored(TextureRegion frame, Enemy enemy, float scale, float bodyX, float feetY, boolean faceRight) {
        float w = frame.getRegionWidth() * scale;
        float h = frame.getRegionHeight() * scale;
        float ox = bodyX * scale;
        float oy = (frame.getRegionHeight() - feetY) * scale;
        float ax = enemy.getX() + enemy.getWidth() / 2f;
        batch.draw(frame, ax - ox, enemy.getY() - oy, ox, oy, w, h, faceRight ? 1f : -1f, 1f, 0f);
    }

    private boolean movedSinceLastFrame(Enemy enemy) {
        Float prev = enemyPrevXMap.get(enemy);
        enemyPrevXMap.put(enemy, enemy.getX());
        return prev != null && Math.abs(enemy.getX() - prev) > 0.3f;
    }

    /** Forge Brute: frame serangan mengikuti fase hitbox, jadi gada menyentuh tanah tepat saat damage aktif. */
    private void drawLionSprite(ForgeBrute brute, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("lion_idle") == null) return;
        boolean moving = movedSinceLastFrame(brute);
        Hitbox hb = brute.getCurrentAttackHitbox();
        boolean attacking = brute.isSmashing() && hb != null && am.getFrames("lion_attack") != null;
        String key = attacking ? "lion_attack" : (moving && am.getAnimation("lion_walk") != null ? "lion_walk" : "lion_idle");
        float t = advanceEnemyAnim(brute, key, delta);
        TextureRegion frame;
        if (attacking) {
            TextureRegion[] atk = am.getFrames("lion_attack");
            int idx;
            if (hb.getCurrentPhase() == Hitbox.Phase.STARTUP) {
                idx = Math.min(LION_WINDUP_FRAMES - 1, (int) (hb.getPhaseProgress() * LION_WINDUP_FRAMES));
            } else {
                float after = hb.getCurrentPhase() == Hitbox.Phase.ACTIVE
                        ? hb.getPhaseProgress() * ForgeBrute.ACTIVE_TIME
                        : ForgeBrute.ACTIVE_TIME + hb.getPhaseProgress() * ForgeBrute.RECOVER_TIME;
                float p = after / (ForgeBrute.ACTIVE_TIME + ForgeBrute.RECOVER_TIME);
                int rest = atk.length - LION_WINDUP_FRAMES;
                idx = LION_WINDUP_FRAMES + Math.min(rest - 1, (int) (p * rest));
            }
            frame = atk[idx];
        } else {
            frame = am.getAnimation(key).getKeyFrame(t, true);
        }
        tintForStatus(brute);
        drawAnchored(frame, brute, LION_SCALE, LION_BODY_X, LION_FEET_Y, brute.isFacingRight());
        batch.setColor(Color.WHITE);
    }

    // ======================= SUPER_MEGA_CRAZY_KILLER_BOSS =======================

    private TextureRegion catFrame(String key, int index) {
        TextureRegion[] f = AssetManager.getInstance().getFrames(key);
        if (f == null || f.length == 0) return null;
        return f[Math.max(0, Math.min(f.length - 1, index))];
    }

    private TextureRegion catPropFrame(SuperMegaCrazyKillerBoss.PropType t) {
        switch (t) {
            case CANDLE: return catFrame("cat_candle", 0);
            case CHALICE: return catFrame("cat_chalice", 0);
            default: return catFrame("cat_bell", 0);
        }
    }

    /** Gambar region dengan titik jangkar (ax, ay; dari kiri-atas sel) di (x, y) dunia, skala & rotasi dari jangkar. */
    private void drawCatRegion(TextureRegion f, float x, float y, float ax, float ay, float scale,
                               float sx, float sy, float rot) {
        float w = f.getRegionWidth() * scale;
        float h = f.getRegionHeight() * scale;
        float ox = ax * scale;
        float oy = (f.getRegionHeight() - ay) * scale;
        batch.draw(f, x - ox, y - oy, ox, oy, w, h, sx, sy, rot);
    }

    /** Altar + benda di atasnya (lilin, cawan, lonceng). boss == null = semua benda ada (setelah pertarungan). */
    private void drawCatAltar(float cx, float gy, SuperMegaCrazyKillerBoss boss) {
        TextureRegion altar = catFrame("cat_altar", 0);
        if (altar != null) {
            batch.setColor(Color.WHITE);
            drawCatRegion(altar, cx, gy, altar.getRegionWidth() / 2f, altar.getRegionHeight(), CAT_ALTAR_SCALE, 1f, 1f, 0f);
        }
        for (SuperMegaCrazyKillerBoss.PropType t : SuperMegaCrazyKillerBoss.PropType.values()) {
            if (boss != null && !boss.isPropOnAltar(t)) continue;
            TextureRegion pr = catPropFrame(t);
            if (pr == null) continue;
            drawCatRegion(pr, cx + t.slotX, gy + SuperMegaCrazyKillerBoss.ALTAR_TOP_Y,
                    pr.getRegionWidth() / 2f, pr.getRegionHeight(), CAT_PROP_SCALE, 1f, 1f, 0f);
        }
    }

    /** Bayangan kucing di dinding / lantai. Sheet menghadap kanan. */
    private void drawCatShadow(SuperMegaCrazyKillerBoss boss, float alphaMul) {
        SuperMegaCrazyKillerBoss.ShadowAnim a = boss.getShadowAnim();
        if (a == SuperMegaCrazyKillerBoss.ShadowAnim.HIDDEN) return;
        String[] keys = { "cat_sh_idle", "cat_sh_paw", "cat_sh_tail", "cat_sh_roar" };
        TextureRegion f = catFrame(keys[a.ordinal()], boss.getShadowFrame());
        if (f == null) return;
        float[] anc = CAT_SHADOW_ANCHOR[a.ordinal()];
        boolean onFloor = boss.getShadowY() < boss.getGroundY() + 12f;
        float alpha = (onFloor ? 0.92f : 0.72f) * alphaMul;
        drawVfxAt(f, boss.getShadowX(), boss.getShadowY(), anc[0], anc[1], boss.getShadowScale(),
                !boss.isShadowFacingRight(), alpha);
    }

    private void drawCatBoss(SuperMegaCrazyKillerBoss boss, float delta) {
        if (AssetManager.getInstance().getFrames("cat_stare") == null) return;
        catFxTime += delta;
        float cx = boss.getCenterX();
        float gy = boss.getGroundY();

        drawCatShadow(boss, 1f);
        drawCatAltar(cx, gy, boss);

        // Cuteness Aura: lingkaran pink lembut di belakang kucing selama ia menatap pemain
        TextureRegion[] ring = AssetManager.getInstance().getFrames("cat_ring");
        if (ring != null && boss.isAwake() && !boss.isDistracted()) {
            float pulse = 0.5f + 0.5f * MathUtils.sin(catFxTime * 3f);
            TextureRegion r = ring[3];
            batch.setColor(1f, 0.6f, 0.8f, 0.22f + 0.12f * pulse);
            float scale = (70f + 6f * pulse) / CAT_RING_R[3];
            drawCatRegion(r, cx, boss.getSeatY() + 62f, CAT_RING_AX[3], CAT_RING_AY, scale, 1f, 1f, 0f);
            batch.setColor(Color.WHITE);
        }

        drawCatPose(boss, cx, boss.getSeatY());
    }

    private void drawCatPose(SuperMegaCrazyKillerBoss boss, float x, float y) {
        SuperMegaCrazyKillerBoss.Pose pose = boss.getPose();
        float t = boss.getCatTime();
        boolean sleepy = pose == SuperMegaCrazyKillerBoss.Pose.SLEEP || pose == SuperMegaCrazyKillerBoss.Pose.FAINT;
        float breathe = sleepy ? 0.03f * MathUtils.sin(t * 1.6f) : 0.016f * MathUtils.sin(t * 2.4f);
        float sx = 1f - breathe * 0.4f;
        float sy = 1f + breathe;
        float rot = 0f;
        float ax = CAT_ANCHOR_X, ay = CAT_ANCHOR_Y, sc = CAT_SCALE;
        TextureRegion f;
        switch (pose) {
            case SLEEP: f = catFrame("cat_sleep", 0); break;
            case YAWN: f = catFrame("cat_yawn", 0); break;
            case SWAT: f = catFrame("cat_swat", 0); break;
            case LICK: f = catFrame("cat_lick", 0); break;
            case FAINT: f = catFrame("cat_faint", 0); break;
            case BOX_PEEK: f = catFrame("cat_box", 0); break;
            case DIZZY:
                f = catFrame("cat_sleep", 0);
                rot = 7f * MathUtils.sin(t * 5f);                     // pusing: bergoyang pelan
                break;
            case BOX_CLOSED:
            case BOX_BREAK: {
                int idx = pose == SuperMegaCrazyKillerBoss.Pose.BOX_BREAK
                        ? (boss.getPoseTime() < 0.2f ? 2 : 3)
                        : (boss.getBoxHp() <= 1 ? 1 : 0);
                f = catFrame("cat_boxbreak", idx);
                ax = CAT_BOX_AX; ay = CAT_BOX_AY; sc = CAT_BOX_SCALE;
                sx = 1f; sy = 1f;
                if (pose == SuperMegaCrazyKillerBoss.Pose.BOX_CLOSED && ((int) (t / 1.3f)) % 3 == 0) {
                    rot = 3f * MathUtils.sin(t * 22f);              // kardus kadang bergoyang, ada yang bergerak di dalam
                }
                break;
            }
            default: f = catFrame("cat_stare", 0); break;
        }
        if (f == null) return;
        if (boss.isWatchingForMovement()) sc *= 1.05f;                 // mata membesar saat mengawasi

        float alpha = 1f;
        if (boss.isFainting() && boss.getFaintTime() >= SuperMegaCrazyKillerBoss.FAINT_TIME) {
            alpha = ((int) (boss.getFaintTime() / 0.08f)) % 2 == 0 ? 1f : 0.45f;   // bangun lagi: berkedip
        }
        if (boss.isFrozen() || boss.isBrainFrozen()) batch.setColor(0.72f, 0.9f, 1f, alpha);
        else batch.setColor(1f, 1f, 1f, alpha);
        drawCatRegion(f, x, y, ax, ay, sc, sx, sy, rot);
        batch.setColor(Color.WHITE);
    }

    /** Benda yang ditepis, cincin suara, titik laser, kegelapan Slow Blink, cakar, dan Zzz. */
    private void drawCatVfx(float delta) {
        SuperMegaCrazyKillerBoss boss = null;
        for (Enemy e : activeEnemies) {
            if (e instanceof SuperMegaCrazyKillerBoss && e.isAlive()) boss = (SuperMegaCrazyKillerBoss) e;
        }
        AssetManager am = AssetManager.getInstance();
        if (boss == null || am.getFrames("cat_stare") == null) return;

        for (SuperMegaCrazyKillerBoss.FlyingProp fp : boss.getFlyingProps()) {
            TextureRegion pr = catPropFrame(fp.type);
            if (pr == null) continue;
            float alpha = fp.life > 4f ? Math.max(0f, (4.5f - fp.life) / 0.5f) : 1f;
            float w = pr.getRegionWidth() * CAT_PROP_SCALE;
            float h = pr.getRegionHeight() * CAT_PROP_SCALE;
            batch.setColor(1f, 1f, 1f, alpha);
            batch.draw(pr, fp.x - w / 2f, fp.y, w / 2f, h / 2f, w, h, 1f, 1f, -fp.rot);
        }
        batch.setColor(Color.WHITE);

        TextureRegion[] ring = am.getFrames("cat_ring");
        if (ring != null) {
            for (SuperMegaCrazyKillerBoss.Ring r : boss.getRings()) {
                int idx = r.r < 45f ? 0 : r.r < 80f ? 1 : r.r < 480f ? 3 : 4;   // frame 2 (cincin tebal) dilewati
                float scale = r.r / CAT_RING_R[idx];
                float alpha = r.r < 480f ? 1f : Math.max(0f, 1f - (r.r - 480f) / 220f);
                if (r.hit) alpha *= 0.5f;                                 // cincin yang sudah lewat memudar
                drawVfxAt(ring[idx], boss.getCenterX(), boss.getRingCenterY(), CAT_RING_AX[idx], CAT_RING_AY,
                        scale, false, alpha);
            }
        }

        TextureRegion[] laser = am.getFrames("cat_laser");
        if (laser != null && boss.isLaserVisible()) {
            int idx = boss.isLaserLocked()
                    ? (((int) (catFxTime / 0.06f)) % 2 == 0 ? 2 : 0)      // terkunci: berkedip cepat
                    : ((int) (catFxTime / 0.1f)) % 4;
            drawVfxAt(laser[idx], boss.getLaserX(), boss.getLaserY() + 8f, 50f, 51f, 0.45f, false, 1f);
        }

        if (boss.getDarkness() > 0.01f) {
            if (catWhitePixel == null) {
                Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
                pm.setColor(1f, 1f, 1f, 1f);
                pm.fill();
                catWhitePixel = new Texture(pm);
                pm.dispose();
            }
            float vw = worldCamera.viewportWidth * worldCamera.zoom;
            float vh = worldCamera.viewportHeight * worldCamera.zoom;
            batch.setColor(0.02f, 0f, 0.04f, boss.getDarkness());
            batch.draw(catWhitePixel, worldCamera.position.x - vw / 2f - 40f, worldCamera.position.y - vh / 2f - 40f,
                    vw + 80f, vh + 80f);
            batch.setColor(Color.WHITE);
            drawCatShadow(boss, boss.getDarkness());                        // hanya mata & seringainya yang terlihat
        }

        TextureRegion[] claws = am.getFrames("cat_claws");
        if (claws != null) {
            for (SuperMegaCrazyKillerBoss.Claw c : boss.getClaws()) {
                int idx;
                float alpha = 1f;
                if (c.age < c.fuse) {
                    idx = ((int) (c.age / 0.15f)) % 2;                     // genangan hitam = peringatan
                    alpha = 0.6f + 0.3f * MathUtils.sin(c.age * 14f);
                } else {
                    float e = c.age - c.fuse;
                    idx = e < 0.08f ? 2 : e < 0.25f ? 3 : e < 0.42f ? 4 : 5;
                }
                drawVfxAt(claws[idx], c.x, c.y, 140f, 186f, CAT_CLAW_SCALE, false, alpha);
            }
        }

        TextureRegion[] zzz = am.getFrames("cat_zzz");
        if (zzz != null) {
            if (boss.getPose() == SuperMegaCrazyKillerBoss.Pose.SLEEP) {
                drawVfxAt(zzz[((int) (catFxTime / 0.35f)) % 4], boss.getCenterX() + 34f,
                        boss.getSeatY() + 105f, 20f, 150f, 0.6f, false, 1f);
            }
            float drowsy = boss.getDrowsy() / SuperMegaCrazyKillerBoss.DROWSY_MAX;
            if (boss.getPlayerSleepTimer() > 0f || drowsy > 0.05f) {
                float a = boss.getPlayerSleepTimer() > 0f ? 1f : Math.min(1f, drowsy);
                drawVfxAt(zzz[((int) (catFxTime / 0.3f)) % 4], player.getX() + player.getWidth() * 0.7f,
                        player.getY() + player.getHeight() + 4f, 20f, 150f, 0.42f, false, a);
            }
        }
    }

    /** Setelah kalah: kucing meringkuk tidur di altar. Dielus = wilayah selesai. */
    private void drawCatSleeping(float delta) {
        if (!catSleepActive) return;
        catSleepTime += delta;
        if (catPetted) catPetTime += delta;
        drawCatAltar(catSleepX, catSleepY, null);
        TextureRegion f = catFrame("cat_faint", 0);
        if (f != null) {
            float breathe = 0.03f * MathUtils.sin(catSleepTime * 1.4f);
            drawCatRegion(f, catSleepX, catSleepY + SuperMegaCrazyKillerBoss.SEAT_Y, CAT_ANCHOR_X, CAT_ANCHOR_Y,
                    CAT_SCALE, 1f - breathe * 0.4f, 1f + breathe, 0f);
        }
        TextureRegion[] zzz = AssetManager.getInstance().getFrames("cat_zzz");
        if (zzz != null) {
            drawVfxAt(zzz[((int) (catSleepTime / 0.4f)) % 4], catSleepX + 60f,
                    catSleepY + SuperMegaCrazyKillerBoss.SEAT_Y + 60f, 20f, 150f, 0.6f, false, 1f);
        }
        if (!catPetted) return;
        // dielus: dengkuran pink lembut + kilau cinta
        TextureRegion[] ring = AssetManager.getInstance().getFrames("cat_ring");
        if (ring != null) {
            float ph = (catPetTime % 1.4f) / 1.4f;
            batch.setColor(1f, 0.6f, 0.8f, 0.5f * (1f - ph));
            drawCatRegion(ring[3], catSleepX, catSleepY + SuperMegaCrazyKillerBoss.SEAT_Y + 30f,
                    CAT_RING_AX[3], CAT_RING_AY, (30f + 90f * ph) / CAT_RING_R[3], 1f, 1f, 0f);
        }
        TextureRegion[] glow = AssetManager.getInstance().getFrames("cat_laser");
        if (glow != null && catPetTime < 6f) {
            for (int i = 0; i < 6; i++) {
                float ph = (catPetTime * 0.6f + i / 6f) % 1f;
                float gx = catSleepX + MathUtils.sin(i * 2.1f + catPetTime * 1.5f) * 50f;
                float gy = catSleepY + SuperMegaCrazyKillerBoss.SEAT_Y + 40f + ph * 130f;
                batch.setColor(1f, 0.55f, 0.75f, (1f - ph) * Math.min(1f, (6f - catPetTime)));
                drawCatRegion(glow[2], gx, gy, 50f, 51f, 0.3f, 1f, 1f, 0f);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private boolean isPlayerAsleepByPurr() {
        for (Enemy e : activeEnemies) {
            if (e instanceof SuperMegaCrazyKillerBoss && e.isAlive()
                    && ((SuperMegaCrazyKillerBoss) e).getPlayerSleepTimer() > 0f) {
                return true;
            }
        }
        return false;
    }

    private boolean isNearSleepingCat() {
        if (!catSleepActive || catPetted) return false;
        float pcx = player.getX() + player.getWidth() / 2f;
        return Math.abs(pcx - catSleepX) < 160f && player.getY() < catSleepY + 220f;
    }

    private void petSleepingCat() {
        catPetted = true;
        catPetTime = 0f;
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.REWARD_PICKUP);
        grantRegionReward("You pet " + SuperMegaCrazyKillerBoss.DISPLAY_NAME + ". She purrs.");
        showBossBanner("SHE PURRS. THE ALTARS ARE AT PEACE.");
    }

    // ======================= ANVIL WARDEN =======================

    /** Pilih frame Anvil Warden dari state/aksi yang sedang berjalan, supaya pose selalu sinkron dengan hitbox. */
    private TextureRegion pickAnvilFrame(AnvilWardenBoss boss, float delta, float[] lean) {
        AssetManager am = AssetManager.getInstance();
        TextureRegion[] idle = am.getFrames("anvil_idle");
        TextureRegion[] walk = am.getFrames("anvil_walk");
        TextureRegion[] strike = am.getFrames("anvil_strike");
        TextureRegion[] leap = am.getFrames("anvil_leap");
        TextureRegion[] over = am.getFrames("anvil_over");
        TextureRegion[] cool = am.getFrames("anvil_cool");
        String st = boss.getStateName();
        EnemyActionStrategy action = boss.getCurrentAction();

        if (!boss.isAwake()) {
            float t = advanceEnemyAnim(boss, "anvil_idle", delta);
            return am.getAnimation("anvil_idle").getKeyFrame(t, true);
        }
        if ("Boss Intro".equals(st) || "Boss Phase Shift".equals(st)) {
            // mengaum: tungku menyala, tangan terbuka, lalu kembali memanggul palu
            float t = advanceEnemyAnim(boss, "anvil_roar", delta);
            int[] seq = { 0, 1, 2, 3, 4, 4, 5 };
            return over[seq[Math.min(seq.length - 1, (int) (t / 0.23f))]];
        }
        if (AnvilWardenBoss.STATE_OVERHEAT.equals(st)) {
            float p = boss.getStateTime() / AnvilWardenBoss.OVERHEAT_TIME;
            return over[Math.min(5, (int) (p * 6f))];
        }
        if (AnvilWardenBoss.STATE_COOLING.equals(st)) {
            float t = boss.getStateTime();
            // frame 1-2 sheet berisi asap, tidak dipakai: cukup berlutut lalu bangkit
            return t > AnvilWardenBoss.COOLING_TIME - 0.6f ? cool[3] : cool[0];
        }
        if (boss.isStunnedOrFrozen() && !boss.isFrozen()) {
            return cool[0];                                          // stagger: jatuh berlutut sebentar
        }
        if (action instanceof AnvilWardenBoss.AnvilStrikeAction) {
            AnvilWardenBoss.AnvilStrikeAction a = (AnvilWardenBoss.AnvilStrikeAction) action;
            int[] map = { 0, 1, 1, 2, 3, 4, 4 };
            int s = a.getStage();
            if (s == 6 && a.getStageProgress() > 0.55f) return strike[5];
            return strike[map[Math.min(6, s)]];
        }
        if (action instanceof AnvilWardenBoss.SlagMinesAction) {
            AnvilWardenBoss.SlagMinesAction a = (AnvilWardenBoss.SlagMinesAction) action;
            if (a.getStage() == 0) return strike[a.getStageProgress() < 0.35f ? 0 : 3];
            if (a.getStage() == 1) return strike[4];
            return strike[a.getStageProgress() < 0.5f ? 4 : 5];
        }
        if (action instanceof AnvilWardenBoss.TemperingGuardAction) {
            AnvilWardenBoss.TemperingGuardAction a = (AnvilWardenBoss.TemperingGuardAction) action;
            switch (a.getStage()) {
                case 0: return strike[a.getStageProgress() < 0.4f ? 0 : 3];
                case 1: return strike[3];                              // bertahan, palu di atas kepala
                case 2: return strike[4];
                default: return strike[a.getStageProgress() < 0.5f ? 4 : 5];
            }
        }
        if (action instanceof AnvilWardenBoss.FurnaceVacuumAction) {
            AnvilWardenBoss.FurnaceVacuumAction a = (AnvilWardenBoss.FurnaceVacuumAction) action;
            if (a.getStage() == 0) return over[Math.min(2, (int) (a.getStageProgress() * 3f))];   // tungku menghirup
            if (a.getStage() == 1) return over[4];                                                // meledak
            return over[a.getStageProgress() < 0.5f ? 3 : 5];
        }
        if (action instanceof AnvilWardenBoss.AnvilRhythmAction) {
            switch (((AnvilWardenBoss.AnvilRhythmAction) action).getBeatPart()) {
                case 0: return leap[0];
                case 1: return leap[1];
                case 2: return leap[4];
                default: return leap[5];
            }
        }
        if (boss.isWalking() && walk != null) {
            advanceEnemyAnim(boss, "anvil_walk", delta);
            return walk[boss.getWalkFrame()];
        }
        if (boss.isOverheated()) return over[5];                     // diam tapi tubuh masih menyala
        float t = advanceEnemyAnim(boss, "anvil_idle", delta);
        return am.getAnimation("anvil_idle").getKeyFrame(t, true);
    }

    private void drawAnvilSprite(AnvilWardenBoss boss, float delta) {
        if (AssetManager.getInstance().getFrames("anvil_idle") == null) return;
        float[] lean = { 0f };
        TextureRegion frame = pickAnvilFrame(boss, delta, lean);
        if (frame == null) return;

        float pulse = 0.5f + 0.5f * MathUtils.sin(anvilFxTime * 9f);
        if (boss.isFrozen()) {
            batch.setColor(Color.SKY);
        } else if (boss.isInvulnerable() && boss.isAwake()) {
            batch.setColor(1f, 0.85f + 0.15f * pulse, 0.75f + 0.2f * pulse, 1f);
        } else if (boss.getCurrentAction() instanceof AnvilWardenBoss.TemperingGuardAction
                && ((AnvilWardenBoss.TemperingGuardAction) boss.getCurrentAction()).isGuarding()) {
            batch.setColor(1f, 0.9f + 0.1f * pulse, 0.55f + 0.25f * pulse, 1f);    // bertahan: palu berkilau keemasan
        } else if (boss.isOverheated()) {
            batch.setColor(1f, 0.78f + 0.12f * pulse, 0.62f + 0.12f * pulse, 1f);   // membara
        } else if (boss.isCooling()) {
            batch.setColor(0.85f, 0.88f, 0.95f, 1f);                                   // mendingin, pucat
        } else {
            batch.setColor(Color.WHITE);
        }
        float w = frame.getRegionWidth() * ANVIL_SCALE;
        float h = frame.getRegionHeight() * ANVIL_SCALE;
        float ox = ANVIL_BODY_X * ANVIL_SCALE;
        float oy = (frame.getRegionHeight() - ANVIL_FEET_Y) * ANVIL_SCALE;
        float ax = boss.getX() + boss.getWidth() / 2f;
        boolean right = boss.isFacingRight();
        batch.draw(frame, ax - ox, boss.getY() - oy, ox, oy, w, h, right ? 1f : -1f, 1f, right ? lean[0] : -lean[0]);
        batch.setColor(Color.WHITE);
    }

    /** Gambar frame VFX dengan titik jangkar (ax, ay) di sel ditaruh di (x, y) dunia; flip opsional. */
    private void drawVfxAt(TextureRegion f, float x, float y, float ax, float ay, float scale, boolean flip, float alpha) {
        float w = f.getRegionWidth() * scale;
        float h = f.getRegionHeight() * scale;
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(f, x - ax * scale, y - (f.getRegionHeight() - ay) * scale, ax * scale,
                (f.getRegionHeight() - ay) * scale, w, h, flip ? -1f : 1f, 1f, 0f);
        batch.setColor(Color.WHITE);
    }

    /**
     * VFX Anvil Warden: guncangan layar & debu tiap langkah/hantaman, ledakan percikan, jejak api,
     * retakan lava (Seismic Fissure), tuangan lava (Molten Pour), dan uap saat mendingin.
     */
    private void drawAnvilVfx(float delta) {
        AssetManager am = AssetManager.getInstance();
        anvilFxTime += delta;
        TextureRegion[] burst = am.getFrames("anvil_burst");
        TextureRegion[] steam = am.getFrames("anvil_steam");

        if (activeBoss instanceof AnvilWardenBoss) {
            AnvilWardenBoss boss = (AnvilWardenBoss) activeBoss;
            anvilEventBuffer.clear();
            boss.drainImpactEvents(anvilEventBuffer);
            for (float[] e : anvilEventBuffer) {
                if (e[3] == 0f) {                       // langkah / rem: debu kecil + getar ringan
                    anvilDust.add(new float[] { e[0], e[1], 0f });
                    addShake(1.6f * e[2] / 0.25f, 0.18f);
                } else if (e[3] == 1f) {                // palu menghantam tanah
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_SLAM);
                    anvilImpacts.add(new float[] { e[0], e[1], 0f, 0.42f * (0.6f + 0.4f * e[2]) });
                    anvilDust.add(new float[] { e[0] - 30f, e[1], 0f });
                    anvilDust.add(new float[] { e[0] + 30f, e[1], 0f });
                    addShake(6f * e[2], 0.35f);
                } else if (e[3] == 3f) {                // Anvil Rhythm: getaran selebar lantai
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_SLAM);
                    anvilTremors.add(new float[] { e[0], e[1], 0f });
                    anvilImpacts.add(new float[] { e[0], e[1], 0f, 0.38f });
                    addShake(5f, 0.3f);
                } else {                                // overheat / Furnace Vacuum: tungku meledak
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_EXPLODE);
                    anvilImpacts.add(new float[] { e[0], e[1] + 10f, 0f, 0.7f });
                    addShake(5f, 0.4f);
                }
            }

            // Jejak api di lantai
            TextureRegion[] fire = am.getFrames("anvil_fire");
            if (fire != null) {
                for (float[] f : boss.getFirePatches()) {
                    float age = f[5] - f[3];
                    int idx = age < 0.15f ? 0 : (f[3] < 0.35f ? 3 : 1 + ((int) (age / 0.12f)) % 2);
                    float sc = f[2] / 200f;
                    drawVfxAt(fire[idx], f[0] + f[2] / 2f, f[1] - 2f, 128f, 169.5f, sc, ((int) f[0]) % 2 == 0, 1f);
                }
            }

            EnemyActionStrategy action = boss.getCurrentAction();
            TextureRegion[] chunk = am.getFrames("anvil_chunk");
            TextureRegion[] fis = am.getFrames("anvil_fissure");

            // Slag Mines: ingot tertancap, berkedip makin cepat sampai meledak
            if (chunk != null) {
                for (float[] m : boss.getMines()) {
                    if (m[1] > 0f || m[3] != 0f) continue;
                    float fuse = m[2];
                    float rate = fuse < 0.8f ? 22f : (fuse < 1.6f ? 12f : 6f);
                    float blink = 0.5f + 0.5f * MathUtils.sin(anvilFxTime * rate);
                    TextureRegion f = chunk[0];
                    float sc = 0.4f;
                    batch.setColor(1f, 0.75f + 0.25f * blink, 0.55f + 0.45f * blink, 1f);
                    batch.draw(f, m[0] - 78f * sc, boss.getGroundY() - 4f - (f.getRegionHeight() - 35f) * sc + 6f,
                            78f * sc, (f.getRegionHeight() - 35f) * sc, f.getRegionWidth() * sc, f.getRegionHeight() * sc,
                            1f, 1f, 90f);                                // tertancap tegak di lantai
                }
                batch.setColor(Color.WHITE);
            }

            // Furnace Vacuum: percikan & debu tersedot ke arah tungku
            if (action instanceof AnvilWardenBoss.FurnaceVacuumAction && steam != null
                    && ((AnvilWardenBoss.FurnaceVacuumAction) action).getStage() == 0) {
                float cx = boss.getX() + boss.getWidth() / 2f;
                float strength = 0.4f + 0.6f * ((AnvilWardenBoss.FurnaceVacuumAction) action).getStageProgress();
                for (int k = 0; k < 10; k++) {
                    float ph = (anvilFxTime * 1.6f + k / 10f) % 1f;
                    float side = k % 2 == 0 ? -1f : 1f;
                    float px = cx + side * 340f * (1f - ph);
                    float py = boss.getGroundY() + 15f + (k * 17) % 70 * (1f - ph) + 50f * ph;
                    TextureRegion f = steam[1];
                    float sc = 0.06f + 0.04f * (1f - ph);
                    batch.setColor(1f, 0.55f, 0.25f, 0.65f * strength * Math.min(1f, ph * 4f));
                    batch.draw(f, px - 128f * sc, py - 100f * sc, f.getRegionWidth() * sc, f.getRegionHeight() * sc);
                }
                batch.setColor(Color.WHITE);
            }

            // Anvil Rhythm: lantai retak & menyala sebagai peringatan sebelum tiap hentakan
            if (action instanceof AnvilWardenBoss.AnvilRhythmAction && fis != null) {
                AnvilWardenBoss.AnvilRhythmAction r = (AnvilWardenBoss.AnvilRhythmAction) action;
                int part = r.getBeatPart();
                if (part == 0 || part == 1) {
                    float cx = boss.getX() + boss.getWidth() / 2f;
                    int idx = part == 0 && r.getStageProgress() < 0.5f ? 0 : 1;
                    float alpha = part == 1 ? 1f : 0.55f + 0.45f * r.getStageProgress();
                    for (float dx = 60f; dx <= AnvilWardenBoss.AnvilRhythmAction.TREMOR_RANGE; dx += 85f) {
                        drawVfxAt(fis[idx], cx - dx, boss.getGroundY(), 105f, 172f, 0.3f, false, alpha);
                        drawVfxAt(fis[idx], cx + dx, boss.getGroundY(), 105f, 172f, 0.3f, true, alpha);
                    }
                }
            }
        }

        // Kilatan getaran Anvil Rhythm menyapu lantai
        TextureRegion[] fisF = am.getFrames("anvil_fissure");
        for (int i = anvilTremors.size() - 1; i >= 0; i--) {
            float[] tr = anvilTremors.get(i);
            tr[2] += delta;
            if (fisF == null || tr[2] > 0.24f) { anvilTremors.remove(i); continue; }
            int idx = tr[2] < 0.12f ? 2 : 3;
            for (float dx = 60f; dx <= AnvilWardenBoss.AnvilRhythmAction.TREMOR_RANGE; dx += 85f) {
                // menjalar dari tengah ke luar
                if (dx > 60f + tr[2] * 2400f) break;
                drawVfxAt(fisF[idx], tr[0] - dx, tr[1], 105f, 172f, 0.3f, false, 1f);
                drawVfxAt(fisF[idx], tr[0] + dx, tr[1], 105f, 172f, 0.3f, true, 1f);
            }
        }

        // Ledakan percikan (hantaman palu, bongkah besi jatuh, overheat)
        for (int i = anvilImpacts.size() - 1; i >= 0; i--) {
            float[] fx = anvilImpacts.get(i);
            fx[2] += delta;
            int idx = (int) (fx[2] / 0.08f);
            if (burst == null || idx >= burst.length) { anvilImpacts.remove(i); continue; }
            drawVfxAt(burst[idx], fx[0], fx[1], 128f, 149f, fx[3], false, 1f);
        }
        // Debu langkah: kepulan kecil kecoklatan dari sheet uap
        for (int i = anvilDust.size() - 1; i >= 0; i--) {
            float[] d = anvilDust.get(i);
            d[2] += delta;
            int idx = (int) (d[2] / 0.1f);
            if (steam == null || idx >= steam.length) { anvilDust.remove(i); continue; }
            TextureRegion f = steam[idx];
            float sc = 0.13f;
            batch.setColor(0.62f, 0.52f, 0.42f, 0.75f * (1f - d[2] / 0.4f));
            batch.draw(f, d[0] - 128f * sc, d[1] - (f.getRegionHeight() - 207f) * sc, f.getRegionWidth() * sc,
                    f.getRegionHeight() * sc);
        }
        batch.setColor(Color.WHITE);
    }

    private void addShake(float strength, float time) {
        if (strength >= shakeStrength * Math.max(0f, shakeTime) / 0.35f) {
            shakeStrength = strength;
            shakeTime = time;
        }
    }

    /** Mayat Anvil Warden: palu patah -> berlutut -> tungku padam -> roboh; lalu Forge Core muncul. */
    private void drawAnvilCorpse(float delta) {
        if (!anvilCorpseActive) return;
        TextureRegion[] f = AssetManager.getInstance().getFrames("anvil_death");
        if (f == null) { anvilCorpseActive = false; return; }
        anvilCorpseTime += delta;
        int idx = 0;
        float acc = 0f;
        while (idx < ANVIL_DEATH_TIMES.length && anvilCorpseTime >= acc + ANVIL_DEATH_TIMES[idx]) {
            acc += ANVIL_DEATH_TIMES[idx];
            idx++;
        }
        float dir = anvilCorpseFacingRight ? 1f : -1f;
        if (idx == 4 && anvilCorpseTime - acc < delta * 1.5f) addShake(4f, 0.3f);   // badan menghantam tanah
        if (idx >= ANVIL_DEATH_TIMES.length && anvilCorePending) {
            anvilCorePending = false;
            // posisi kristal di frame terakhir sheet (relatif tengah badan & tanah)
            spawnForgeCore(anvilCorpseCenterX - 10.5f * dir, anvilCorpseY + 71f - RewardOrbPickup.SIZE / 2f, anvilCorpseY);
        }
        TextureRegion frame = f[Math.min(5, idx)];
        float w = frame.getRegionWidth() * ANVIL_SCALE;
        float h = frame.getRegionHeight() * ANVIL_SCALE;
        float ox = ANVIL_BODY_X * ANVIL_SCALE;
        float oy = (frame.getRegionHeight() - ANVIL_FEET_Y) * ANVIL_SCALE;
        batch.setColor(Color.WHITE);
        batch.draw(frame, anvilCorpseCenterX - ox, anvilCorpseY - oy, ox, oy, w, h, dir, 1f, 0f);
    }

    /** Forge Core muncul sebagai hadiah; Seismic Slam baru terbuka setelah diambil pemain. */
    private void spawnForgeCore(float centerX, float startY, float groundY) {
        rewardOrb = new RewardOrbPickup("Forge Core", centerX, startY, groundY);
        rewardOrb.setListener(new RewardOrbPickup.ClaimListener() {
            @Override
            public void onClaimed(RewardOrbPickup orb) {
                grantRegionReward("You claimed the Forge Core!");
            }
        });
    }

    /**
     * Rootwarden: sheet idle + walk. Keadaan lain sementara ditandai lewat kode:
     *  - berjalan        : root_walk
     *  - ancang-ancang   : kedip merah
     *  - tertanam        : hijau gelap, napas melambat
     *  - rentan (tercabut): kedip oranye
     *  - intro / ganti fase (kebal): kedip abu-abu
     */
    private void drawRootwardenSprite(RootwardenBoss boss, float delta) {
        AssetManager am = AssetManager.getInstance();
        Animation<TextureRegion> idle = am.getAnimation("root_idle");
        if (idle == null) return;
        boolean moving = movedSinceLastFrame(boss);
        boolean rooted = boss.isRootedOrRooting();
        String state = boss.getStateName();
        EnemyActionStrategy action = boss.getCurrentAction();
        Hitbox hb = boss.getCurrentAttackHitbox();
        TextureRegion[] take = am.getFrames("root_take");
        String rootKey = null;
        if (take != null && take.length >= 7) {
            if (RootwardenBoss.STATE_TAKING_ROOT.equals(state)) rootKey = "root_take";
            else if (boss.isRooted()) rootKey = "root_rooted";
            else if (boss.isVulnerable()) rootKey = "root_uproot";
        }
        TextureRegion lash = null;
        if (rootKey == null) {
            lash = pickRootFrostFrame(am, state, action);
            if (lash == null) lash = pickRootSlamFrame(am, state, action, hb);
            if (lash == null) lash = pickRootLashFrame(am, state, action, hb);
        }

        Animation<TextureRegion> walk = am.getAnimation("root_walk");
        boolean walking = rootKey == null && lash == null && moving && !rooted && walk != null;
        String key = rootKey != null ? rootKey : (lash != null ? "root_lash" : (walking ? "root_walk" : "root_idle"));
        float t = advanceEnemyAnim(boss, key, delta);
        TextureRegion frame;
        boolean stagger = false;
        boolean fromTake = false;   // sheet Take Root memakai titik badan berbeda (kolom 160)
        if ("root_take".equals(key)) {
            fromTake = true;
            // berlutut lalu akar menembus tanah, selama state Taking Root
            frame = take[Math.min(6, (int) (t / RootwardenBoss.TAKE_ROOT_TIME * 7f))];
        } else if ("root_rooted".equals(key)) {
            fromTake = true;
            frame = take[6];                                    // tetap tertanam
        } else if ("root_uproot".equals(key)) {
            // akar tercabut cepat (Take Root dibalik) -> berlutut pusing -> 0,25 dtk terakhir berdiri lagi (idle)
            TextureRegion[] stag = am.getFrames("root_stagger");
            if (t < 0.49f || stag == null) {
                fromTake = true;
                frame = take[Math.max(0, 6 - (int) (t / 0.07f))];
            } else if (boss.getVulnerableTimeLeft() > 0.25f) {
                frame = stag[0];
                stagger = true;
            } else {
                frame = idle.getKeyFrame(0f);
                rootKey = null;
            }
        } else {
            frame = lash != null ? lash : (walking ? walk : idle).getKeyFrame(t, true);
        }

        float pulse = 0.5f + 0.5f * MathUtils.sin(t * 14f);
        if (boss.isFrozen()) {
            batch.setColor(Color.SKY);
        } else if (boss.isVulnerable()) {
            batch.setColor(1f, 0.6f + 0.25f * pulse, 0.35f + 0.25f * pulse, 1f);
        } else if (rooted) {
            batch.setColor(0.65f, 0.9f, 0.65f, 1f);
        } else if (boss.isInvulnerable()) {
            float g = 0.7f + 0.3f * pulse;
            batch.setColor(g, g, g, 1f);
        } else if (boss.isStunnedOrFrozen()) {
            batch.setColor(Color.YELLOW);
        } else if (boss.isTelegraphingAttack()) {
            batch.setColor(1f, 0.55f + 0.45f * pulse, 0.55f + 0.45f * pulse, 1f);
        } else {
            batch.setColor(Color.WHITE);
        }

        // Langkah berat: badan naik-turun dua kali per siklus langkah
        // Ayunan badan hanya dipakai bila sheet walk tidak ada
        float bob = (moving && !rooted && !walking && lash == null && rootKey == null) ? Math.abs(MathUtils.sin(t * 6f)) * 4f : 0f;
        float w = frame.getRegionWidth() * ROOT_SCALE;
        float h = frame.getRegionHeight() * ROOT_SCALE;
        float ox = (fromTake ? ROOT_TAKE_BODY_X : ROOT_BODY_X) * ROOT_SCALE;
        float oy = (frame.getRegionHeight() - ROOT_FEET_Y) * ROOT_SCALE;
        float ax = boss.getX() + boss.getWidth() / 2f;
        // Saat pusing: napas berat yang lambat (badan sedikit turun-naik & mengembang), plus
        // sesekali kepala "tersentak" kecil seperti mencoba sadar. Tidak bergoyang ke samping.
        float scaleY = 1f;
        if (stagger) {
            float breath = 0.5f + 0.5f * MathUtils.sin(t * 2.4f);       // ~2,6 dtk per tarikan napas
            bob -= breath * 1.5f;
            scaleY = 1f - 0.02f * breath;
            float jolt = (t % 1.7f) < 0.12f ? 1f : 0f;                    // sentakan singkat tiap 1,7 dtk
            bob += jolt * 1.5f;
        }
        batch.draw(frame, ax - ox, boss.getY() - oy + bob, ox, oy, w, h,
                boss.isFacingRight() ? 1f : -1f, scaleY, 0f);
        batch.setColor(Color.WHITE);
    }

    /**
     * Frost Cast dipakai oleh Frost Shot, Frost Bloom, dan Glacial Cataclysm.
     * Selama ancang-ancang Frost Heart makin terang (frame 0-5), ledakan es (frame 6) tepat saat bola es
     * ditembakkan / tanah membeku / bola es mulai jatuh, lalu serpihan (7) dan kembali berdiri (8-9).
     */
    private TextureRegion pickRootFrostFrame(AssetManager am, String state, EnemyActionStrategy action) {
        TextureRegion[] f = am.getFrames("root_frost");
        if (f == null || f.length < 10) return null;
        float elapsed, windup, after;
        if (RootwardenBoss.FROST_SHOT.equals(state) && action instanceof ProjectileAction) {
            ProjectileAction a = (ProjectileAction) action;
            if (!a.hasFired()) return f[Math.min(5, (int) (a.getPhaseProgress() * 6f))];
            float p = a.getPhaseProgress();
            return f[p < 0.3f ? 6 : (p < 0.6f ? 7 : (p < 0.8f ? 8 : 9))];
        } else if (RootwardenBoss.FROST_BLOOM.equals(state) && action instanceof RootwardenBoss.FrostBloomAction) {
            elapsed = ((RootwardenBoss.FrostBloomAction) action).getElapsed();
            windup = RootwardenBoss.FrostBloomAction.WINDUP;
        } else if (RootwardenBoss.GLACIAL_CATACLYSM.equals(state) && action instanceof ZoneBarrageAction) {
            ZoneBarrageAction a = (ZoneBarrageAction) action;
            elapsed = a.getElapsed();
            windup = a.getWindup();
        } else {
            return null;
        }
        if (elapsed < windup) return f[Math.min(5, (int) (elapsed / Math.max(0.01f, windup) * 6f))];
        after = elapsed - windup;
        return f[after < 0.12f ? 6 : (after < 0.24f ? 7 : (after < 0.36f ? 8 : 9))];
    }

    /**
     * Ground Slam dipakai oleh: sabetan ke-3 Root Lash, Thorn Line, dan Falling Canopy.
     * Ancang-ancang (angkat kepalan) mengikuti STARTUP / waktu windup, benturan tepat saat damage
     * atau duri pertama muncul, lalu kepalan ditahan di tanah selama duri/ranting masih bermunculan.
     */
    private TextureRegion pickRootSlamFrame(AssetManager am, String state, EnemyActionStrategy action, Hitbox hb) {
        TextureRegion[] f = am.getFrames("root_slam");
        if (f == null || f.length < 12) return null;
        if (RootwardenBoss.ROOT_LASH.equals(state)) {
            if (!(action instanceof ComboAction) || ((ComboAction) action).getStepIndex() < 2 || hb == null) return null;
            float p = hb.getPhaseProgress();
            switch (hb.getCurrentPhase()) {
                case STARTUP:
                    return f[rootSlamWindupIndex(p)];
                case ACTIVE:
                    return f[p < 0.5f ? 5 : 6];
                default:
                    return f[7 + Math.min(4, (int) (p * 5))];
            }
        }
        float elapsed, windup, span;
        if (RootwardenBoss.THORN_LINE.equals(state) && action instanceof RootWaveAction) {
            RootWaveAction a = (RootWaveAction) action;
            elapsed = a.getElapsed(); windup = a.getWindup(); span = a.getSpawnSpan();
        } else if (RootwardenBoss.FALLING_CANOPY.equals(state) && action instanceof ZoneBarrageAction) {
            ZoneBarrageAction a = (ZoneBarrageAction) action;
            elapsed = a.getElapsed(); windup = a.getWindup(); span = a.getSpawnSpan();
        } else {
            return null;
        }
        if (elapsed < windup) return f[rootSlamWindupIndex(elapsed / Math.max(0.01f, windup))];
        float t = elapsed - windup;
        if (t < 0.08f) return f[5];
        t -= 0.08f;
        float hold = Math.max(0.36f, span);              // kepalan tetap di tanah selama duri muncul
        if (t < hold) return f[6 + Math.min(2, (int) (t / 0.12f))];
        return f[9 + Math.min(2, (int) ((t - hold) / 0.12f))];
    }

    /** 0..80% ancang-ancang: angkat kepalan (frame 0-3), 20% terakhir: menghantam turun (frame 4). */
    private static int rootSlamWindupIndex(float p) {
        return p < 0.8f ? Math.min(3, (int) (p / 0.8f * 4f)) : 4;
    }

    /**
     * Root Lash: sabetan ke-1 dan ke-3 memakai ayunan A (frame 0-5), sabetan ke-2 ayunan B (6-11).
     * Ancang-ancang = STARTUP, sabetan = ACTIVE, pulih = RECOVERY, jadi efek sabetan muncul tepat saat damage aktif.
     * Ke-3 (hantaman) sementara memakai ayunan A sampai sheet Ground Slam ada.
     */
    private TextureRegion pickRootLashFrame(AssetManager am, String state, EnemyActionStrategy action, Hitbox hb) {
        TextureRegion[] f = am.getFrames("root_lash");
        if (f == null || f.length < 12 || !RootwardenBoss.ROOT_LASH.equals(state)) return null;
        if (!(action instanceof ComboAction) || hb == null) return null;
        int step = ((ComboAction) action).getStepIndex();
        if (step >= 2 && am.getFrames("root_slam") != null) return null;   // sabetan ke-3 = Ground Slam
        int base = step == 1 ? 6 : 0;
        float p = hb.getPhaseProgress();
        int idx;
        switch (hb.getCurrentPhase()) {
            case STARTUP:
                idx = base == 0 ? Math.min(2, (int) (p * 3)) : 6 + Math.min(1, (int) (p * 2));
                break;
            case ACTIVE:
                idx = base + (base == 0 ? 3 : 2) + Math.min(1, (int) (p * 2));
                break;
            default:
                idx = base == 0 ? 5 : 10 + Math.min(1, (int) (p * 2));
                break;
        }
        return f[idx];
    }

    /** Slag Hurler: ancang-ancang (frame 0-1), muntah lava (2-3), bangkit (4). */
    private void drawSlagSprite(SlagHurler slag, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("slag_idle") == null) return;
        boolean moving = movedSinceLastFrame(slag);
        boolean attacking = slag.isHurling() && am.getFrames("slag_attack") != null;
        String key = attacking ? "slag_attack" : (moving && am.getAnimation("slag_walk") != null ? "slag_walk" : "slag_idle");
        float t = advanceEnemyAnim(slag, key, delta);
        TextureRegion frame;
        if (attacking) {
            float p = slag.getAttackProgress();
            int idx = !slag.hasFired() ? (p < 0.5f ? 0 : 1) : (p < 0.35f ? 2 : (p < 0.7f ? 3 : 4));
            frame = am.getFrames("slag_attack")[idx];
        } else {
            frame = am.getAnimation(key).getKeyFrame(t, true);
        }
        tintForStatus(slag);
        drawAnchored(frame, slag, SLAG_SCALE, SLAG_BODY_X, SLAG_FEET_Y, slag.isFacingRight());
        batch.setColor(Color.WHITE);
    }

    /** Shield Bulwark: frame serangan mengikuti fase hitbox; stance pecah (stun) memakai pose perisai terbuka. */
    private void drawBulwarkSprite(ShieldBulwark bulwark, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("bulwark_idle") == null) return;
        boolean moving = movedSinceLastFrame(bulwark);
        boolean hasAttackAnim = am.getAnimation("bulwark_attack") != null;
        boolean attacking = hasAttackAnim
                && (bulwark.isWindingUp() || bulwark.isBashing() || bulwark.isRecovering());
        boolean staggered = hasAttackAnim && bulwark.isStunnedOrFrozen() && !bulwark.isFrozen();

        String key = "bulwark_idle";
        if (attacking || staggered) {
            key = "bulwark_attack";
        } else if (moving && am.getAnimation("bulwark_walk") != null) {
            key = "bulwark_walk";
        }

        float t = advanceEnemyAnim(bulwark, key, delta);
        Animation<TextureRegion> anim = am.getAnimation(key);
        TextureRegion frame;
        if (attacking || staggered) {
            int idx;
            if (staggered) {
                idx = 3;
            } else if (bulwark.isWindingUp()) {
                float p = bulwark.getWindupProgress();
                idx = p < 0.15f ? 0 : (p < 0.30f ? 1 : (p < 0.50f ? 2 : (p < 0.75f ? 3 : 4)));
            } else if (bulwark.isBashing()) {
                float p = bulwark.getBashProgress();
                idx = p < 0.34f ? 5 : (p < 0.67f ? 6 : 7);
            } else {
                float p = bulwark.getRecoverProgress();
                idx = p < 0.25f ? 8 : (p < 0.50f ? 9 : (p < 0.75f ? 10 : 11));
            }
            frame = anim.getKeyFrames()[idx];
        } else {
            frame = anim.getKeyFrame(t, true);
        }
        tintForStatus(bulwark);
        drawAnchored(frame, bulwark, BULWARK_SCALE, BULWARK_BODY_X, BULWARK_FEET_Y, bulwark.isFacingRight());
        batch.setColor(Color.WHITE);
    }

    /** Nature Wizard (Pyromancer): melayang di udara; frame cast mengikuti progres charge/recover orb. */
    private void drawWizardSprite(Pyromancer wiz, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("wiz_idle") == null) return;
        boolean moving = movedSinceLastFrame(wiz);
        boolean casting = wiz.isCasting() && am.getAnimation("wiz_cast") != null;

        String key = "wiz_idle";
        if (casting) {
            key = "wiz_cast";
        } else if (moving && am.getAnimation("wiz_fly") != null) {
            key = "wiz_fly";
        }

        float t = advanceEnemyAnim(wiz, key, delta);
        Animation<TextureRegion> anim = am.getAnimation(key);
        TextureRegion frame;
        if (casting) {
            int idx;
            if (wiz.isCharging()) {
                idx = Math.min((int) (wiz.getChargeProgress() * 4f), 3);
            } else {
                idx = wiz.getRecoverProgress() < 0.5f ? 4 : 5;
            }
            frame = anim.getKeyFrames()[idx];
        } else {
            frame = anim.getKeyFrame(t, true);
        }

        tintForStatus(wiz);
        float w = frame.getRegionWidth() * WIZ_SCALE;
        float h = frame.getRegionHeight() * WIZ_SCALE;
        float ox = WIZ_BODY_CX * WIZ_SCALE;
        float oy = (frame.getRegionHeight() - WIZ_BODY_CY) * WIZ_SCALE;
        float cx = wiz.getX() + wiz.getWidth() / 2f;
        float cy = wiz.getY() + wiz.getHeight() / 2f;
        batch.draw(frame, cx - ox, cy - oy, ox, oy, w, h, wiz.isFacingRight() ? 1f : -1f, 1f, 0f);
        batch.setColor(Color.WHITE);
    }

    /** Spore Summoner (4 frame snappy): gather -> angkat tongkat -> hentak & panggil minion -> pulih. */
    private void drawSporeSummonerSprite(SporeSummoner summoner, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("spore_idle") == null) return;
        boolean moving = movedSinceLastFrame(summoner);
        boolean summoning = summoner.isSummoning() && am.getFrames("spore_summon") != null;

        String key = summoning ? "spore_summon"
                : (moving && am.getAnimation("spore_walk") != null ? "spore_walk" : "spore_idle");
        float t = advanceEnemyAnim(summoner, key, delta);
        TextureRegion frame;
        if (summoning) {
            TextureRegion[] f = am.getFrames("spore_summon");
            float p = summoner.getSummonProgress();
            int idx;
            if (!summoner.hasSummonedThisCast()) {
                idx = p < 0.30f ? 0 : 1;
            } else {
                idx = p < 0.85f ? 2 : 3;
            }
            frame = f[Math.min(idx, f.length - 1)];
        } else {
            frame = am.getAnimation(key).getKeyFrame(t, true);
        }
        tintForStatus(summoner);
        drawAnchored(frame, summoner, SPORE_SCALE, SPORE_BODY_X, SPORE_FEET_Y, summoner.isFacingRight());
        batch.setColor(Color.WHITE);
    }

    /** Spore Minion (4 frame snappy): lompat pendek saat mengejar, mengembang lalu meledak saat detonate. */
    private void drawSporeMinionSprite(SporeMinion minion, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("minion_idle") == null) return;
        boolean moving = movedSinceLastFrame(minion);
        boolean detonating = minion.isDetonating() && am.getFrames("minion_attack") != null;

        String key = detonating ? "minion_attack"
                : (moving && am.getAnimation("minion_walk") != null ? "minion_walk" : "minion_idle");
        float t = advanceEnemyAnim(minion, key, delta);
        TextureRegion frame;
        if (detonating) {
            TextureRegion[] f = am.getFrames("minion_attack");
            float p = minion.getDetonateProgress();
            int idx = p < 0.28f ? 0 : (p < 0.62f ? 1 : (p < 0.88f ? 2 : 3));
            frame = f[Math.min(idx, f.length - 1)];
        } else {
            frame = am.getAnimation(key).getKeyFrame(t, true);
        }
        tintForStatus(minion);
        drawAnchored(frame, minion, MINION_SCALE, MINION_BODY_X, MINION_FEET_Y, minion.isFacingRight());
        batch.setColor(Color.WHITE);
    }

    /** Root Weaver (4 frame snappy): pose cast mengikuti fase jerat akar (STARTUP/ACTIVE/RECOVERY) + VFX bramble. */
    private void drawRootWeaverSprite(RootWeaver weaver, float delta) {
        AssetManager am = AssetManager.getInstance();
        if (am.getAnimation("rootweaver_idle") == null) return;
        boolean moving = movedSinceLastFrame(weaver);
        boolean channeling = weaver.isChanneling() && am.getFrames("rootweaver_channel") != null;

        String key = channeling ? "rootweaver_channel"
                : (moving && am.getAnimation("rootweaver_walk") != null ? "rootweaver_walk" : "rootweaver_idle");
        float t = advanceEnemyAnim(weaver, key, delta);
        TextureRegion frame;
        Hitbox snare = weaver.getCurrentAttackHitbox();
        if (channeling) {
            TextureRegion[] f = am.getFrames("rootweaver_channel");
            int idx;
            if (snare != null && !snare.isFinished()) {
                switch (snare.getCurrentPhase()) {
                    case STARTUP:
                        idx = snare.getPhaseProgress() < 0.55f ? 0 : 1;
                        break;
                    case ACTIVE:
                        idx = 2;
                        break;
                    default:
                        idx = 3;
                        break;
                }
            } else {
                idx = Math.min(f.length - 1, (int) (t / 0.20f));
            }
            frame = f[Math.min(idx, f.length - 1)];
        } else {
            frame = am.getAnimation(key).getKeyFrame(t, true);
        }
        tintForStatus(weaver);
        drawAnchored(frame, weaver, WEAVER_SCALE, WEAVER_BODY_X, WEAVER_FEET_Y, weaver.isFacingRight());
        batch.setColor(Color.WHITE);

        // Gambar VFX akar menjerat di tanah target (pakai vfx_bramble yang sama dengan Rootwarden)
        TextureRegion[] br = am.getFrames("vfx_bramble");
        if (br != null && snare != null && !snare.isFinished()) {
            float p = snare.getPhaseProgress();
            int bIdx;
            switch (snare.getCurrentPhase()) {
                case STARTUP: bIdx = p < 0.5f ? 0 : 1; break;
                case ACTIVE:  bIdx = p < 0.45f ? 2 : 3; break;
                default:      bIdx = p < 0.45f ? 4 : (p < 0.75f ? 6 : 7); break;
            }
            drawVfxAnchored(br[Math.min(bIdx, br.length - 1)],
                    snare.getX() + snare.getWidth() / 2f, snare.getY(), 38f, 138.6f, 0.55f);
        }
    }

    /** Training Dummy di Main Hub (pasif vs agresif). */
    private void drawTrainingDummySprite(TrainingDummy dummy) {
        Texture tex = dummy.isAggressiveMode()
                ? (trainingDummyAggressiveTexture != null ? trainingDummyAggressiveTexture : trainingDummyPassiveTexture)
                : trainingDummyPassiveTexture;
        if (tex == null) return;
        if (dummy.isTelegraphingAttack()) {
            batch.setColor(1f, 0.72f, 0.65f, 1f);
        } else {
            tintForStatus(dummy);
        }
        float drawW = tex.getWidth();
        float drawH = tex.getHeight();
        float drawX = dummy.getX() + (dummy.getWidth() - drawW) * 0.5f;
        batch.draw(tex, drawX, dummy.getY(), drawW, drawH);
        batch.setColor(Color.WHITE);
    }

    /** Ledakan bola lava (8 frame x 0.06 dtk). */
    private void drawSlagImpacts(float delta) {
        TextureRegion[] frames = AssetManager.getInstance().getFrames("slag_impact");
        for (int i = slagImpacts.size() - 1; i >= 0; i--) {
            float[] fx = slagImpacts.get(i);
            fx[2] += delta;
            int idx = (int) (fx[2] / 0.06f);
            if (frames == null || idx >= frames.length) {
                slagImpacts.remove(i);
                continue;
            }
            float w = frames[idx].getRegionWidth() * 0.9f;
            float h = frames[idx].getRegionHeight() * 0.9f;
            batch.draw(frames[idx], fx[0] - w / 2f, fx[1] - h / 2f, w, h);
        }
    }

    /** Pilar api (frame dari fase hitbox pilar) dan ledakan pendaratan. */
    private void drawBossVfx(float delta) {
        AssetManager am = AssetManager.getInstance();
        TextureRegion[] pillar = am.getFrames("vfx_pillar");
        if (pillar != null) {
            for (Enemy enemy : activeEnemies) {
                if (!(enemy instanceof FallenAbbotBoss)) continue; // sprite pilar api hanya milik Fallen Abbot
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

    /** True bila sheet VFX serangan Rootwarden sudah ada (kotak hitbox tidak perlu digambar). */
    private boolean rootwardenHasVfx(RootwardenBoss boss) {
        AssetManager am = AssetManager.getInstance();
        String st = boss.getStateName();
        if (RootwardenBoss.THORN_LINE.equals(st) || RootwardenBoss.STATE_ROOTED.equals(st)) return am.getFrames("vfx_thorn") != null;
        if (RootwardenBoss.FALLING_CANOPY.equals(st)) return am.getFrames("vfx_log") != null;
        if (RootwardenBoss.GLACIAL_CATACLYSM.equals(st)) return am.getFrames("vfx_cata") != null;
        if (RootwardenBoss.BRAMBLE_GRAB.equals(st)) return am.getFrames("vfx_bramble") != null;
        return false;
    }

    /** Pilih frame dari fase hitbox: peringatan (STARTUP) -> serangan (ACTIVE) -> hilang (RECOVERY). */
    private static int vfxPhaseFrame(Hitbox hb, int startupFrames, int activeFrom, int activeFrames, int recoverFrom, int recoverFrames) {
        float p = hb.getPhaseProgress();
        switch (hb.getCurrentPhase()) {
            case STARTUP: return Math.min(startupFrames - 1, (int) (p * startupFrames));
            case ACTIVE:  return activeFrom + Math.min(activeFrames - 1, (int) (p * activeFrames));
            default:      return recoverFrom + Math.min(recoverFrames - 1, (int) (p * recoverFrames));
        }
    }

    /** Gambar satu frame VFX dengan titik jangkar (ax, ay) di sel, ditaruh di (x, y) dunia. */
    private void drawVfxAnchored(TextureRegion f, float x, float y, float ax, float ay, float scale) {
        float w = f.getRegionWidth() * scale;
        float h = f.getRegionHeight() * scale;
        batch.draw(f, x - ax * scale, y - (f.getRegionHeight() - ay) * scale, w, h);
    }

    /**
     * VFX serangan Rootwarden: duri akar (Thorn Line & saat tertanam), ranting jatuh (Falling Canopy),
     * bola es raksasa (Glacial Cataclysm), jerat akar (Bramble Grab), petak es, dan Root Node yang hancur.
     * Frame selalu dipilih dari fase hitbox, jadi gambar = kapan damage benar-benar terjadi.
     */
    private void drawRootwardenVfx(float delta) {
        AssetManager am = AssetManager.getInstance();
        batch.setColor(Color.WHITE);
        if (activeBoss instanceof RootwardenBoss) {
            RootwardenBoss boss = (RootwardenBoss) activeBoss;
            String st = boss.getStateName();

            // Petak es: menyebar -> berkilau -> retak -> mencair
            TextureRegion[] ff = am.getFrames("vfx_frostfield");
            if (ff != null) {
                for (float[] f : boss.getFrostFields()) {
                    float left = f[4];
                    float age = RootwardenBoss.FROST_FIELD_TIME - left;
                    int idx = age < 0.12f ? 0 : age < 0.25f ? 1 : left < 0.25f ? 5 : left < 0.6f ? 4
                            : (((int) (age / 0.4f)) % 2 == 0 ? 2 : 3);
                    float scale = f[2] / 180f;
                    drawVfxAnchored(ff[idx], f[0] + f[2] / 2f, f[1], 90f, 121f, scale);
                }
            }

            TextureRegion[] thorn = am.getFrames("vfx_thorn");
            TextureRegion[] log = am.getFrames("vfx_log");
            TextureRegion[] cata = am.getFrames("vfx_cata");
            boolean spikes = RootwardenBoss.THORN_LINE.equals(st) || RootwardenBoss.STATE_ROOTED.equals(st);
            for (Hitbox hb : boss.getExtraAttackHitboxes()) {
                if (hb.isFinished()) continue;
                float cx = hb.getX() + hb.getWidth() / 2f;
                if (spikes && thorn != null) {
                    // retak tanah = peringatan, duri menembus = damage, duri hancur = selesai
                    int idx = vfxPhaseFrame(hb, 2, 2, 4, 6, 2);
                    drawVfxAnchored(thorn[idx], cx, hb.getY(), 66f, 156f, hb.getHeight() * 1.15f / 150f);
                } else if (RootwardenBoss.FALLING_CANOPY.equals(st) && log != null) {
                    drawFallingLog(hb, log, cx);
                } else if (RootwardenBoss.GLACIAL_CATACLYSM.equals(st) && cata != null) {
                    // lingkaran es = peringatan, bola es pecah = damage, kabut = selesai
                    int idx = vfxPhaseFrame(hb, 5, 5, 1, 6, 2);
                    drawVfxAnchored(cata[idx], cx, hb.getY(), 82.5f, 487f, 0.55f);
                }
            }

            // Jerat akar di kaki pemain
            TextureRegion[] br = am.getFrames("vfx_bramble");
            Hitbox snare = boss.getCurrentAttackHitbox();
            if (br != null && snare != null && !snare.isFinished() && RootwardenBoss.BRAMBLE_GRAB.equals(st)) {
                float p = snare.getPhaseProgress();
                int idx;
                switch (snare.getCurrentPhase()) {
                    case STARTUP: idx = p < 0.5f ? 0 : 1; break;          // lingkaran hijau = peringatan
                    case ACTIVE:  idx = p < 0.4f ? 2 : 3; break;          // akar menyembur & melilit
                    default:      idx = p < 0.45f ? 4 : (p < 0.75f ? 6 : 7); break; // terlilit -> layu
                }
                drawVfxAnchored(br[idx], snare.getX() + snare.getWidth() / 2f, snare.getY(), 38f, 138.6f, 0.65f);
            }
        }

        // Root Node yang hancur
        TextureRegion[] node = am.getFrames("vfx_rootnode");
        for (int i = rootNodeBursts.size() - 1; i >= 0; i--) {
            float[] b = rootNodeBursts.get(i);
            b[2] += delta;
            int idx = 4 + (int) (b[2] / 0.1f);
            if (node == null || idx > 7) {
                rootNodeBursts.remove(i);
                continue;
            }
            drawVfxAnchored(node[idx], b[0], b[1], 39f, 101f, 0.5f);
        }
    }

    /**
     * Falling Canopy: bayangan di tanah membesar (peringatan), lalu batang kayu jatuh dari atas layar
     * dengan percepatan seperti gravitasi dan sedikit berputar, mendarat tepat saat hitbox aktif
     * (benturan = damage), kemudian debu dan batang tergeletak.
     */
    private static final float LOG_SCALE = 0.8f;
    private static final float LOG_FALL_START = 0.35f;   // bagian akhir telegraph (65%) dipakai untuk jatuh

    private void drawFallingLog(Hitbox hb, TextureRegion[] impact, float cx) {
        AssetManager am = AssetManager.getInstance();
        TextureRegion[] shadow = am.getFrames("vfx_logshadow");
        TextureRegion[] fall = am.getFrames("vfx_logfall");
        float ground = hb.getY();
        if (hb.getCurrentPhase() != Hitbox.Phase.STARTUP || shadow == null || fall == null) {
            if (hb.getCurrentPhase() == Hitbox.Phase.STARTUP) {   // cadangan: sheet lama
                drawVfxAnchored(impact[vfxPhaseFrame(hb, 5, 5, 1, 6, 2)], cx, ground, 45.5f, 167f, LOG_SCALE);
                return;
            }
            int idx = vfxPhaseFrame(hb, 5, 5, 1, 6, 2);
            drawVfxAnchored(impact[idx], cx, ground, 45.5f, 167f, LOG_SCALE);
            return;
        }
        float p = hb.getPhaseProgress();
        // bayangan makin besar & gelap
        drawVfxAnchored(shadow[Math.min(4, (int) (p * 5f))], cx, ground, 45.5f, 12f, LOG_SCALE);
        if (p < LOG_FALL_START) return;
        float tau = (p - LOG_FALL_START) / (1f - LOG_FALL_START);           // 0..1
        TextureRegion r = fall[0];
        float w = r.getRegionWidth() * LOG_SCALE;
        float h = r.getRegionHeight() * LOG_SCALE;
        float top = worldCamera.position.y + worldCamera.viewportHeight * worldCamera.zoom / 2f + h;
        float landCy = ground + h / 2f;
        float cy = top - (top - landCy) * tau * tau;                           // jatuh makin cepat
        float angle = -28f * (1f - tau);                                        // berputar pelan ke posisi akhir
        batch.draw(r, cx - w / 2f, cy - h / 2f, w / 2f, h / 2f, w, h, 1f, 1f, angle);
    }

    /** Root Node: bonggol akar yang berdenyut hijau (frame 0-3 bolak-balik). */
    private void drawRootNodeSprite(RootNode node, float delta) {
        TextureRegion[] f = AssetManager.getInstance().getFrames("vfx_rootnode");
        if (f == null) return;
        float t = advanceEnemyAnim(node, "root_node", delta);
        int k = (int) (t / 0.15f) % 6;               // 0 1 2 3 2 1
        int idx = k <= 3 ? k : 6 - k;
        batch.setColor(node.isStunnedOrFrozen() ? Color.YELLOW : Color.WHITE);
        drawVfxAnchored(f[idx], node.getX() + node.getWidth() / 2f, node.getY(), 39f, 101f, 0.5f);
        batch.setColor(Color.WHITE);
    }

    /** Frost Heart muncul sebagai hadiah; region baru selesai setelah orb diambil pemain. */
    private void spawnFrostHeart(float centerX, float startY, float groundY) {
        rewardOrb = new RewardOrbPickup("Frost Heart", centerX, startY, groundY);
        rewardOrb.setListener(new RewardOrbPickup.ClaimListener() {
            @Override
            public void onClaimed(RewardOrbPickup orb) {
                grantRegionReward("You claimed the Frost Heart!");
            }
        });
    }

    /**
     * Kematian Rootwarden: berlutut -> retak -> hancur jadi tumpukan kayu -> Frost Heart keluar.
     * Di akhir animasi orb di gambar diganti RewardOrbPickup sungguhan di posisi yang sama,
     * dan tumpukan kayu kering tetap tergeletak.
     */
    private void drawRootCorpse(float delta) {
        if (!rootCorpseActive) return;
        TextureRegion[] f = AssetManager.getInstance().getFrames("root_death");
        if (f == null || f.length < 7) {
            rootCorpseActive = false;
            return;
        }
        rootCorpseTime += delta;
        int idx = 0;
        float acc = 0f;
        while (idx < ROOT_DEATH_TIMES.length && rootCorpseTime >= acc + ROOT_DEATH_TIMES[idx]) {
            acc += ROOT_DEATH_TIMES[idx];
            idx++;
        }
        float dir = rootCorpseFacingRight ? 1f : -1f;
        if (idx >= ROOT_DEATH_TIMES.length && rootOrbPending) {
            rootOrbPending = false;
            float hx = rootCorpseCenterX + dir * ROOT_HEART_DX;
            spawnFrostHeart(hx, rootCorpseY + ROOT_HEART_DY - RewardOrbPickup.SIZE / 2f, rootCorpseY);
        }
        TextureRegion frame = f[Math.min(6, idx)];
        float w = frame.getRegionWidth() * ROOT_SCALE;
        float h = frame.getRegionHeight() * ROOT_SCALE;
        float ox = ROOT_BODY_X * ROOT_SCALE;
        float oy = (frame.getRegionHeight() - ROOT_FEET_Y) * ROOT_SCALE;
        batch.setColor(Color.WHITE);
        batch.draw(frame, rootCorpseCenterX - ox, rootCorpseY - oy, ox, oy, w, h, dir, 1f, 0f);
    }

    /** Sprite Frost Heart yang melayang (kalau sheet-nya ada; kalau tidak, lingkaran di shape pass). */
    private void drawRewardOrbSprite() {
        if (rewardOrb == null || rewardOrb.isClaimed()) return;
        boolean core = "Forge Core".equals(rewardOrb.getRewardName());
        TextureRegion[] vh = core ? AssetManager.getInstance().getFrames("anvil_core")
                : AssetManager.getInstance().getFrames("vfx_heart");
        TextureRegion[] f = vh != null ? vh : AssetManager.getInstance().getFrames("root_heart");
        if (f == null || f.length == 0) return;
        TextureRegion r = f[(int) (rewardOrb.getAge() / 0.12f) % f.length];
        float base = core ? 0.24f : (vh != null ? 0.5f : ROOT_SCALE);
        float pulse = 1f + 0.06f * MathUtils.sin(rewardOrb.getAge() * 6f);
        float w = r.getRegionWidth() * base * pulse;
        float h = r.getRegionHeight() * base * pulse;
        float cx = rewardOrb.getX() + RewardOrbPickup.SIZE / 2f;
        float cy = rewardOrb.getY() + RewardOrbPickup.SIZE / 2f;
        batch.setColor(Color.WHITE);
        batch.draw(r, cx - w / 2f, cy - h / 2f, w, h);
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
            } else if (enemy instanceof ForgeBrute) {
                drawLionSprite((ForgeBrute) enemy, delta);
            } else if (enemy instanceof SlagHurler) {
                drawSlagSprite((SlagHurler) enemy, delta);
            } else if (enemy instanceof ShieldBulwark) {
                drawBulwarkSprite((ShieldBulwark) enemy, delta);
            } else if (enemy instanceof Pyromancer) {
                drawWizardSprite((Pyromancer) enemy, delta);
            } else if (enemy instanceof SporeSummoner) {
                drawSporeSummonerSprite((SporeSummoner) enemy, delta);
            } else if (enemy instanceof SporeMinion) {
                drawSporeMinionSprite((SporeMinion) enemy, delta);
            } else if (enemy instanceof RootWeaver) {
                drawRootWeaverSprite((RootWeaver) enemy, delta);
            } else if (enemy instanceof TrainingDummy) {
                drawTrainingDummySprite((TrainingDummy) enemy);
            } else if (enemy instanceof RootwardenBoss) {
                drawRootwardenSprite((RootwardenBoss) enemy, delta);
            } else if (enemy instanceof RootNode) {
                drawRootNodeSprite((RootNode) enemy, delta);
            } else if (enemy instanceof AnvilWardenBoss) {
                drawAnvilSprite((AnvilWardenBoss) enemy, delta);
            } else if (enemy instanceof SuperMegaCrazyKillerBoss) {
                drawCatBoss((SuperMegaCrazyKillerBoss) enemy, delta);
            }
        }
        drawCatSleeping(delta);
        drawCatVfx(delta);

        drawAbbotCorpse(delta);
        drawRootCorpse(delta);
        drawRootwardenVfx(delta);
        drawAnvilCorpse(delta);
        drawAnvilVfx(delta);
        drawRewardOrbSprite();
        drawBossVfx(delta);
        drawSlagImpacts(delta);

        // Sprite proyektil (shuriken)
        for (Projectile proj : activeWorldProjectiles) {
            ProjectileSprites.draw(batch, proj);
        }

        String wp = getPlayerWeaponPrefix();
        String animKey = wp + "Idle";
        PlayerState state = player.getStateMachine().getCurrentState();
        if (state instanceof AttackState) {
            AttackState attackState = (AttackState) state;
            String sequence = player.getComboManager().getSequenceString();
            String baseAttackKey;
            boolean isHeavy = attackState.getAttackData() != null && attackState.getAttackData().isHeavy();
            if (!"Meong_".equals(wp)) {
                baseAttackKey = isHeavy ? (wp + "Heavy") : (wp + "Light");
            } else if (isHeavy) {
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
            animKey = baseAttackKey + "#" + sequence + "#" + System.identityHashCode(attackState);
        } else if (state instanceof DashState) {
            boolean monkDashUnlocked = GameManager.getInstance().isRegionCompleted(GameManager.Region.FORGOTTEN_TEMPLE)
                    && AssetManager.getInstance().getAnimation("Meong_MonkDash") != null;
            animKey = monkDashUnlocked ? "Meong_MonkDash" : (wp + "Dash");
        } else if (state instanceof SeismicSlamState && AssetManager.getInstance().getAnimation("Meong_Slam") != null) {
            animKey = "Meong_Slam";
        } else if (state instanceof JumpState || state instanceof SeismicSlamState) {
            animKey = player.getVelocityY() > -60f ? (wp + "MauLompat") : (wp + "Lompat");
        } else if (state instanceof MoveState) {
            animKey = wp + "Run";
        }

        if (!animKey.equals(lastAnimKey)) {
            playerAnimTime = 0f;
            lastAnimKey = animKey;
        } else {
            playerAnimTime += delta;
        }

        String lookupKey = animKey.contains("#") ? animKey.substring(0, animKey.indexOf("#")) : animKey;
        Animation<TextureRegion> animation = AssetManager.getInstance().getAnimation(lookupKey);
        if (animation == null && !"Meong_".equals(wp) && lookupKey.startsWith(wp)) {
            lookupKey = "Meong_" + lookupKey.substring(wp.length());
            animation = AssetManager.getInstance().getAnimation(lookupKey);
        }
        if (animation == null) {
            animation = AssetManager.getInstance().getAnimation("Meong_Idle");
        }

        if (animation != null) {
            TextureRegion frame = animation.getKeyFrame(playerAnimTime);
            // Seismic Slam: frame dipilih dari fase slam (naik / menukik / impact / recovery)
            boolean isSlamAnim = lookupKey.equals("Meong_Slam") && state instanceof SeismicSlamState;
            if (isSlamAnim) {
                TextureRegion[] slamFrames = AssetManager.getInstance().getFrames("Meong_Slam");
                frame = slamFrames[Math.min(((SeismicSlamState) state).getSlamFrame(), slamFrames.length - 1)];
            }
            if (player.isInvincible() && !isSlamAnim) {
                batch.setColor(Color.CYAN);
            } else if (state instanceof RootedState) {
                batch.setColor(Color.BROWN);
            } else {
                batch.setColor(Color.WHITE);
            }

            boolean isJumpAnimation = lookupKey.endsWith("_MauLompat") || lookupKey.endsWith("_Lompat");
            boolean isAttackAnimation = lookupKey.endsWith("_Light")
                    || lookupKey.endsWith("_Heavy")
                    || lookupKey.startsWith("Meong_LLL")
                    || lookupKey.startsWith("Meong_HH")
                    || lookupKey.startsWith("Meong_LLH");
            float drawWidth;
            float drawHeight;
            float xOffset;
            float drawY;

            if (isSlamAnim) {
                // Skala seragam; titik kaki/badan (SLAM_ANCHOR) ditempel ke tengah-bawah pemain
                drawWidth = frame.getRegionWidth() * SLAM_SCALE;
                drawHeight = frame.getRegionHeight() * SLAM_SCALE;
                float anchorOffX = drawWidth / 2f - SLAM_ANCHOR_X * SLAM_SCALE;
                xOffset = player.isFacingRight() ? anchorOffX : -anchorOffX;
                drawY = player.getY() - (drawHeight - SLAM_ANCHOR_Y * SLAM_SCALE);
            } else if (isJumpAnimation) {
                drawWidth = 62f;
                drawHeight = 78f;
                xOffset = player.isFacingRight() ? 2f : -2f;
                drawY = player.getY() - 2f;
            } else if (isAttackAnimation) {
                drawWidth = 140f;
                drawHeight = 140f;
                xOffset = player.isFacingRight() ? 14f : -14f;
                drawY = player.getY() - 36f;
            } else if (lookupKey.equals("Meong_MonkDash")) {
                int fi = Math.min(animation.getKeyFrameIndex(playerAnimTime), MONK_DASH_HEAD_X.length - 1);
                float sx = (140f / 339f) * MONK_DASH_K;
                float sy = (140f / 306f) * MONK_DASH_K;
                drawWidth = frame.getRegionWidth() * sx;
                drawHeight = frame.getRegionHeight() * sy;
                float headFromCenter = MONK_DASH_HEAD_X[fi] * sx - drawWidth / 2f;
                float xOff = -1.1f - headFromCenter;
                xOffset = player.isFacingRight() ? xOff : -xOff;
                drawY = player.getY() - 1f - (frame.getRegionHeight() - MONK_DASH_FEET_Y[fi]) * sy;
            } else {
                drawWidth = 140f;
                drawHeight = 140f;
                xOffset = player.isFacingRight() ? 14f : -14f;
                drawY = player.getY() - 28f;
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

    private String getPlayerWeaponPrefix() {
        com.Blasphemeows.combat.AttackStrategy strategy = player.getAttackStrategy();
        if (strategy instanceof com.Blasphemeows.combat.GreatswordAttackStrategy) {
            return "Meong_GS_";
        }
        if (strategy instanceof com.Blasphemeows.combat.SpearAttackStrategy) {
            return "Meong_SP_";
        }
        return "Meong_";
    }

    private void pushHudCombatLog(String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        if (message.startsWith("Killed ")) {
            hudCombatLogs.add(new HudLogEntry(message, MenuTheme.BONE_HOVER, 4.5f));
        } else if (message.startsWith("Level ")) {
            hudCombatLogs.add(new HudLogEntry(message, MenuTheme.CONN_CHECKING, 4.5f));
        } else if ("Sanctuary Portal Opened".equals(message)) {
            hudCombatLogs.add(new HudLogEntry(message, MenuTheme.CONN_CHECKING, 4.5f));
        } else if (message.startsWith("Stamina ")) {
            addDeduplicatedLog(message, MenuTheme.CONN_RED, "Stamina ");
            return;
        } else if (message.startsWith("Equipped ")) {
            addDeduplicatedLog(message, MenuTheme.CONN_CHECKING, "Equipped ");
            return;
        } else if (message.startsWith("+") && message.contains(" HP")) {
            hudCombatLogs.add(new HudLogEntry(message, MenuTheme.CONN_GREEN, 4.5f));
        } else if ("No Flasks".equals(message)) {
            addDeduplicatedLog(message, MenuTheme.CONN_RED, "No Flasks");
            return;
        } else if ("HP Full".equals(message)) {
            addDeduplicatedLog(message, MenuTheme.BONE_TEXT, "HP Full");
            return;
        } else {
            return;
        }
        while (hudCombatLogs.size() > 5) {
            hudCombatLogs.remove(0);
        }
    }

    private void addDeduplicatedLog(String message, Color color, String prefix) {
        if (!hudCombatLogs.isEmpty()) {
            HudLogEntry last = hudCombatLogs.get(hudCombatLogs.size() - 1);
            if (last.text.startsWith(prefix) && last.timer > 3.9f) {
                last.text = message;
                last.timer = 4.5f;
                return;
            }
        }
        hudCombatLogs.add(new HudLogEntry(message, color, 4.5f));
        while (hudCombatLogs.size() > 5) {
            hudCombatLogs.remove(0);
        }
    }

    private void updateHudCombatLogs(float delta) {
        for (int i = hudCombatLogs.size() - 1; i >= 0; i--) {
            HudLogEntry entry = hudCombatLogs.get(i);
            entry.timer -= delta;
            if (entry.timer <= 0f) {
                hudCombatLogs.remove(i);
            }
        }
    }

    private void drawShadowedText(BitmapFont targetFont, String text, float x, float y, Color color) {
        targetFont.setColor(0f, 0f, 0f, 0.85f * color.a);
        targetFont.draw(batch, text, x + 1f, y - 1f);
        targetFont.setColor(color);
        targetFont.draw(batch, text, x, y);
        targetFont.setColor(Color.WHITE);
    }

    private void renderHUD() {
        PlayerAttributes attr = player.getAttributes();

        // Top-left ornate Health & Stamina frame (812x201 -> 340x84)
        float frameW = 340f;
        float frameH = 84f;
        float frameX = 16f;
        float frameY = uiCamera.viewportHeight - frameH - 12f;
        float scaleX = frameW / 812f;
        float scaleY = frameH / 201f;

        float hpLeft = frameX + 204f * scaleX;
        float hpWidth = (721f - 204f) * scaleX;
        float hpBottom = frameY + frameH - (112f * scaleY);
        float hpHeight = (112f - 85f) * scaleY;
        float hpRatio = Math.max(0f, Math.min(1f, (float) attr.getCurrentHP() / Math.max(1, attr.getMaxHP())));

        float spLeft = frameX + 154f * scaleX;
        float spWidth = (471f - 154f) * scaleX;
        float spBottom = frameY + frameH - (153f * scaleY);
        float spHeight = (153f - 136f) * scaleY;
        float spRatio = Math.max(0f, Math.min(1f, attr.getCurrentStamina() / Math.max(1f, attr.getMaxStamina())));

        // Bottom-center ornate Boss HP bar (1024x230 -> 540x121)
        boolean showBossBar = activeBoss != null && activeBoss.isAwake() && activeBoss.isAlive();
        float bossFrameW = 540f;
        float bossFrameH = 121f;
        float bossFrameX = (uiCamera.viewportWidth - bossFrameW) * 0.5f;
        float bossFrameY = 16f;
        float bossScaleX = bossFrameW / 1024f;
        float bossScaleY = bossFrameH / 230f;
        float bossSlotX = bossFrameX + 113f * bossScaleX;
        float bossSlotW = (928f - 113f) * bossScaleX;
        float bossSlotY = bossFrameY + bossFrameH - (170f * bossScaleY);
        float bossSlotH = (170f - 133f) * bossScaleY;

        // Bottom-right combat log bounding box
        BitmapFont logFont = theme.getSmallFont();
        float logPadX = 12f;
        float logPadY = 8f;
        float logRowHeight = 20f;
        float logLineH = Math.max(12f, logFont.getCapHeight());
        boolean hasLogs = !hudCombatLogs.isEmpty();
        float logBoxW = 0f;
        float logBoxH = 0f;
        float logBoxX = 0f;
        float logBoxY = 18f;
        float logBoxAlpha = 0f;
        if (hasLogs) {
            float maxLogW = 0f;
            for (int i = 0; i < hudCombatLogs.size(); i++) {
                HudLogEntry entry = hudCombatLogs.get(i);
                hudLayout.setText(logFont, entry.text);
                if (hudLayout.width > maxLogW) {
                    maxLogW = hudLayout.width;
                }
                float a = Math.max(0f, Math.min(1f, entry.timer));
                if (a > logBoxAlpha) {
                    logBoxAlpha = a;
                }
            }
            logBoxW = maxLogW + (logPadX * 2f);
            logBoxH = (logPadY * 2f) + ((hudCombatLogs.size() - 1) * logRowHeight) + logLineH;
            logBoxX = uiCamera.viewportWidth - logBoxW - 16f;
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Player HP & SP live tracks
        shapeRenderer.setColor(0.08f, 0.04f, 0.05f, 0.92f);
        shapeRenderer.rect(hpLeft, hpBottom, hpWidth, hpHeight);
        shapeRenderer.setColor(0.68f, 0.11f, 0.16f, 1f);
        shapeRenderer.rect(hpLeft, hpBottom, hpWidth * hpRatio, hpHeight);

        shapeRenderer.setColor(0.08f, 0.08f, 0.07f, 0.92f);
        shapeRenderer.rect(spLeft, spBottom, spWidth, spHeight);
        shapeRenderer.setColor(0.76f, 0.69f, 0.58f, 1f);
        shapeRenderer.rect(spLeft, spBottom, spWidth * spRatio, spHeight);

        // Boss HP & Poise tracks
        if (showBossBar) {
            float bossHpRatio = Math.max(0f, Math.min(1f, (float) activeBoss.getHp() / Math.max(1, activeBoss.getMaxHp())));
            shapeRenderer.setColor(0.06f, 0.03f, 0.04f, 0.94f);
            shapeRenderer.rect(bossSlotX, bossSlotY, bossSlotW, bossSlotH);
            if (activeBoss.isInvulnerable()) {
                shapeRenderer.setColor(Color.GRAY);
            } else {
                shapeRenderer.setColor(0.68f, 0.10f, 0.15f, 1f);
            }
            shapeRenderer.rect(bossSlotX, bossSlotY, bossSlotW * bossHpRatio, bossSlotH);
            shapeRenderer.setColor(1f, 0.95f, 0.85f, 0.7f);
            shapeRenderer.rect(bossSlotX + bossSlotW * 0.5f - 1f, bossSlotY, 2f, bossSlotH);

            float poiseW = 220f;
            float poiseX = (uiCamera.viewportWidth - poiseW) * 0.5f;
            float poiseY = bossFrameY + 12f;
            shapeRenderer.setColor(0f, 0f, 0f, 0.85f);
            shapeRenderer.rect(poiseX - 1f, poiseY - 1f, poiseW + 2f, 6f);
            shapeRenderer.setColor(MenuTheme.CONN_CHECKING);
            shapeRenderer.rect(poiseX, poiseY, poiseW * Math.min(1f, activeBoss.getPoiseRatio()), 4f);
            if (activeBoss instanceof AnvilWardenBoss) {
                // Panas tungku (di bawah poise): penuh = overheat, berkedip saat overheated, pucat saat mendingin
                AnvilWardenBoss aw = (AnvilWardenBoss) activeBoss;
                float heatY = poiseY - 8f;
                shapeRenderer.setColor(0f, 0f, 0f, 0.85f);
                shapeRenderer.rect(poiseX - 1f, heatY - 1f, poiseW + 2f, 6f);
                float pulse = 0.5f + 0.5f * MathUtils.sin(anvilFxTime * 12f);
                if (aw.isOverheated()) shapeRenderer.setColor(1f, 0.55f + 0.4f * pulse, 0.2f + 0.5f * pulse, 1f);
                else if (aw.isCooling()) shapeRenderer.setColor(0.75f, 0.8f, 0.85f, 1f);
                else shapeRenderer.setColor(1f, 0.45f, 0.1f, 1f);
                shapeRenderer.rect(poiseX, heatY, poiseW * Math.min(1f, aw.getHeatRatio()), 4f);
            }
            if (activeBoss instanceof SuperMegaCrazyKillerBoss) {
                // 9 nyawa: garis pembatas di bar HP + 9 pip di bawah poise (pink = nyawa tersisa)
                SuperMegaCrazyKillerBoss cat = (SuperMegaCrazyKillerBoss) activeBoss;
                int lives = SuperMegaCrazyKillerBoss.LIVES;
                shapeRenderer.setColor(0f, 0f, 0f, 0.9f);
                for (int i = 1; i < lives; i++) {
                    shapeRenderer.rect(bossSlotX + bossSlotW * i / lives - 1f, bossSlotY, 2f, bossSlotH);
                }
                float pipW = 14f, pipGap = 6f;
                float pipsW = lives * pipW + (lives - 1) * pipGap;
                float pipX = (uiCamera.viewportWidth - pipsW) * 0.5f;
                float pipY = poiseY - 12f;
                for (int i = 0; i < lives; i++) {
                    shapeRenderer.setColor(0f, 0f, 0f, 0.85f);
                    shapeRenderer.rect(pipX + i * (pipW + pipGap) - 1f, pipY - 1f, pipW + 2f, 8f);
                    if (i < cat.getLives()) shapeRenderer.setColor(1f, 0.55f, 0.72f, 1f);
                    else shapeRenderer.setColor(0.25f, 0.2f, 0.22f, 1f);
                    shapeRenderer.rect(pipX + i * (pipW + pipGap), pipY, pipW, 6f);
                }
            }
        }

        if (hasLogs && logBoxAlpha > 0f) {
            shapeRenderer.setColor(0f, 0f, 0f, 0.78f * logBoxAlpha);
            shapeRenderer.rect(logBoxX, logBoxY, logBoxW, logBoxH);
        }
        shapeRenderer.end();

        if (hasLogs && logBoxAlpha > 0f) {
            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            shapeRenderer.setColor(1f, 1f, 1f, 0.90f * logBoxAlpha);
            shapeRenderer.rect(logBoxX, logBoxY, logBoxW, logBoxH);
            shapeRenderer.end();
        }

        batch.setProjectionMatrix(uiCamera.combined);
        batch.begin();
        batch.setColor(Color.WHITE);

        Texture hpFrameTex = theme.getHudHealthBarTexture();
        if (hpFrameTex != null) {
            batch.draw(hpFrameTex, frameX, frameY, frameW, frameH);
        }

        BitmapFont numFont = theme.getHudNumberFont();
        String lvlStr = String.valueOf(attr.getLevel());
        hudLayout.setText(numFont, lvlStr);
        float heartCenterX = frameX + 116f * scaleX;
        float heartCenterY = frameY + frameH - (96f * scaleY);
        drawShadowedText(numFont, lvlStr,
                heartCenterX - hudLayout.width * 0.5f,
                heartCenterY + hudLayout.height * 0.5f,
                MenuTheme.BONE_HOVER);

        String hpText = attr.getCurrentHP() + "/" + attr.getMaxHP();
        hudLayout.setText(numFont, hpText);
        drawShadowedText(numFont, hpText,
                hpLeft + 14f,
                hpBottom + (hpHeight + hudLayout.height) * 0.5f,
                MenuTheme.BONE_HOVER);

        String spText = (int) attr.getCurrentStamina() + "/" + (int) attr.getMaxStamina();
        hudLayout.setText(numFont, spText);
        drawShadowedText(numFont, spText,
                spLeft + 42f,
                spBottom + (spHeight + hudLayout.height) * 0.5f,
                MenuTheme.BONE_HOVER);

        // Blood vials directly below the health/stamina bar
        Texture vialTex = theme.getHudVialTexture();
        float vialW = 28f;
        float vialH = 31f;
        float vialStartX = frameX + 54f;
        float vialY = frameY - 26f;
        float vialSpacing = 34f;
        for (int i = 0; i < attr.getMaxHealCharges(); i++) {
            float vx = vialStartX + (i * vialSpacing);
            if (i < attr.getHealCharges()) {
                batch.setColor(Color.WHITE);
            } else {
                batch.setColor(0.28f, 0.25f, 0.25f, 0.45f);
            }
            if (vialTex != null) {
                batch.draw(vialTex, vx, vialY, vialW, vialH);
            }
        }
        batch.setColor(Color.WHITE);

        if (player.isGodMode()) {
            drawShadowedText(theme.getSmallFont(), "GOD MODE", frameX + 4f, vialY - 12f, MenuTheme.CONN_CHECKING);
        }

        // Top-right ornate Score Panel (1024x411 -> 256x103)
        float scorePanelW = 256f;
        float scorePanelH = 103f;
        float scorePanelX = uiCamera.viewportWidth - scorePanelW - 14f;
        float scorePanelY = uiCamera.viewportHeight - scorePanelH - 12f;
        Texture scoreTex = theme.getHudScorePanelTexture();
        if (scoreTex != null) {
            batch.draw(scoreTex, scorePanelX, scorePanelY, scorePanelW, scorePanelH);
        }
        BitmapFont scoreFont = theme.getScoreFont();
        String scoreStr = String.valueOf(ScoreTracker.getInstance().getTotalUnsubmittedScore());
        hudLayout.setText(scoreFont, scoreStr);
        float cavityCenterX = scorePanelX + scorePanelW * 0.445f;
        float cavityCenterY = scorePanelY + scorePanelH * 0.50f;
        drawShadowedText(scoreFont, scoreStr,
                cavityCenterX - hudLayout.width * 0.5f,
                cavityCenterY + hudLayout.height * 0.5f,
                MenuTheme.BONE_HOVER);

        // Boss frame & header
        if (showBossBar) {
            Texture bossTex = theme.getHudBossBarTexture();
            if (bossTex != null) {
                batch.draw(bossTex, bossFrameX, bossFrameY, bossFrameW, bossFrameH);
            }
            String bossTitle = activeBoss.getName() + " - " + activeBoss.getPhaseName();
            if (activeBoss instanceof AnvilWardenBoss) {
                AnvilWardenBoss aw = (AnvilWardenBoss) activeBoss;
                if (aw.isOverheated()) bossTitle += "  [OVERHEATED]";
                else if (aw.isCooling()) bossTitle += "  [COOLING - STRIKE NOW]";
            }
            if (activeBoss instanceof SuperMegaCrazyKillerBoss) {
                SuperMegaCrazyKillerBoss cat = (SuperMegaCrazyKillerBoss) activeBoss;
                if (cat.isFainting()) bossTitle += "  [FAINTED - " + cat.getLives() + " LIVES LEFT]";
                else if (cat.isBoxed()) bossTitle += "  [IN THE BOX - SLAM IT]";
                else if (cat.isWatchingForMovement()) bossTitle += "  [DON'T MOVE]";
                else if (cat.isBrainFrozen()) bossTitle += "  [BRAIN FREEZE]";
                else if (cat.isDistracted()) bossTitle += "  [DISTRACTED - FULL DAMAGE]";
                else bossTitle += "  [CUTENESS AURA -80%]";
            }
            BitmapFont infoFont = theme.getInfoFont();
            hudLayout.setText(infoFont, bossTitle);
            drawShadowedText(infoFont, bossTitle,
                    bossFrameX + (bossFrameW - hudLayout.width) * 0.5f,
                    bossFrameY + bossFrameH + 14f,
                    MenuTheme.BONE_HOVER);
        }

        if (bossBannerTimer > 0f && bossBannerText != null) {
            bossBannerTimer -= Gdx.graphics.getDeltaTime();
            BitmapFont bannerFont = theme.getMenuItemFont();
            hudLayout.setText(bannerFont, bossBannerText);
            drawShadowedText(bannerFont, bossBannerText,
                    (uiCamera.viewportWidth - hudLayout.width) * 0.5f,
                    uiCamera.viewportHeight * 0.62f,
                    MenuTheme.CONN_CHECKING);
        }

        // Bottom-right filtered combat log (kills, stamina, weapon change, healing) inside white-outlined box
        if (hasLogs) {
            float logRightX = logBoxX + logBoxW - logPadX;
            float logBaseY = logBoxY + logPadY + logLineH;
            for (int i = 0; i < hudCombatLogs.size(); i++) {
                HudLogEntry entry = hudCombatLogs.get(hudCombatLogs.size() - 1 - i);
                float alpha = Math.max(0f, Math.min(1f, entry.timer));
                Color drawColor = new Color(entry.color.r, entry.color.g, entry.color.b, alpha);
                hudLayout.setText(logFont, entry.text);
                drawShadowedText(logFont, entry.text,
                        logRightX - hudLayout.width,
                        logBaseY + (i * logRowHeight),
                        drawColor);
            }
        }

        batch.end();
    }

    private void showBossBanner(String text) {
        bossBannerText = text;
        bossBannerTimer = 2.5f;
    }

    /** Boss wilayah kalah: wilayah selesai dan upgrade wilayah itu terbuka (menggantikan jalan pintas F1-F3). */
    private void onRegionBossDefeated(BossEnemy boss) {
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.BOSS_DEFEAT);
        AudioManager.getInstance().playRegionMusic(GameManager.getInstance().getCurrentRegion());
        defeatedBossCenterX = boss.getX() + boss.getWidth() / 2f;
        defeatedBossGroundY = boss.getGroundY();
        hasDefeatedBossPosition = true;
        if (boss instanceof FallenAbbotBoss) {
            abbotCorpseActive = true;
            abbotCorpseTime = 0f;
            abbotCorpseCenterX = boss.getX() + boss.getWidth() / 2f;
            abbotCorpseY = boss.getGroundY();
            abbotCorpseFacingRight = boss.isFacingRight();
        }
        if (boss instanceof RootwardenBoss) {
            float cx = boss.getX() + boss.getWidth() / 2f;
            if (AssetManager.getInstance().getFrames("root_death") != null) {
                // Rootwarden hancur dulu; Frost Heart baru bisa diambil setelah keluar dari tumpukan kayu
                rootCorpseActive = true;
                rootCorpseTime = 0f;
                rootCorpseCenterX = cx;
                rootCorpseY = boss.getGroundY();
                rootCorpseFacingRight = boss.isFacingRight();
                rootOrbPending = true;
            } else {
                spawnFrostHeart(cx, boss.getY() + boss.getHeight() * 0.6f, boss.getGroundY());
            }
            showBossBanner("THE FROST HEART HAS FALLEN");
            player.getAttributes().notifyCombatLog("Frost Heart Dropped");
            return;
        }
        if (boss instanceof SuperMegaCrazyKillerBoss) {
            // Kucingnya tidak mati: meringkuk tidur di altar. Wilayah selesai setelah pemain mengelusnya.
            catSleepActive = true;
            catPetted = false;
            catSleepTime = 0f;
            catPetTime = 0f;
            catSleepX = ((SuperMegaCrazyKillerBoss) boss).getCenterX();
            catSleepY = boss.getGroundY();
            showBossBanner("SHE FELL ASLEEP...");
            player.getAttributes().notifyCombatLog("Pet the kitty");
            return;
        }
        if (boss instanceof AnvilWardenBoss) {
            float cx = boss.getX() + boss.getWidth() / 2f;
            if (AssetManager.getInstance().getFrames("anvil_death") != null) {
                // palu patah, tungku padam, lalu Forge Core muncul di atas tumpukan zirah
                anvilCorpseActive = true;
                anvilCorpseTime = 0f;
                anvilCorpseCenterX = cx;
                anvilCorpseY = boss.getGroundY();
                anvilCorpseFacingRight = boss.isFacingRight();
                anvilCorePending = true;
            } else {
                spawnForgeCore(cx, boss.getY() + boss.getHeight() * 0.5f, boss.getGroundY());
            }
            showBossBanner("THE FORGE GROWS COLD");
            player.getAttributes().notifyCombatLog("Forge Core Dropped");
            return;
        }
        grantRegionReward("Region Cleared");
    }

    /** Wilayah aktif selesai + upgrade wilayah itu terbuka + simpan progres. */
    private void grantRegionReward(String message) {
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
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ABILITY_UNLOCK);
            notificationPopup.showAbilityUnlocked(reward.getAbilityName());
            player.getAttributes().notifyCombatLog("Unlocked " + reward.getAbilityName());
        } else {
            player.getAttributes().notifyCombatLog(message);
        }
        if (hasDefeatedBossPosition && !bossReturnPortalSpawned) {
            spawnBossReturnPortal(defeatedBossCenterX, defeatedBossGroundY);
        }
        SaveManager.getInstance().saveGame(player, null);
    }

    private void spawnBossReturnPortal(float centerX, float groundY) {
        float minX = activeArenaMap != null ? activeArenaMap.getMinX() : DEFAULT_ARENA_MIN_X;
        float maxX = activeArenaMap != null ? activeArenaMap.getMaxX() : DEFAULT_ARENA_MAX_X;
        activePortals.add(RegionPortal.createSanctuaryReturnPortal(centerX, groundY, minX, maxX));
        bossReturnPortalSpawned = true;
        player.getAttributes().notifyCombatLog("Sanctuary Portal Opened");
    }

    private void handlePlayerDeath() {
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.PLAYER_DEATH);
        submitRunScore("Death");
        player.getAttributes().notifyCombatLog("Died");
        if (lastActivatedCheckpoint != null && lastActivatedCheckpoint.getRegion() != GameManager.Region.TUTORIAL_HUB) {
            setRegion(lastActivatedCheckpoint.getRegion(), null);
            player.respawn(lastActivatedCheckpoint.getRespawnX(), lastActivatedCheckpoint.getRespawnY());
        } else {
            setRegion(GameManager.Region.TUTORIAL_HUB, null);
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
            player.getAttributes().notifyCombatLog("Score Saved Local +" + total);
            return;
        }
        final long scoreToSubmit = ScoreTracker.getInstance().beginSubmission();
        if (scoreToSubmit <= 0L) {
            return;
        }
        player.getAttributes().notifyCombatLog("Uploading +" + scoreToSubmit);
        ApiClient.getInstance().submitScore(scoreToSubmit, new ApiClient.ApiCallback() {
            @Override
            public void onComplete(boolean success, String responseBody, String errorMessage) {
                if (success) {
                    ScoreTracker.getInstance().confirmSubmissionSuccess(scoreToSubmit);
                    player.getAttributes().notifyCombatLog("Score Uploaded +" + scoreToSubmit);
                    notificationPopup.show("SCORE SUBMITTED", scoreToSubmit + " pts uploaded", Color.LIME);
                } else {
                    ScoreTracker.getInstance().markSubmissionFailed();
                    player.getAttributes().notifyCombatLog("Upload Failed");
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
                applyStatUpgrade(AttributeType.VITALITY);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
                applyStatUpgrade(AttributeType.STRENGTH);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
                applyStatUpgrade(AttributeType.ENDURANCE);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) {
                applyStatUpgrade(AttributeType.AGILITY);
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.T) || Gdx.input.isKeyJustPressed(Input.Keys.B)) {
            setRegion(GameManager.Region.TUTORIAL_HUB);
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
            SaveManager.getInstance().saveGame(player, null);
            player.getAttributes().notifyCombatLog("Saved");
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
            gm.completeRegion(GameManager.Region.FORGOTTEN_TEMPLE);
            gm.unlockAbility(GameManager.Ability.MONK_DASH);
            player.getAttributes().notifyCombatLog("Unlocked Monk Dash");
            notificationPopup.showAbilityUnlocked(GameManager.Ability.MONK_DASH.getAbilityName());
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
            gm.completeRegion(GameManager.Region.ASHEN_FOUNDRY);
            gm.unlockAbility(GameManager.Ability.SEISMIC_SLAM);
            player.getAttributes().notifyCombatLog("Unlocked Seismic Slam");
            notificationPopup.showAbilityUnlocked(GameManager.Ability.SEISMIC_SLAM.getAbilityName());
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
            gm.completeRegion(GameManager.Region.OVERGROWN_SPIRE);
            gm.unlockAbility(GameManager.Ability.GLACIAL_ORB);
            player.getAttributes().notifyCombatLog("Unlocked Glacial Orb");
            notificationPopup.showAbilityUnlocked(GameManager.Ability.GLACIAL_ORB.getAbilityName());
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) {
            if (gm.isFinalRegionUnlocked()) {
                setRegion(GameManager.Region.HOLLOW_ALTARS);
            } else {
                player.getAttributes().notifyCombatLog("Locked - Hollow Altars");
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            GameManager.Region curRegion = gm.getCurrentRegion();
            if (curRegion != GameManager.Region.TUTORIAL_HUB && activeArenaMap != null) {
                loadArenaMap(curRegion, activeArenaMap.getMapPath());
            }
            setRegion(curRegion);
            player.getAttributes().refillHealCharges();
            player.getAttributes().notifyCombatLog("Map Reloaded");
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F9)) {
            submitRunScore("Manual");
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F10)) {
            player.setGodMode(!player.isGodMode());
            player.getAttributes().notifyCombatLog("God Mode " + (player.isGodMode() ? "ON" : "OFF"));
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F12)) {
            debugRender = !debugRender;
            player.getAttributes().notifyCombatLog("Debug " + (debugRender ? "ON" : "OFF"));
        }
    }

    @Override
    public void dispose() {
        AudioManager.getInstance().setMusicDucked(false);
        hubMapManager.dispose();
        for (ArenaMapManager arena : arenaMaps.values()) {
            arena.dispose();
        }
        arenaMaps.clear();
        for (Texture bg : regionBackgrounds.values()) {
            bg.dispose();
        }
        regionBackgrounds.clear();
        for (ParallaxBackground bg : regionParallaxBackgrounds.values()) {
            bg.dispose();
        }
        regionParallaxBackgrounds.clear();
        for (Texture pt : portalTextures.values()) {
            pt.dispose();
        }
        portalTextures.clear();
        if (lockedPortalTexture != null) {
            lockedPortalTexture.dispose();
            lockedPortalTexture = null;
        }
        Texture[] propTextures = {
            checkpointUnlitTexture, checkpointLitTexture, upgradeAltarTexture,
            weaponRackSwordTexture, weaponRackGreatswordTexture, weaponRackSpearTexture,
            trainingDummyPassiveTexture, trainingDummyAggressiveTexture
        };
        for (Texture t : propTextures) {
            if (t != null) t.dispose();
        }
        checkpointUnlitTexture = null;
        checkpointLitTexture = null;
        upgradeAltarTexture = null;
        weaponRackSwordTexture = null;
        weaponRackGreatswordTexture = null;
        weaponRackSpearTexture = null;
        trainingDummyPassiveTexture = null;
        trainingDummyAggressiveTexture = null;
        for (Texture dt : hubDecorTextures.values()) {
            dt.dispose();
        }
        hubDecorTextures.clear();
        notificationPopup.dispose();
        pauseStage.dispose();
        checkpointStage.dispose();
        upgradeStage.dispose();
        controlsStage.dispose();
        audioStage.dispose();
    }
}
