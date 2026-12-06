package com.Blasphemeows.enemy.boss;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.enemy.ai.BossPhase;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.EnemyMovementStrategy;
import com.Blasphemeows.enemy.ai.EnemyState;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Final boss The Hollow Altars: SUPER_MEGA_CRAZY_KILLER_BOSS.
 *
 * Seekor anak kucing yang duduk diam di atas altar. Kucingnya sendiri tidak pernah bergerak,
 * yang menyerang adalah BAYANGANNYA di dinding. Semua serangan diambil dari kebiasaan kucing.
 *
 * Mekanik utama:
 *  - 9 Nyawa  : HP dibagi 9 segmen. Tiap segmen habis, kucing pingsan (kebal), bangun lagi,
 *               dan bayangannya makin besar. Satu pukulan tidak bisa melompati satu nyawa.
 *  - Cuteness Aura (Strategy Pattern, {@link CutenessDefense}): selama kucing MENATAP pemain,
 *               damage yang diterima hanya 20%. Saat ia teralihkan (menjilat, menguap, mendengkur,
 *               mengejar titik laser, berkedip, pusing) damage penuh.
 *  - Menguji 3 ability: Monk Dash (menembus cincin suara Yawn), Seismic Slam / heavy (memecah
 *               kardus), Glacial Orb (membekukan otak kucing saat mendengkur).
 *
 * Fase (berdasarkan nyawa): 9-7 Nap Time, 6-4 Zoomies, 3-1 Nine Lives, Zero Mercy.
 * Saat nyawa terakhir habis, kucing tidak mati: ia meringkuk tidur dan pemain bisa mengelusnya.
 */
public class SuperMegaCrazyKillerBoss extends BossEnemy {
    public static final String DISPLAY_NAME = "SUPER_MEGA_CRAZY_KILLER_BOSS";

    // ---- Nama serangan (dipakai renderer & log) ----
    public static final String LASER_HUNT = "Laser Hunt";
    public static final String TAIL_SWEEP = "Tail Sweep";
    public static final String SWAT = "Swat";
    public static final String YAWN = "Yawn of the Void";
    public static final String STARE = "Red Light Stare";
    public static final String PURR = "Lullaby Purr";
    public static final String BLINK = "Slow Blink";
    public static final String BOX = "If I Fits I Sits";
    public static final String GROOM = "Grooming";
    public static final String STATE_FAINT = "Faint";

    // ---- Nyawa & damage ----
    public static final int LIVES = 9;
    public static final int LIFE_HP = 140;
    public static final float STARE_DAMAGE_MULT = 0.2f;
    public static final float DIZZY_DAMAGE_MULT = 1.25f;
    public static final float FAINT_TIME = 2.4f;
    public static final float REVIVE_TIME = 0.7f;
    public static final float SHADOW_GROWTH = 0.06f;

    // ---- Ukuran dunia (altar + kucing) ----
    public static final float HURT_W = 240f;
    public static final float SEAT_Y = 120f;        // kaki kucing di atas lantai (di atas bantal altar)
    public static final float CAT_H = 150f;
    public static final float ALTAR_TOP_Y = 102f;   // permukaan meja altar
    public static final float SHADOW_HOME_Y = 34f;  // bayangan di dinding, sedikit di atas lantai

    private static final float TRIGGER_OFFSET = 430f;
    private static final float ARENA_OFFSET = 470f;

    // ---- Serangan ----
    public static final float DOT_SPEED = 175f;
    public static final float POUNCE_W = 140f;
    public static final float POUNCE_H = 105f;
    public static final float TAIL_REACH = 460f;
    public static final float TAIL_H = 52f;
    public static final float RING_SPEED = 230f;
    public static final float RING_MAX_R = 700f;
    public static final float RING_THICK = 26f;
    public static final float RING_CENTER_Y = SEAT_Y + 70f;
    public static final float PURR_RANGE = 330f;
    public static final float DROWSY_MAX = 3f;
    public static final float SLEEP_TIME = 1.6f;
    public static final float CLAW_W = 105f;
    public static final float CLAW_H = 130f;
    public static final float CLAW_ACTIVE = 0.25f;
    public static final int BOX_HP = 3;
    public static final float PROP_RESTOCK = 6f;
    public static final float STARE_TOLERANCE = 14f;

    public enum Pose { SLEEP, STARE, YAWN, SWAT, LICK, FAINT, BOX_PEEK, BOX_CLOSED, BOX_BREAK, DIZZY }
    public enum ShadowAnim { IDLE, PAW, TAIL, ROAR, HIDDEN }

    /** Benda di altar yang bisa ditepis: lilin (cepat & rendah), cawan (memantul tinggi), lonceng (berat). */
    public enum PropType {
        CANDLE(330f, 220f, 0.50f, 28f, 52f, 12, -98f),
        CHALICE(260f, 380f, 0.62f, 34f, 46f, 14, 72f),
        BELL(190f, 260f, 0.28f, 48f, 54f, 22, 104f);

        public final float vx, vy, bounce, w, h, slotX;
        public final int damage;

        PropType(float vx, float vy, float bounce, float w, float h, int damage, float slotX) {
            this.vx = vx; this.vy = vy; this.bounce = bounce; this.w = w; this.h = h;
            this.damage = damage; this.slotX = slotX;
        }
    }

    /** Benda yang sedang terbang/menggelinding. */
    public static class FlyingProp {
        public final PropType type;
        public float x, y, vx, vy, rot, life;
        public boolean hit, landedOnce;

        FlyingProp(PropType type, float x, float y, float vx, float vy) {
            this.type = type; this.x = x; this.y = y; this.vx = vx; this.vy = vy;
        }
    }

    /** Cakar bayangan yang muncul dari tanah: genangan dulu (fuse), lalu menembus. */
    public static class Claw {
        public final float x, y, fuse;
        public final int damage;
        public float age;
        public boolean hit;

        Claw(float x, float y, float fuse, int damage) {
            this.x = x; this.y = y; this.fuse = fuse; this.damage = damage;
        }
        public boolean isActive() { return age >= fuse && age < fuse + CLAW_ACTIVE; }
        public boolean isDone() { return age > fuse + 0.65f; }
    }

    /** Cincin suara dari kuapan: melebar, menembus semua arah, hanya bisa ditembus dengan dash (i-frame). */
    public static class Ring {
        public float r;
        public boolean hit;
    }

    private int lives = LIVES;
    private boolean fainting;
    private float faintTimer;
    private final EnemyState faintState = new FaintState();

    private final List<FlyingProp> flyingProps = new ArrayList<FlyingProp>();
    private final float[] restock = new float[PropType.values().length];   // >0 = benda belum kembali ke altar
    private final List<Claw> claws = new ArrayList<Claw>();
    private final List<Ring> rings = new ArrayList<Ring>();

    private boolean laserVisible;
    private boolean laserLocked;
    private float laserX, laserY;

    private float darkness;
    private float darknessTarget;
    private float drowsy;
    private float playerSleepTimer;
    private float purrHealCarry;
    private float bonkCooldown;
    private float brainFreezeTimer;

    // Visual yang dihitung tiap frame dari aksi yang sedang berjalan
    private Pose pose = Pose.SLEEP;
    private ShadowAnim shadowAnim = ShadowAnim.IDLE;
    private int shadowFrame;
    private float shadowX, shadowY;
    private boolean shadowFacingRight = true;
    private float shadowTime;
    private float catTime;
    private Pose lastPose = Pose.SLEEP;
    private float poseTime;

    private Player lastTarget;

    public SuperMegaCrazyKillerBoss(float x, float y) {
        super(DISPLAY_NAME, x, y, HURT_W, SEAT_Y + CAT_H, LIVES * LIFE_HP, 0f,
                x - TRIGGER_OFFSET, x - ARENA_OFFSET);
        setPoise(420f, 1.2f);
        setDefenseStrategy(new CutenessDefense(this));
        this.xpReward = 120;
        shadowX = getCenterX();
        shadowY = y + SHADOW_HOME_Y;

        EnemyMovementStrategy still = new SitStill();

        LaserHuntAction laser1 = new LaserHuntAction(this, 1);
        LaserHuntAction laser2 = new LaserHuntAction(this, 2);
        LaserHuntAction laser3 = new LaserHuntAction(this, 3);
        TailSweepAction tail = new TailSweepAction(this, false);
        TailSweepAction tailDouble = new TailSweepAction(this, true);
        SwatAction swat1 = new SwatAction(this, 1);
        SwatAction swat2 = new SwatAction(this, 2);
        SwatAction swat3 = new SwatAction(this, 3);
        YawnAction yawn3 = new YawnAction(this, 3);
        YawnAction yawn4 = new YawnAction(this, 4);
        StareAction stare = new StareAction(this);
        PurrAction purr = new PurrAction(this);
        BlinkAction blink3 = new BlinkAction(this, 3);
        BlinkAction blink4 = new BlinkAction(this, 4);
        BoxAction box = new BoxAction(this);
        GroomAction groom = new GroomAction(this);

        BossPhase nap = new BossPhase("Nap Time", 1.0f, still, 1.1f, 1.6f)
                .add(LASER_HUNT, laser1, 3, 0f, 9999f)
                .add(TAIL_SWEEP, tail, 3, 0f, 480f)
                .add(SWAT, swat1, 3, 120f, 9999f)
                .add(YAWN, yawn3, 2, 0f, 9999f)
                .add(STARE, stare, 2, 0f, 9999f)
                .add(GROOM, groom, 2, 0f, 9999f);
        BossPhase zoomies = new BossPhase("Zoomies", 1.1f, still, 0.9f, 1.3f)
                .add(LASER_HUNT, laser2, 3, 0f, 9999f)
                .add(TAIL_SWEEP, tail, 3, 0f, 480f)
                .add(SWAT, swat2, 3, 120f, 9999f)
                .add(YAWN, yawn3, 2, 0f, 9999f)
                .add(STARE, stare, 2, 0f, 9999f)
                .add(PURR, purr, 2, 0f, 9999f)
                .add(BLINK, blink3, 2, 0f, 9999f)
                .add(BOX, box, 1, 0f, 9999f)
                .add(GROOM, groom, 1, 0f, 9999f);
        BossPhase zeroMercy = new BossPhase("Nine Lives, Zero Mercy", 1.2f, still, 0.7f, 1.0f)
                .add(LASER_HUNT, laser3, 3, 0f, 9999f)
                .add(TAIL_SWEEP, tailDouble, 3, 0f, 520f)
                .add(SWAT, swat3, 3, 120f, 9999f)
                .add(YAWN, yawn4, 2, 0f, 9999f)
                .add(STARE, stare, 2, 0f, 9999f)
                .add(PURR, purr, 2, 0f, 9999f)
                .add(BLINK, blink4, 2, 0f, 9999f)
                .add(BOX, box, 1, 0f, 9999f)
                .add(GROOM, groom, 1, 0f, 9999f);

        addPhase(nap, 1.0f);
        addPhase(zoomies, 6f / LIVES + 0.001f);
        addPhase(zeroMercy, 3f / LIVES + 0.001f);
        startEncounter();
    }

    // ======================= Update =======================

    @Override
    public void update(float delta, Player player) {
        lastTarget = player;
        catTime += delta;
        shadowTime += delta;
        if (bonkCooldown > 0f) bonkCooldown -= delta;
        if (brainFreezeTimer > 0f) brainFreezeTimer -= delta;
        super.update(delta, player);
        if (!isAlive()) {
            clearHazards();
            pose = Pose.SLEEP;
            shadowAnim = ShadowAnim.HIDDEN;
            return;
        }
        if (player == null) return;
        updateProps(delta, player);
        updateClaws(delta, player);
        updateRings(delta, player);
        updateRestock(delta);
        if (playerSleepTimer > 0f) playerSleepTimer -= delta;
        // drowsy turun sendiri saat tidak sedang mendengkur
        if (!(getCurrentAction() instanceof PurrAction)) drowsy = Math.max(0f, drowsy - delta * 0.6f);
        float speed = 3.2f;
        if (darkness < darknessTarget) darkness = Math.min(darknessTarget, darkness + delta * speed);
        else darkness = Math.max(darknessTarget, darkness - delta * speed);
        updateVisuals();
        if (pose != lastPose) { lastPose = pose; poseTime = 0f; } else { poseTime += delta; }
    }

    private void clearHazards() {
        claws.clear();
        rings.clear();
        flyingProps.clear();
        laserVisible = false;
        darknessTarget = 0f;
        darkness = 0f;
        extraAttackHitboxes.clear();
    }

    private void updateProps(float delta, Player p) {
        for (int i = flyingProps.size() - 1; i >= 0; i--) {
            FlyingProp fp = flyingProps.get(i);
            fp.life += delta;
            fp.vy -= 900f * delta;
            fp.x += fp.vx * delta;
            fp.y += fp.vy * delta;
            fp.rot += fp.vx * delta * (fp.type == PropType.BELL ? 0.6f : 1.6f);
            if (fp.y <= getGroundY()) {
                fp.y = getGroundY();
                if (!fp.landedOnce) {
                    fp.landedOnce = true;
                    if (fp.type == PropType.BELL) AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_SLAM);
                }
                if (Math.abs(fp.vy) > 70f) {
                    fp.vy = -fp.vy * fp.type.bounce;
                    fp.vx *= 0.85f;
                } else {
                    fp.vy = 0f;
                    fp.vx *= Math.max(0f, 1f - 1.4f * delta);   // menggelinding, melambat
                }
            }
            if (!fp.hit && fp.life > 0.05f && !p.isInvincible() && overlapsPlayer(p,
                    fp.x - fp.type.w / 2f, fp.y, fp.type.w, fp.type.h)) {
                fp.hit = true;
                p.takeDamage(fp.type.damage);
            }
            if (fp.life > 4.5f) {
                flyingProps.remove(i);
                restock[fp.type.ordinal()] = PROP_RESTOCK;
            }
        }
    }

    private void updateRestock(float delta) {
        for (int i = 0; i < restock.length; i++) {
            if (restock[i] > 0f && !isPropFlying(PropType.values()[i])) restock[i] -= delta;
        }
    }

    private void updateClaws(float delta, Player p) {
        for (int i = claws.size() - 1; i >= 0; i--) {
            Claw c = claws.get(i);
            float before = c.age;
            c.age += delta;
            if (before < c.fuse && c.age >= c.fuse) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_ROOT);
            }
            if (!c.hit && c.isActive() && overlapsPlayer(p, c.x - CLAW_W / 2f, c.y, CLAW_W, CLAW_H)) {
                c.hit = true;
                p.takeDamage(c.damage);
            }
            if (c.isDone()) claws.remove(i);
        }
    }

    private void updateRings(float delta, Player p) {
        float cx = getCenterX();
        float cy = getGroundY() + RING_CENTER_Y;
        for (int i = rings.size() - 1; i >= 0; i--) {
            Ring r = rings.get(i);
            r.r += RING_SPEED * delta;
            if (!r.hit) {
                // jarak terdekat & terjauh kotak pemain dari pusat cincin
                float nx = clamp(cx, p.getX(), p.getX() + p.getWidth());
                float ny = clamp(cy, p.getY(), p.getY() + p.getHeight());
                float near = dist(cx, cy, nx, ny);
                float fx = Math.abs(cx - p.getX()) > Math.abs(cx - (p.getX() + p.getWidth())) ? p.getX() : p.getX() + p.getWidth();
                float fy = Math.abs(cy - p.getY()) > Math.abs(cy - (p.getY() + p.getHeight())) ? p.getY() : p.getY() + p.getHeight();
                float far = dist(cx, cy, fx, fy);
                if (r.r + RING_THICK / 2f >= near && r.r - RING_THICK / 2f <= far) {
                    if (p.isInvincible()) {
                        r.hit = true;            // ditembus dengan dash: cincin ini tidak bisa melukai lagi
                    } else {
                        r.hit = true;
                        p.takeDamage(18);
                    }
                }
            }
            if (r.r > RING_MAX_R) rings.remove(i);
        }
    }

    // ======================= Nyawa & damage =======================

    @Override
    public boolean takeHit(float damage, boolean canBreakShield, float attackerX) {
        if (!isAlive() || fainting || !isAwake()) return fainting ? false : super.takeHit(damage, canBreakShield, attackerX);
        EnemyActionStrategy a = getCurrentAction();
        if (a instanceof BoxAction && ((BoxAction) a).isBoxed()) {
            return ((BoxAction) a).hitBox(damage, canBreakShield);
        }
        int floor = (lives - 1) * LIFE_HP;
        float mult = damageTakenMultiplier();
        if (mult > 0f && hp - damage * mult < floor) {
            damage = (hp - floor) / mult + 0.01f;     // satu pukulan tidak bisa melompati nyawa
        }
        boolean hit = super.takeHit(damage, canBreakShield, attackerX);
        if (hit && lives > 1 && hp <= floor && isAlive()) {
            hp = floor;
            loseLife();
        }
        return hit;
    }

    private void loseLife() {
        lives--;
        changeState(faintState);
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.BOSS_STAGGER);
        System.out.println("[BOSS] " + name + " lost a life! Lives left: " + lives);
    }

    /** Glacial Orb: kalau kena saat mendengkur = "brain freeze", dengkuran batal dan kantuk hilang. */
    @Override
    public void freeze(float duration) {
        if (fainting) return;
        EnemyActionStrategy a = getCurrentAction();
        if (a instanceof BoxAction && ((BoxAction) a).isBoxed()) return;
        if (a instanceof PurrAction && ((PurrAction) a).isPurring()) {
            drowsy = 0f;
            brainFreezeTimer = 1.6f;
            super.freeze(2.2f);
            System.out.println("[BOSS] BRAIN FREEZE! The purr is broken.");
            return;
        }
        super.freeze(Math.min(duration, 1.0f));
    }

    @Override
    protected boolean canShiftPhase() {
        return !fainting;
    }

    /** Pengali damage dari Cuteness Aura (dipakai {@link CutenessDefense}). */
    public float damageTakenMultiplier() {
        if (!isDistracted()) return STARE_DAMAGE_MULT;
        EnemyActionStrategy a = getCurrentAction();
        if (a instanceof BoxAction && ((BoxAction) a).isDizzy()) return DIZZY_DAMAGE_MULT;
        return 1f;
    }

    /** Teralihkan = tidak sedang menatap pemain = damage penuh. */
    public boolean isDistracted() {
        if (!isAwake() || fainting) return true;
        if (isStunnedOrFrozen()) return true;
        EnemyActionStrategy a = getCurrentAction();
        if (a instanceof CatAction) return ((CatAction) a).distracts();
        return false;
    }

    // ======================= Visual =======================

    private void updateVisuals() {
        float cx = getCenterX();
        float homeY = getGroundY() + SHADOW_HOME_Y;
        String st = getStateName();
        EnemyActionStrategy a = getCurrentAction();
        // default: duduk menatap, bayangan diam di dinding
        pose = Pose.STARE;
        shadowAnim = ShadowAnim.IDLE;
        shadowFrame = idleShadowFrame();
        shadowFacingRight = lastTarget == null || lastTarget.getX() + lastTarget.getWidth() / 2f >= cx;
        float targetX = cx, targetY = homeY;

        if (!isAwake()) {
            pose = Pose.SLEEP;
            shadowAnim = ShadowAnim.HIDDEN;
        } else if (fainting) {
            pose = faintTimer < FAINT_TIME ? Pose.FAINT : Pose.STARE;
            shadowAnim = faintTimer < FAINT_TIME ? ShadowAnim.HIDDEN : ShadowAnim.ROAR;
            shadowFrame = faintTimer < FAINT_TIME ? 0 : (faintTimer < FAINT_TIME + REVIVE_TIME * 0.5f ? 2 : 3);
        } else if ("Boss Intro".equals(st)) {
            pose = getStateTime() < 0.9f ? Pose.YAWN : Pose.STARE;
            shadowAnim = ShadowAnim.ROAR;
            shadowFrame = Math.min(5, (int) (getStateTime() / 0.27f));
        } else if ("Boss Phase Shift".equals(st)) {
            pose = Pose.STARE;
            shadowAnim = ShadowAnim.ROAR;
            shadowFrame = Math.min(4, 2 + (int) (getStateTime() / 0.3f));
        } else if (isStunnedOrFrozen()) {
            pose = isFrozen() ? Pose.STARE : Pose.DIZZY;
        } else if (a instanceof CatAction) {
            CatAction ca = (CatAction) a;
            ca.visuals();
            if (ca.shadowXOverride != null) targetX = ca.shadowXOverride;
            if (ca.shadowYOverride != null) targetY = ca.shadowYOverride;
        }
        // bayangan meluncur halus ke posisi tujuannya
        float k = (a instanceof LaserHuntAction && ((LaserHuntAction) a).isLeaping()) ? 1f : 0.18f;
        shadowX += (targetX - shadowX) * k;
        shadowY += (targetY - shadowY) * k;
        if (Math.abs(targetX - shadowX) < 0.5f) shadowX = targetX;
    }

    private int idleShadowFrame() {
        int n = ((int) (shadowTime / 0.42f)) % 6;     // ping-pong 0..3
        return n < 4 ? n : 6 - n;
    }

    /** Lama berada di state sekarang (untuk renderer). */
    public float getStateTime() {
        return stateTimer;
    }

    private float stateTimer;
    private String lastStateName = "";

    @Override
    public void changeState(EnemyState next) {
        super.changeState(next);
        stateTimer = 0f;
    }

    // stateTimer dimajukan lewat updateStatusEffects (dipanggil tiap frame oleh Enemy.update)
    @Override
    public void updateStatusEffects(float delta) {
        super.updateStatusEffects(delta);
        String now = getStateName();
        if (!now.equals(lastStateName)) {
            lastStateName = now;
            stateTimer = 0f;
        } else {
            stateTimer += delta;
        }
    }

    // ======================= Getter untuk GameScreen =======================

    public float getCenterX() { return getX() + getWidth() / 2f; }
    public float getSeatY() { return getGroundY() + SEAT_Y; }
    public int getLives() { return lives; }
    public boolean isFainting() { return fainting; }
    public float getFaintTime() { return faintTimer; }
    public Pose getPose() { return pose; }
    public float getCatTime() { return catTime; }
    /** Lama pose sekarang sudah tampil (mis. untuk animasi kardus pecah). */
    public float getPoseTime() { return poseTime; }
    public ShadowAnim getShadowAnim() { return shadowAnim; }
    public int getShadowFrame() { return shadowFrame; }
    public float getShadowX() { return shadowX; }
    public float getShadowY() { return shadowY; }
    public boolean isShadowFacingRight() { return shadowFacingRight; }
    public float getShadowScale() { return 1f + SHADOW_GROWTH * (LIVES - lives); }
    public boolean isLaserVisible() { return laserVisible; }
    public boolean isLaserLocked() { return laserLocked; }
    public float getLaserX() { return laserX; }
    public float getLaserY() { return laserY; }
    public List<FlyingProp> getFlyingProps() { return flyingProps; }
    public List<Claw> getClaws() { return claws; }
    public List<Ring> getRings() { return rings; }
    public float getRingCenterY() { return getGroundY() + RING_CENTER_Y; }
    public float getDarkness() { return darkness; }
    public float getDrowsy() { return drowsy; }
    public float getPlayerSleepTimer() { return playerSleepTimer; }
    public boolean isBrainFrozen() { return brainFreezeTimer > 0f; }

    public boolean isPropFlying(PropType t) {
        for (FlyingProp fp : flyingProps) if (fp.type == t) return true;
        return false;
    }

    /** Benda masih ada di atas altar (belum ditepis / sudah kembali). */
    public boolean isPropOnAltar(PropType t) {
        return !isPropFlying(t) && restock[t.ordinal()] <= 0f;
    }

    public boolean isBoxed() {
        EnemyActionStrategy a = getCurrentAction();
        return a instanceof BoxAction && ((BoxAction) a).isBoxed();
    }

    public int getBoxHp() {
        EnemyActionStrategy a = getCurrentAction();
        return a instanceof BoxAction ? ((BoxAction) a).boxHp : BOX_HP;
    }

    public boolean isWatchingForMovement() {
        EnemyActionStrategy a = getCurrentAction();
        return a instanceof StareAction && ((StareAction) a).getStage() == 1;
    }

    // ======================= Helper =======================

    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
    private static float dist(float ax, float ay, float bx, float by) {
        float dx = ax - bx, dy = ay - by;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }
    private static boolean overlapsPlayer(Player p, float x, float y, float w, float h) {
        return p.getX() < x + w && p.getX() + p.getWidth() > x && p.getY() < y + h && p.getY() + p.getHeight() > y;
    }

    private void spawnClaw(float x, float y, float fuse, int damage) {
        claws.add(new Claw(x, y, fuse, damage));
    }

    private void healWithinLife(float amount) {
        purrHealCarry += amount;
        int add = (int) purrHealCarry;
        if (add <= 0) return;
        purrHealCarry -= add;
        int cap = lives * LIFE_HP;
        hp = Math.min(cap, hp + add);
    }

    // ======================= Gerak =======================

    /** Kucingnya tidak pernah pindah dari altar. */
    public static class SitStill implements EnemyMovementStrategy {
        @Override
        public void move(Enemy self, Player target, float delta) { }
    }

    // ======================= Pingsan (kehilangan satu nyawa) =======================

    private class FaintState implements EnemyState {
        @Override
        public void enter(Enemy enemy) {
            fainting = true;
            faintTimer = 0f;
            setTelegraphing(false);
            clearAttackHitbox();
            extraAttackHitboxes.clear();
            laserVisible = false;
            darknessTarget = 0f;
            drowsy = 0f;
            claws.clear();
            rings.clear();
        }

        @Override
        public void update(Enemy enemy, Player player, float delta) {
            faintTimer += delta;
            if (faintTimer >= FAINT_TIME + REVIVE_TIME) {
                fainting = false;
                resumeCombat();
            }
        }

        @Override
        public void exit(Enemy enemy) { fainting = false; }

        @Override
        public String getName() { return STATE_FAINT; }
    }

    // ======================= Serangan =======================

    /** Dasar aksi bertahap milik kucing: durasi tiap tahap, progres, dan visual. */
    public abstract static class CatAction implements EnemyActionStrategy {
        protected final SuperMegaCrazyKillerBoss boss;
        private final float cooldown;
        protected int stage;
        protected float stageTime;
        protected Player target;
        Float shadowXOverride, shadowYOverride;

        CatAction(SuperMegaCrazyKillerBoss boss, float cooldown) {
            this.boss = boss;
            this.cooldown = cooldown;
        }

        public int getStage() { return stage; }
        public float getStageTime() { return stageTime; }
        public float getStageProgress() { return Math.min(1f, stageTime / Math.max(0.001f, stageDuration(stage))); }

        protected abstract float stageDuration(int s);
        protected abstract int stageCount();
        protected void onStageEnter(int s) { }
        protected void onStageUpdate(int s, float delta) { }
        /** true = kucing tidak menatap pemain (damage penuh). */
        protected abstract boolean distracts();
        /** Isi pose kucing & bayangan untuk frame ini. */
        protected abstract void visuals();

        protected void jumpTo(int s) {
            stage = s;
            stageTime = 0f;
            onStageEnter(s);
        }

        @Override public boolean isInRange(Enemy self, Player t) { return true; }
        @Override public float getCooldown() { return cooldown; }

        @Override
        public void begin(Enemy self, Player t) {
            target = t;
            stage = 0;
            stageTime = 0f;
            shadowXOverride = null;
            shadowYOverride = null;
            onStageEnter(0);
        }

        @Override
        public boolean update(Enemy self, Player t, float delta) {
            target = t;
            stageTime += delta;
            onStageUpdate(stage, delta);
            while (stage < stageCount() && stageTime >= stageDuration(stage)) {
                stageTime -= stageDuration(stage);
                stage++;
                if (stage < stageCount()) onStageEnter(stage);
            }
            if (stage >= stageCount()) {
                stage = stageCount() - 1;
                stageTime = stageDuration(stage);
                return true;
            }
            return false;
        }

        @Override
        public void end(Enemy self) {
            shadowXOverride = null;
            shadowYOverride = null;
            self.getExtraAttackHitboxes().clear();
            self.setTelegraphing(false);
        }

        protected void pose(Pose p) { boss.pose = p; }
        protected void shadow(ShadowAnim a, int frame) { boss.shadowAnim = a; boss.shadowFrame = frame; }
        protected void shadowFacing(boolean right) { boss.shadowFacingRight = right; }
        protected float playerCenterX() { return target.getX() + target.getWidth() / 2f; }
    }

    /**
     * Laser Hunt: titik laser merah muncul dan mengejar pemain (lebih lambat dari lari pemain).
     * Kucing terpaku pada titiknya (TERALIHKAN, damage penuh). Titik berhenti & berkedip, lalu
     * bayangan menerkam titik itu. Tiap terkaman = 6 tahap: 0 muncul, 1 kejar, 2 kunci, 3 lompat, 4 cakar, 5 pulih.
     */
    public static class LaserHuntAction extends CatAction {
        private final int pounces;
        private float leapFromX;
        private boolean struck;

        public LaserHuntAction(SuperMegaCrazyKillerBoss boss, int pounces) {
            super(boss, 3f);
            this.pounces = pounces;
        }

        @Override protected int stageCount() { return pounces * 6; }

        @Override
        protected float stageDuration(int s) {
            int local = s % 6;
            boolean first = s < 6;
            switch (local) {
                case 0: return first ? 0.5f : 0.15f;
                case 1: return first ? 2.2f : 1.3f;
                case 2: return 0.45f;
                case 3: return 0.3f;
                case 4: return 0.2f;
                default: return s == stageCount() - 1 ? 0.55f : 0.25f;
            }
        }

        public boolean isLeaping() { return stage % 6 == 3; }
        public int getPounceIndex() { return stage / 6; }

        @Override
        protected void onStageEnter(int s) {
            int local = s % 6;
            if (s == 0) {
                boss.laserVisible = true;
                boss.laserX = boss.getCenterX();
                boss.laserY = boss.getGroundY();
            }
            boss.laserLocked = local == 2 || local == 3;
            if (local == 3) {
                leapFromX = boss.shadowX;
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_DASH);
            }
            if (local == 4) struck = false;
            if (local == 5 && s == stageCount() - 1) boss.laserVisible = false;
        }

        @Override
        protected void onStageUpdate(int s, float delta) {
            int local = s % 6;
            float tx = playerCenterX();
            float ty = target.getY();
            if (local == 0) {
                float p = getStageProgress();
                boss.laserX += (tx - boss.laserX) * Math.min(1f, delta * 4f * (0.4f + p));
                boss.laserY += (ty - boss.laserY) * Math.min(1f, delta * 4f);
            } else if (local == 1) {
                float dx = tx - boss.laserX, dy = ty - boss.laserY;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                float step = DOT_SPEED * delta;
                if (d <= step) { boss.laserX = tx; boss.laserY = ty; }
                else { boss.laserX += dx / d * step; boss.laserY += dy / d * step; }
            } else if (local == 4 && !struck && getStageTime() >= 0.04f) {
                struck = true;
                if (!target.isInvincible() && overlapsPlayer(target, boss.laserX - POUNCE_W / 2f, boss.laserY,
                        POUNCE_W, POUNCE_H)) {
                    target.takeDamage(20);
                }
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_MELEE);
            }
        }

        /** Posisi kaki bayangan supaya cakarnya tepat mendarat di titik laser. */
        private float strikeX() {
            boolean right = boss.laserX >= leapFromX;
            return boss.laserX - (right ? 1f : -1f) * 62f * boss.getShadowScale();
        }

        @Override
        protected boolean distracts() { return true; }

        @Override
        protected void visuals() {
            int local = stage % 6;
            pose(local == 4 ? Pose.SWAT : Pose.STARE);
            boolean right = boss.laserX >= (local >= 3 ? leapFromX : boss.shadowX);
            shadowFacing(right);
            switch (local) {
                case 0:
                case 1:
                    shadow(ShadowAnim.PAW, 0);
                    if (stage >= 6) { shadowXOverride = boss.shadowX; shadowYOverride = boss.shadowY; }
                    break;
                case 2:
                    shadow(ShadowAnim.PAW, getStageProgress() < 0.5f ? 0 : 1);   // goyang pantat
                    if (stage >= 6) { shadowXOverride = boss.shadowX; shadowYOverride = boss.shadowY; }
                    break;
                case 3: {
                    float p = getStageProgress();
                    shadow(ShadowAnim.PAW, 2);
                    shadowXOverride = leapFromX + (strikeX() - leapFromX) * p;
                    shadowYOverride = boss.laserY;
                    break;
                }
                case 4:
                    shadow(ShadowAnim.PAW, getStageProgress() < 0.4f ? 3 : 4);
                    shadowXOverride = strikeX();
                    shadowYOverride = boss.laserY;
                    break;
                default:
                    shadow(ShadowAnim.PAW, 5);
                    if (stage != stageCount() - 1) {
                        shadowXOverride = strikeX();
                        shadowYOverride = boss.laserY;
                    }
                    break;
            }
        }

        @Override
        public void end(Enemy self) {
            super.end(self);
            boss.laserVisible = false;
            boss.laserLocked = false;
        }
    }

    /**
     * Tail Sweep: bayangan mengibaskan ekor menyapu lantai ke arah pemain. Lompat!
     * Tahap: 0 ancang-ancang, 1 sapuan (hitbox rendah & panjang), 2 pulih; versi ganda menyapu sisi lain juga.
     */
    public static class TailSweepAction extends CatAction {
        private final boolean twice;
        private boolean sweepRight;
        private boolean hitThisSweep;

        public TailSweepAction(SuperMegaCrazyKillerBoss boss, boolean twice) {
            super(boss, 3f);
            this.twice = twice;
        }

        @Override protected int stageCount() { return twice ? 6 : 3; }

        @Override
        protected float stageDuration(int s) {
            switch (s % 3) {
                case 0: return s == 0 ? 0.75f : 0.45f;
                case 1: return 0.32f;
                default: return 0.45f;
            }
        }

        public boolean isSweepRight() { return sweepRight; }
        public boolean isSweeping() { return stage % 3 == 1; }

        @Override
        protected void onStageEnter(int s) {
            if (s == 0) sweepRight = playerCenterX() >= boss.getCenterX();
            if (s == 3) sweepRight = !sweepRight;
            if (s % 3 == 1) {
                hitThisSweep = false;
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_ATTACK);
            }
        }

        @Override
        protected void onStageUpdate(int s, float delta) {
            if (s % 3 != 1 || hitThisSweep) return;
            float reach = TAIL_REACH * boss.getShadowScale();
            float p = Math.min(1f, getStageProgress() * 1.6f);     // ekor menjalar keluar dari tubuh
            float cx = boss.getCenterX();
            float x0 = sweepRight ? cx : cx - reach * p;
            if (!target.isInvincible() && overlapsPlayer(target, x0, boss.getGroundY(), reach * p, TAIL_H)) {
                hitThisSweep = true;
                target.takeDamage(16);
            }
        }

        @Override protected boolean distracts() { return false; }

        @Override
        protected void visuals() {
            pose(Pose.STARE);
            shadowFacing(!sweepRight);      // ekor di belakang tubuh: menghadap berlawanan arah sapuan
            int local = stage % 3;
            float p = getStageProgress();
            if (local == 0) shadow(ShadowAnim.TAIL, p < 0.35f ? 0 : (p < 0.7f ? 1 : 2));
            else if (local == 1) shadow(ShadowAnim.TAIL, 3);
            else shadow(ShadowAnim.TAIL, p < 0.5f ? 4 : 5);
            shadowYOverride = boss.getGroundY();
        }
    }

    /**
     * Swat: kucing menepis benda di altar (lilin, cawan, lonceng) ke arah pemain.
     * Benda terlempar, memantul, lalu menggelinding. Tiap benda: 0 angkat tangan, 1 tepis, 2 jeda.
     */
    public static class SwatAction extends CatAction {
        private final int count;
        private int nextType;

        public SwatAction(SuperMegaCrazyKillerBoss boss, int count) {
            super(boss, 3.5f);
            this.count = count;
        }

        @Override protected int stageCount() { return count * 3; }

        @Override
        protected float stageDuration(int s) {
            switch (s % 3) {
                case 0: return s == 0 ? 0.45f : 0.3f;
                case 1: return 0.12f;
                default: return 0.38f;
            }
        }

        @Override
        protected void onStageEnter(int s) {
            if (s % 3 != 1) return;
            PropType t = pickProp();
            if (t == null) return;
            float dir = playerCenterX() >= boss.getCenterX() ? 1f : -1f;
            float x = boss.getCenterX() + t.slotX;
            float y = boss.getGroundY() + ALTAR_TOP_Y;
            boss.flyingProps.add(new FlyingProp(t, x, y, t.vx * dir, t.vy));
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_ATTACK);
        }

        private PropType pickProp() {
            PropType[] all = PropType.values();
            for (int i = 0; i < all.length; i++) {
                PropType t = all[(nextType + i) % all.length];
                if (boss.isPropOnAltar(t)) {
                    nextType = (t.ordinal() + 1) % all.length;
                    return t;
                }
            }
            return null;
        }

        @Override protected boolean distracts() { return false; }

        @Override
        protected void visuals() {
            int local = stage % 3;
            pose(local == 0 && getStageProgress() < 0.5f ? Pose.STARE : Pose.SWAT);
            shadow(ShadowAnim.PAW, local == 0 ? 1 : (local == 1 ? 3 : 5));
        }
    }

    /**
     * Yawn of the Void: kucing menguap (mata terpejam = TERALIHKAN), bayangannya mengaum dan
     * mengeluarkan cincin suara yang melebar ke segala arah. Cincin hanya bisa ditembus dengan dash
     * (Monk Dash punya i-frame lebih panjang). Tahap: 0 mulai menguap, 1 auman (cincin), 2 selesai.
     */
    public static class YawnAction extends CatAction {
        private final int ringCount;
        private int spawned;

        public YawnAction(SuperMegaCrazyKillerBoss boss, int ringCount) {
            super(boss, 6f);
            this.ringCount = ringCount;
        }

        @Override protected int stageCount() { return 3; }

        @Override
        protected float stageDuration(int s) {
            switch (s) {
                case 0: return 0.55f;
                case 1: return ringCount * 0.5f + 0.2f;
                default: return 0.5f;
            }
        }

        @Override
        protected void onStageEnter(int s) {
            if (s == 1) spawned = 0;
        }

        @Override
        protected void onStageUpdate(int s, float delta) {
            if (s != 1) return;
            while (spawned < ringCount && getStageTime() >= spawned * 0.5f) {
                Ring r = new Ring();
                r.r = 20f;
                boss.rings.add(r);
                spawned++;
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_SUMMON);
            }
        }

        @Override protected boolean distracts() { return true; }

        @Override
        protected void visuals() {
            pose(Pose.YAWN);
            if (stage == 0) shadow(ShadowAnim.ROAR, Math.min(2, (int) (getStageProgress() * 3f)));
            else if (stage == 1) shadow(ShadowAnim.ROAR, ((int) (getStageTime() / 0.25f)) % 2 == 0 ? 3 : 2);
            else shadow(ShadowAnim.ROAR, getStageProgress() < 0.5f ? 4 : 5);
        }
    }

    /**
     * Red Light Stare: mata kucing membesar, lalu ia MENGAWASI. Bergerak atau menyerang selama
     * diawasi = cakar bayangan langsung menembus dari bawah kaki pemain. Diam = aman.
     * Tahap: 0 peringatan, 1 mengawasi, 2 lepas.
     */
    public static class StareAction extends CatAction {
        private float lastX, lastY, moved;

        public StareAction(SuperMegaCrazyKillerBoss boss) {
            super(boss, 9f);
        }

        @Override protected int stageCount() { return 3; }

        @Override
        protected float stageDuration(int s) {
            switch (s) {
                case 0: return 0.75f;
                case 1: return 2.4f;
                default: return 0.35f;
            }
        }

        @Override
        protected void onStageEnter(int s) {
            if (s == 0) AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_FREEZE);
            if (s == 1) {
                lastX = target.getX();
                lastY = target.getY();
                moved = 0f;
            }
        }

        @Override
        protected void onStageUpdate(int s, float delta) {
            if (s != 1) return;
            moved += Math.abs(target.getX() - lastX) + Math.max(0f, target.getY() - lastY);
            lastX = target.getX();
            lastY = target.getY();
            boolean attacking = !target.getActiveHitboxes().isEmpty();
            if (moved > STARE_TOLERANCE || attacking) {
                boss.spawnClaw(playerCenterX(), target.getY(), 0.1f, 22);
                jumpTo(2);
            }
        }

        @Override protected boolean distracts() { return false; }

        @Override
        protected void visuals() {
            pose(Pose.STARE);
            shadow(ShadowAnim.IDLE, stage == 1 ? 2 : 1);   // seringai besar saat mengawasi
        }
    }

    /**
     * Lullaby Purr: kucing tidur mendengkur (TERALIHKAN) sambil memulihkan HP nyawa ini.
     * Pemain di dekatnya makin mengantuk; penuh = tertidur sebentar. Glacial Orb = brain freeze, dengkuran batal.
     * Tahap: 0 rebahan, 1 mendengkur, 2 bangun.
     */
    public static class PurrAction extends CatAction {
        public PurrAction(SuperMegaCrazyKillerBoss boss) {
            super(boss, 12f);
        }

        public boolean isPurring() { return stage == 1; }

        @Override protected int stageCount() { return 3; }

        @Override
        protected float stageDuration(int s) {
            switch (s) {
                case 0: return 0.5f;
                case 1: return 4.5f;
                default: return 0.4f;
            }
        }

        @Override
        protected void onStageUpdate(int s, float delta) {
            if (s != 1) return;
            float d = Math.abs(playerCenterX() - boss.getCenterX());
            if (d < PURR_RANGE) boss.drowsy += delta * 0.8f;
            else boss.drowsy = Math.max(0f, boss.drowsy - delta * 0.6f);
            if (boss.drowsy >= DROWSY_MAX) {
                boss.drowsy = 0f;
                boss.playerSleepTimer = SLEEP_TIME;
                target.applySlow(SLEEP_TIME, 0f);
                System.out.println("[BOSS] The purr put you to sleep...");
            }
            boss.healWithinLife(10f * delta);
        }

        @Override protected boolean distracts() { return true; }

        @Override
        protected void visuals() {
            pose(Pose.SLEEP);
            shadow(ShadowAnim.IDLE, 0);
        }
    }

    /**
     * Slow Blink: kucing berkedip pelan, layar gelap. Dalam gelap, bayangan menandai posisi pemain
     * beberapa kali; setelah terang, cakar menembus di semua tanda itu berurutan.
     * Tahap: 0 memejam, 1 gelap (menandai), 2 terang (cakar), 3 pulih.
     */
    public static class BlinkAction extends CatAction {
        private final int marks;
        private int placed;

        public BlinkAction(SuperMegaCrazyKillerBoss boss, int marks) {
            super(boss, 10f);
            this.marks = marks;
        }

        @Override protected int stageCount() { return 4; }

        @Override
        protected float stageDuration(int s) {
            switch (s) {
                case 0: return 0.35f;
                case 1: return 1.5f;
                case 2: return 0.25f * marks + 0.5f;
                default: return 0.3f;
            }
        }

        @Override
        protected void onStageEnter(int s) {
            if (s == 0) boss.darknessTarget = 0.88f;
            if (s == 1) placed = 0;
            if (s == 2) boss.darknessTarget = 0f;
        }

        @Override
        protected void onStageUpdate(int s, float delta) {
            if (s != 1) return;
            float every = 1.35f / marks;
            while (placed < marks && getStageTime() >= 0.1f + placed * every) {
                // cakar menembus setelah layar terang, berurutan sesuai urutan tanda
                float remaining = stageDuration(1) - getStageTime();
                float mx = playerCenterX();
                boolean dup = false;
                for (Claw c : boss.claws) {
                    if (Math.abs(c.x - mx) < 40f && Math.abs(c.y - target.getY()) < 30f) dup = true;
                }
                // pemain yang diam hanya ditandai sekali; cakar menembus 0.35 dtk setelah terang, berurutan
                if (!dup) boss.spawnClaw(mx, target.getY(), remaining + 0.35f + 0.25f * placed, 20);
                placed++;
            }
        }

        @Override protected boolean distracts() { return true; }

        @Override
        protected void visuals() {
            pose(stage <= 1 ? Pose.SLEEP : Pose.STARE);
            shadow(ShadowAnim.IDLE, 2);
        }

        @Override
        public void end(Enemy self) {
            super.end(self);
            boss.darknessTarget = 0f;
        }
    }

    /**
     * If I Fits I Sits: kucing masuk kardus. Kardus kebal terhadap serangan biasa ("bonk"), hanya
     * pecah oleh serangan pemecah perisai (Seismic Slam = 2, heavy = 1). Selama di kardus, cakar
     * muncul di bawah pemain. Kardus pecah = kucing pusing (damage 125%). Kalau tidak pecah,
     * kucing keluar sendiri dan pulih sedikit.
     * Tahap: 0 masuk, 1 di kardus, 2 kardus pecah, 3 pusing, 4 keluar sendiri.
     */
    public static class BoxAction extends CatAction {
        private static final float BOXED_TIME = 9f;
        int boxHp;
        private float clawTimer;
        private boolean broken;

        public BoxAction(SuperMegaCrazyKillerBoss boss) {
            super(boss, 22f);
        }

        public boolean isBoxed() { return stage <= 1; }
        public boolean isDizzy() { return stage == 3; }
        public boolean isBroken() { return broken; }
        public boolean isPeeking() { return stage == 1 && (getStageTime() % 2.4f) > 1.6f; }

        @Override protected int stageCount() { return 5; }

        @Override
        protected float stageDuration(int s) {
            switch (s) {
                case 0: return 0.45f;
                case 1: return BOXED_TIME;
                case 2: return 0.45f;
                case 3: return 3f;
                default: return 0.4f;
            }
        }

        @Override
        protected void onStageEnter(int s) {
            if (s == 0) {
                boxHp = BOX_HP;
                broken = false;
                clawTimer = 1.2f;
            }
            if (s == 2) {
                broken = true;
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.SHIELD_BREAK);
            }
            if (s == 3) boss.stateTimer = 0f;
        }

        @Override
        protected void onStageUpdate(int s, float delta) {
            if (s == 1) {
                clawTimer -= delta;
                if (clawTimer <= 0f) {
                    clawTimer = 2.0f;
                    boss.spawnClaw(playerCenterX(), target.getY(), 0.75f, 18);
                }
            }
        }

        /** Selesai di kardus tanpa dipecah: lewati tahap pecah & pusing. */
        @Override
        public boolean update(Enemy self, Player t, float delta) {
            if (stage == 1 && getStageTime() + delta >= BOXED_TIME) {
                boss.healWithinLife(40f);
                jumpTo(4);
                return false;
            }
            return super.update(self, t, delta);
        }

        boolean hitBox(float damage, boolean canBreakShield) {
            if (!canBreakShield) {
                if (boss.bonkCooldown <= 0f) {
                    boss.bonkCooldown = 0.3f;
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.SHIELD_BLOCK);
                    System.out.println("[BOSS] *bonk* The box is too sturdy. Try a Seismic Slam or a heavy attack!");
                }
                return false;
            }
            boxHp -= damage >= 40f ? 2 : 1;
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.HIT_ENEMY);
            if (boxHp <= 0) jumpTo(2);
            return true;
        }

        @Override protected boolean distracts() { return stage >= 2 && stage <= 3; }

        @Override
        protected void visuals() {
            switch (stage) {
                case 0: pose(Pose.BOX_PEEK); break;
                case 1: pose(isPeeking() ? Pose.BOX_PEEK : Pose.BOX_CLOSED); break;
                case 2: pose(Pose.BOX_BREAK); break;
                case 3: pose(Pose.DIZZY); break;
                default: pose(Pose.BOX_PEEK); break;
            }
            shadow(stage == 3 ? ShadowAnim.HIDDEN : ShadowAnim.IDLE, 3);
        }
    }

    /** Grooming: menjilat kaki. Tidak menyerang sama sekali: jendela damage penuh. */
    public static class GroomAction extends CatAction {
        public GroomAction(SuperMegaCrazyKillerBoss boss) {
            super(boss, 8f);
        }

        @Override protected int stageCount() { return 2; }
        @Override protected float stageDuration(int s) { return s == 0 ? 1.8f : 0.3f; }
        @Override protected boolean distracts() { return true; }

        @Override
        protected void visuals() {
            pose(stage == 0 ? Pose.LICK : Pose.STARE);
            shadow(ShadowAnim.IDLE, 0);
        }
    }

    // ======================= Strategy: Cuteness Aura =======================

    /** Strategy Pattern: damage dikali 0.2 saat kucing menatap pemain, penuh saat teralihkan. */
    public static class CutenessDefense implements DefenseStrategy {
        private final SuperMegaCrazyKillerBoss boss;

        public CutenessDefense(SuperMegaCrazyKillerBoss boss) {
            this.boss = boss;
        }

        @Override
        public float modifyDamage(float damage) {
            return damage * boss.damageTakenMultiplier();
        }

        @Override
        public void update(BossEnemy b, float delta) { }

        @Override
        public String getName() { return "Cuteness Aura"; }
    }
}
