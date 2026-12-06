package com.Blasphemeows.enemy.boss;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.enemy.ai.BossPhase;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.EnemyMovementStrategy;
import com.Blasphemeows.enemy.ai.EnemyState;
import com.Blasphemeows.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Regional Boss - Ashen Foundry: The Anvil Warden.
 * Pandai besi raksasa dengan tungku di perutnya. Saat kalah, inti tungkunya (Forge Core) jatuh dan
 * harus diambil pemain untuk membuka Seismic Slam.
 *
 * Phase 1 (HP 100-55%): Anvil Strike (ayun, ayun balik, hantam), Slag Mines, Tempering Guard
 * Phase 2 (HP 55-20%) : +15% cepat, Furnace Vacuum (tarik lalu meledak), Anvil Rhythm (lompat tepat ketukan)
 * Phase 3 (HP < 20%)  : Meltdown: +25% cepat, panas 1,5x, jejak api, ritme 4 ketukan, tarikan lebih kuat
 *
 * Mekanik khas (tidak ada di boss lain):
 *  - Slag Mines   : ingot tertancap lalu meledak belakangan; hantaman palu memicunya lebih awal.
 *  - Tempering Guard: memukulnya saat bertahan = dibalas keras. Pemain harus menahan diri.
 *  - Furnace Vacuum : pemain DITARIK mendekat, harus melawan tarikan sebelum ledakan.
 *  - Anvil Rhythm   : getaran selebar arena, dihindari dengan melompat tepat ketukan.
 * Panas Tungku (heat 0-100): setiap serangan menambah panas.
 *   100 -> Overheat (1,2 dtk, mengaum) -> Overheated 7 dtk (damage +30%, cepat, langkahnya meninggalkan api)
 *       -> Cooling 4 dtk (berlutut, uap keluar, tidak menyerang, damage yang diterima x1,5) -> panas 0.
 *
 * Pattern: State (Overheat/Cooling), Strategy (DefenseStrategy, StompChaseMovement),
 * Composite-like timeline actions, Observer (event benturan untuk guncangan layar & VFX).
 */
public class AnvilWardenBoss extends BossEnemy {
    public static final String ANVIL_STRIKE = "Anvil Strike";
    public static final String SLAG_MINES = "Slag Mines";
    public static final String TEMPERING_GUARD = "Tempering Guard";
    public static final String FURNACE_VACUUM = "Furnace Vacuum";
    public static final String ANVIL_RHYTHM = "Anvil Rhythm";
    public static final String STATE_OVERHEAT = "Anvil Warden Overheat";
    public static final String STATE_COOLING = "Anvil Warden Cooling";

    public static final float OVERHEAT_TIME = 1.2f;
    public static final float OVERHEATED_TIME = 7f;
    public static final float COOLING_TIME = 4f;
    public static final float HEAT_MAX = 100f;

    /** Lama tiap frame walk (8 frame). Frame 0, 4, 7 = kaki menapak (ditahan lebih lama). */
    public static final float[] WALK_FRAME_TIMES = { 0.32f, 0.20f, 0.20f, 0.20f, 0.32f, 0.20f, 0.20f, 0.32f };
    private static final float[] WALK_SPEED_MULT = { 0.35f, 1.25f, 1.35f, 1.25f, 0.35f, 1.25f, 1.35f, 0.35f };

    private static final float TRIGGER_OFFSET = 340f;
    private static final float ARENA_OFFSET = 380f;

    private float heat;
    private float overheatedTimer;
    private float walkClock;
    private boolean walkedThisFrame;
    private int lastWalkFrame = -1;
    private float stepCooldown;
    private final EnemyState overheatState = new OverheatState();
    private final CoolingState coolingState = new CoolingState();

    /** Slag Mine: {x tengah, sisa waktu sampai mendarat, sisa sumbu, sudah meledak? (0/1), umur ledakan}. */
    private final List<float[]> mines = new ArrayList<float[]>();
    private final List<Hitbox> mineBlasts = new ArrayList<Hitbox>();
    public static final float MINE_FUSE = 2.4f;

    /** Api di lantai: {x, y, lebar, sisa waktu, jeda kena}. */
    private final List<float[]> firePatches = new ArrayList<float[]>();
    /** Event benturan untuk GameScreen: {x, y, kekuatan 0..1, jenis (0 debu langkah, 1 ledakan palu)}. */
    private final List<float[]> impactEvents = new ArrayList<float[]>();

    public AnvilWardenBoss(float x, float y) {
        super("The Anvil Warden", x, y, 90f, 140f, 1300, 70f, x - TRIGGER_OFFSET, x - ARENA_OFFSET);
        setPoise(260f, 1.6f);
        // Batas gerak di lantai datar arena (biar tidak terpancing ke tanjakan/lubang lava)
        this.leashMinX = x - LEASH_LEFT;
        this.leashMaxX = x + LEASH_RIGHT;

        AnvilStrikeAction strike = new AnvilStrikeAction(this);
        SlagMinesAction mines3 = new SlagMinesAction(this, 3);
        SlagMinesAction mines4 = new SlagMinesAction(this, 4);
        SlagMinesAction mines5 = new SlagMinesAction(this, 5);
        TemperingGuardAction guard = new TemperingGuardAction(this);
        FurnaceVacuumAction vacuum = new FurnaceVacuumAction(this, 165f);
        FurnaceVacuumAction vacuumStrong = new FurnaceVacuumAction(this, 185f);
        AnvilRhythmAction rhythm3 = new AnvilRhythmAction(this, 3, 0.42f, 0.3f);
        AnvilRhythmAction rhythm4 = new AnvilRhythmAction(this, 4, 0.32f, 0.26f);

        StompChaseMovement stomp = new StompChaseMovement(this, 95f);
        BossPhase phase1 = new BossPhase("Phase 1: The Forge Awakens", 1.0f, stomp, 0.7f, 1.1f)
                .add(ANVIL_STRIKE, strike, 4, 0f, 150f)
                .add(SLAG_MINES, mines3, 2, 120f, 650f)
                .add(TEMPERING_GUARD, guard, 2, 0f, 230f);
        BossPhase phase2 = new BossPhase("Phase 2: Molten Fury", 1.15f, stomp, 0.55f, 0.9f)
                .add(ANVIL_STRIKE, strike, 3, 0f, 150f)
                .add(SLAG_MINES, mines4, 2, 120f, 650f)
                .add(TEMPERING_GUARD, guard, 2, 0f, 230f)
                .add(FURNACE_VACUUM, vacuum, 2, 60f, 520f)
                .add(ANVIL_RHYTHM, rhythm3, 2, 0f, 390f);
        BossPhase phase3 = new BossPhase("Phase 3: Meltdown", 1.25f, stomp, 0.45f, 0.75f)
                .add(ANVIL_STRIKE, strike, 3, 0f, 150f)
                .add(SLAG_MINES, mines5, 2, 120f, 650f)
                .add(FURNACE_VACUUM, vacuumStrong, 2, 60f, 520f)
                .add(ANVIL_RHYTHM, rhythm4, 3, 0f, 390f)
                .add(TEMPERING_GUARD, guard, 1, 0f, 230f);

        addPhase(phase1, 1.0f);
        addPhase(phase2, 0.55f);
        addPhase(phase3, 0.2f);
        startEncounter();
    }

    private Player lastTarget;
    /** Jarak maksimum boss boleh berjalan ke kiri/kanan dari titik spawn-nya. */
    private static final float LEASH_LEFT = 600f;
    private static final float LEASH_RIGHT = 130f;
    private final float leashMinX;
    private final float leashMaxX;

    @Override
    public void update(float delta, Player player) {
        lastTarget = player;
        walkedThisFrame = false;
        super.update(delta, player);
        if (getX() < leashMinX) setX(leashMinX);
        if (getX() > leashMaxX) setX(leashMaxX);
        if (!isAlive()) {
            firePatches.clear();
            mines.clear();
            extraAttackHitboxes.removeAll(mineBlasts);
            mineBlasts.clear();
            return;
        }
        updateFirePatches(delta, player);
        updateMines(delta, player);
        if (stepCooldown > 0f) stepCooldown -= delta;

        if (overheatedTimer > 0f) {
            overheatedTimer -= delta;
            if (overheatedTimer <= 0f && isInCombatState() && !isStunnedOrFrozen()) {
                changeState(coolingState);
            } else if (overheatedTimer <= 0f) {
                overheatedTimer = 0.01f; // tunggu sampai serangan/stun selesai baru mendingin
            }
        } else if (!isOverheatOrCooling()) {
            // panas penuh: tunggu serangan selesai, lalu tungku meledak menyala
            if (heat >= HEAT_MAX && isInCombatState() && !isStunnedOrFrozen() && getCurrentAction() == null) {
                changeState(overheatState);
                return;
            }
            if (getCurrentAction() == null && heat < HEAT_MAX) heat = Math.max(0f, heat - 1.0f * delta);  // pelan-pelan dingin saat tidak menyerang


        }
    }

    // ================= Slag Mines =================

    void addMine(float cx, float landIn) {
        mines.add(new float[] { cx, landIn, MINE_FUSE, 0f, 0f });
    }

    /** Ledakkan ingot yang sudah tertancap dalam radius tertentu (dipicu hantaman palu). */
    void detonateMinesNear(float cx, float radius) {
        for (float[] m : mines) {
            if (m[1] <= 0f && m[3] == 0f && Math.abs(m[0] - cx) <= radius) m[2] = Math.min(m[2], 0.05f);
        }
    }

    /** Untuk renderer: {x, sisa waktu mendarat, sisa sumbu, meledak, umur ledakan}. */
    public List<float[]> getMines() {
        return mines;
    }

    private void updateMines(float delta, Player player) {
        for (int i = mines.size() - 1; i >= 0; i--) {
            float[] m = mines.get(i);
            if (m[1] > 0f) { m[1] -= delta; continue; }      // masih terbang
            if (m[3] == 0f) {
                m[2] -= delta;
                if (m[2] <= 0f) {
                    m[3] = 1f;
                    Hitbox blast = new Hitbox(m[0] - 38f, groundY, 76f, 60f, 18f * damageMult(), 0.01f, 0.15f, 0.01f, false);
                    blast.update(0.02f);
                    if (blast.overlaps(player.getX(), player.getY(), player.getWidth(), player.getHeight())) {
                        player.takeDamage((int) blast.getDamage());
                    }
                    impactEvents.add(new float[] { m[0], groundY, 0.45f, 1f });
                    if (getPhaseIndex() >= 2) addFirePatch(m[0], 46f, 2.5f);
                }
            } else {
                m[4] += delta;
                if (m[4] > 0.4f) mines.remove(i);
            }
        }
    }

    // ================= Counter =================

    @Override
    public boolean takeHit(float damage, boolean canBreakShield, float attackerX) {
        EnemyActionStrategy a = getCurrentAction();
        if (a instanceof TemperingGuardAction && ((TemperingGuardAction) a).isGuarding() && !isInvulnerable()) {
            // bertahan: damage ditahan 70%, lalu langsung membalas
            boolean hit = super.takeHit(damage * 0.3f, canBreakShield, attackerX);
            ((TemperingGuardAction) a).onHitWhileGuarding(lastTarget);
            return hit;
        }
        return super.takeHit(damage, canBreakShield, attackerX);
    }

    // ================= Panas =================

    void addHeat(float amount) {
        if (overheatedTimer > 0f || isOverheatOrCooling()) return;
        float mult = getPhaseIndex() >= 2 ? 1.5f : 1f;
        heat = Math.min(HEAT_MAX, heat + amount * mult);
    }

    public float getHeatRatio() {
        if (overheatedTimer > 0f || STATE_OVERHEAT.equals(getStateName())) return 1f;
        if (STATE_COOLING.equals(getStateName())) return Math.max(0f, 1f - coolingState.timer / COOLING_TIME);
        return heat / HEAT_MAX;
    }

    public boolean isOverheated() {
        return overheatedTimer > 0f;
    }

    public boolean isOverheatOrCooling() {
        String s = getStateName();
        return STATE_OVERHEAT.equals(s) || STATE_COOLING.equals(s);
    }

    public boolean isCooling() {
        return STATE_COOLING.equals(getStateName());
    }

    public float getStateTime() {
        if (STATE_COOLING.equals(getStateName())) return coolingState.timer;
        if (STATE_OVERHEAT.equals(getStateName())) return ((OverheatState) overheatState).timer;
        return 0f;
    }

    /** Damage serangan naik 30% saat overheated, 20% di fase Meltdown. */
    float damageMult() {
        float m = overheatedTimer > 0f ? 1.3f : 1f;
        if (getPhaseIndex() >= 2) m *= 1.2f;
        return m;
    }

    private boolean leavesFireTrail() {
        return overheatedTimer > 0f || getPhaseIndex() >= 2;
    }

    @Override
    protected boolean canShiftPhase() {
        return !isOverheatOrCooling();
    }

    // ================= Langkah & event =================

    /** Dipanggil StompChaseMovement: maju mengikuti irama langkah, menapak = debu + (bila panas) api. */
    void stepWalk(float delta, float dir) {
        walkedThisFrame = true;
        walkClock += delta;
        int f = getWalkFrame();
        moveX(dir * moveSpeed * WALK_SPEED_MULT[f] * delta);
        boolean planted = f == 0 || f == 4 || f == 7;
        if (planted && f != lastWalkFrame && stepCooldown <= 0f) {
            stepCooldown = 0.25f;
            float footX = x + width / 2f + (f == 4 ? 22f : -22f) * (facingRight ? 1f : -1f);
            impactEvents.add(new float[] { footX, groundY, 0.25f, 0f });
            if (leavesFireTrail()) addFirePatch(footX, 46f, 3.0f);
        }
        lastWalkFrame = f;
    }

    public int getWalkFrame() {
        float total = 0f;
        for (float t : WALK_FRAME_TIMES) total += t;
        float t = walkClock % total;
        for (int i = 0; i < WALK_FRAME_TIMES.length; i++) {
            if (t < WALK_FRAME_TIMES[i]) return i;
            t -= WALK_FRAME_TIMES[i];
        }
        return 0;
    }

    /** True bila boss sedang melangkah di frame ini (untuk memilih animasi walk). */
    public boolean isWalking() {
        return walkedThisFrame;
    }

    void advanceWalkClock(float delta) {
        walkClock += delta;
    }

    void emitImpact(float ix, float iy, float strength, int kind) {
        impactEvents.add(new float[] { ix, iy, strength, kind });
    }

    /** Diambil GameScreen tiap frame: guncangan layar, debu, dan ledakan percikan. */
    public void drainImpactEvents(List<float[]> out) {
        out.addAll(impactEvents);
        impactEvents.clear();
    }

    void addFirePatch(float cx, float w, float life) {
        firePatches.add(new float[] { cx - w / 2f, groundY, w, life, 0f, life });
    }

    /** Api di lantai: {x, y, lebar, sisa waktu, jeda kena, umur total}. */
    public List<float[]> getFirePatches() {
        return firePatches;
    }

    private void updateFirePatches(float delta, Player player) {
        for (int i = firePatches.size() - 1; i >= 0; i--) {
            float[] f = firePatches.get(i);
            f[3] -= delta;
            if (f[4] > 0f) f[4] -= delta;
            if (f[3] <= 0f) {
                firePatches.remove(i);
                continue;
            }
            boolean burning = f[5] - f[3] > 0.2f && f[3] > 0.35f;   // menyala penuh, bukan saat muncul/padam
            boolean touching = player.getX() + player.getWidth() > f[0] && player.getX() < f[0] + f[2]
                    && player.getY() <= f[1] + 18f;
            if (burning && touching && f[4] <= 0f) {
                f[4] = 0.7f;
                player.takeDamage(6);
            }
        }
    }

    // ================= State khusus =================

    /** Tungku meledak menyala: mengaum 1,2 dtk, lalu bertarung dalam kondisi overheated. */
    private class OverheatState implements EnemyState {
        float timer;

        @Override
        public void enter(Enemy enemy) {
            timer = 0f;
            setTelegraphing(true);
            clearAttackHitbox();
            extraAttackHitboxes.clear();
            emitImpact(x + width / 2f, groundY, 0.6f, 2);
            System.out.println("[BOSS] The Anvil Warden OVERHEATS!");
        }

        @Override
        public void update(Enemy enemy, Player player, float delta) {
            timer += delta;
            if (timer >= OVERHEAT_TIME) {
                heat = 0f;
                overheatedTimer = OVERHEATED_TIME;
                setTelegraphing(false);
                resumeCombat();
            }
        }

        @Override public void exit(Enemy enemy) { setTelegraphing(false); }
        @Override public String getName() { return STATE_OVERHEAT; }
    }

    /** Mendinginkan diri: berlutut, uap keluar, tidak menyerang, menerima damage x1,5. */
    private class CoolingState implements EnemyState {
        float timer;

        @Override
        public void enter(Enemy enemy) {
            timer = 0f;
            overheatedTimer = 0f;
            heat = 0f;
            clearAttackHitbox();
            extraAttackHitboxes.clear();
            setDefenseStrategy(new VulnerableDefense(1.5f));
            System.out.println("[BOSS] The Anvil Warden is cooling down. Strike now!");
        }

        @Override
        public void update(Enemy enemy, Player player, float delta) {
            timer += delta;
            if (timer >= COOLING_TIME) {
                setDefenseStrategy(new NormalDefense());
                resumeCombat();
            }
        }

        @Override public void exit(Enemy enemy) { setDefenseStrategy(new NormalDefense()); }
        @Override public String getName() { return STATE_COOLING; }
    }

    // ================= Gerak =================

    /** Mengejar dengan langkah berat: kecepatan naik-turun mengikuti frame walk supaya kaki tidak meluncur. */
    public static class StompChaseMovement implements EnemyMovementStrategy {
        private final AnvilWardenBoss boss;
        private final float stopDistance;

        public StompChaseMovement(AnvilWardenBoss boss, float stopDistance) {
            this.boss = boss;
            this.stopDistance = stopDistance;
        }

        @Override
        public void move(Enemy self, Player target, float delta) {
            float dist = Math.abs(target.getX() - self.getX());
            if (dist > stopDistance) boss.stepWalk(delta, self.isFacingRight() ? 1f : -1f);
        }
    }


    // ================= Serangan (timeline, dipakai renderer untuk memilih frame) =================

    /** Dasar aksi bertahap: daftar tahap dengan durasi, tahap aktif, dan progres. */
    public abstract static class StagedAction implements EnemyActionStrategy {
        protected final AnvilWardenBoss boss;
        private final float[] durations;
        protected int stage;
        protected float stageTime;
        protected final List<Hitbox> boxes = new ArrayList<Hitbox>();
        private final List<Boolean> hitDone = new ArrayList<Boolean>();

        StagedAction(AnvilWardenBoss boss, float... durations) {
            this.boss = boss;
            this.durations = durations;
        }

        public int getStage() { return stage; }
        public float getStageProgress() { return Math.min(1f, stageTime / Math.max(0.001f, stageDuration(stage))); }
        protected float stageDuration(int s) { return durations[s]; }
        protected int stageCount() { return durations.length; }

        /** Lompat langsung ke tahap tertentu (dipakai counter). */
        protected void jumpTo(int s, Player target) {
            stage = s;
            stageTime = 0f;
            onStageEnter(s, target);
        }

        @Override
        public void begin(Enemy self, Player target) {
            stage = 0;
            stageTime = 0f;
            clearBoxes(self);
            self.lockFacing(true);
            onStageEnter(0, target);
        }

        @Override
        public boolean update(Enemy self, Player target, float delta) {
            stageTime += delta;
            onStageUpdate(stage, target, delta);
            for (int i = 0; i < boxes.size(); i++) {
                Hitbox hb = boxes.get(i);
                hb.update(delta);
                if (!hitDone.get(i) && hb.isDamageActive()
                        && hb.overlaps(target.getX(), target.getY(), target.getWidth(), target.getHeight())) {
                    hitDone.set(i, Boolean.TRUE);
                    target.takeDamage((int) hb.getDamage());
                }
            }
            while (stage < stageCount() && stageTime >= stageDuration(stage)) {
                stageTime -= stageDuration(stage);
                stage++;
                if (stage < stageCount()) onStageEnter(stage, target);
            }
            if (stage >= stageCount()) {
                stage = stageCount() - 1;
                stageTime = stageDuration(stage);
                return true;
            }
            return false;
        }

        /** Hitbox langsung aktif selama {@code active} detik, relatif tengah-bawah boss (dx searah hadap). */
        protected Hitbox addBox(float dx, float dy, float w, float h, float damage, float active) {
            float dir = boss.isFacingRight() ? 1f : -1f;
            float cx = boss.getX() + boss.getWidth() / 2f + dx * dir;
            Hitbox hb = new Hitbox(cx - w / 2f, boss.getGroundY() + dy, w, h, damage * boss.damageMult(),
                    0.01f, active, 0.01f, false);
            boxes.add(hb);
            hitDone.add(Boolean.FALSE);
            boss.getExtraAttackHitboxes().add(hb);
            return hb;
        }

        protected void clearBoxes(Enemy self) {
            self.getExtraAttackHitboxes().removeAll(boxes);
            boxes.clear();
            hitDone.clear();
        }

        public List<Hitbox> getBoxes() { return boxes; }

        protected abstract void onStageEnter(int stage, Player target);
        protected void onStageUpdate(int stage, Player target, float delta) { }

        @Override
        public void end(Enemy self) {
            clearBoxes(self);
            self.lockFacing(false);
            self.setTelegraphing(false);
            self.setY(self.getGroundY());
        }
    }

    /**
     * Anvil Strike: ayunan ke depan -> ayunan BALIK ke belakang (menghukum pemain yang bersembunyi di
     * punggungnya) -> angkat palu -> hantam tanah. Hantaman meledakkan Slag Mine di dekatnya.
     * Tahap: 0 ancang-ancang, 1 ayunan 1, 2 jeda, 3 ayunan balik, 4 angkat, 5 hantam, 6 pulih.
     */
    public static class AnvilStrikeAction extends StagedAction {
        AnvilStrikeAction(AnvilWardenBoss boss) {
            super(boss, 0.55f, 0.14f, 0.16f, 0.14f, 0.45f, 0.15f, 0.75f);
        }

        @Override public boolean isInRange(Enemy self, Player target) { return Math.abs(target.getX() - self.getX()) <= 150f; }
        @Override public float getCooldown() { return 2.4f; }

        @Override
        protected void onStageEnter(int s, Player target) {
            switch (s) {
                case 0: boss.setTelegraphing(true); break;
                case 1: boss.setTelegraphing(false); addBox(62f, 40f, 90f, 80f, 16f, 0.14f); break;
                case 3: addBox(-62f, 40f, 95f, 80f, 14f, 0.14f); break;
                case 4: boss.setTelegraphing(true); break;
                case 5: {
                    boss.setTelegraphing(false);
                    addBox(70f, 0f, 100f, 55f, 26f, 0.15f);
                    float dir = boss.isFacingRight() ? 1f : -1f;
                    float hx = boss.getX() + boss.getWidth() / 2f + 82f * dir;
                    boss.emitImpact(hx, boss.getGroundY(), 0.8f, 1);
                    boss.detonateMinesNear(hx, 110f);
                    boss.addHeat(20f);
                    break;
                }
                default: break;
            }
        }

        @Override
        protected void onStageUpdate(int s, Player target, float delta) {
            if (s == 1 || s == 3) boss.moveX((boss.isFacingRight() ? 1f : -1f) * 70f * delta);
        }
    }

    /**
     * Slag Mines: hantam tanah, ingot pijar terlempar dan TERTANCAP di lantai. Ingot berkedip makin cepat
     * lalu meledak 2,4 dtk kemudian. Hantaman Anvil Strike di dekatnya meledakkannya lebih awal.
     * Pemain harus mengatur posisi, bukan sekadar menghindar sekali.
     */
    public static class SlagMinesAction extends StagedAction {
        private final int count;

        SlagMinesAction(AnvilWardenBoss boss, int count) {
            super(boss, 0.6f, 0.12f, 0.65f);
            this.count = count;
        }

        @Override public boolean isInRange(Enemy self, Player target) { return boss.mines.size() <= 2; }
        @Override public float getCooldown() { return 6.5f; }

        @Override
        protected void onStageEnter(int s, Player target) {
            if (s == 0) boss.setTelegraphing(true);
            if (s != 1) return;
            boss.setTelegraphing(false);
            float dir = boss.isFacingRight() ? 1f : -1f;
            float sx = boss.getX() + boss.getWidth() / 2f + 75f * dir;
            float sy = boss.getGroundY() + 30f;
            boss.emitImpact(sx, boss.getGroundY(), 0.6f, 1);
            float px = target.getX() + target.getWidth() / 2f;
            float half = (count - 1) / 2f;
            float g = -Projectile.GRAVITY;
            for (int i = 0; i < count; i++) {
                float tx = px + (i - half) * 85f;
                float vy = 320f + (i % 2) * 80f;
                float disc = vy * vy + 2f * g * (sy - boss.getGroundY());
                float flight = (vy + (float) Math.sqrt(Math.max(0f, disc))) / g;
                float vx = (tx - sx) / Math.max(0.3f, flight);
                boss.spawnProjectile(new Projectile(sx - 9f, sy, vx, vy, 10f * boss.damageMult(), flight + 0.2f, true,
                        Projectile.Type.IRON_CHUNK));
                boss.addMine(sx + vx * flight, flight);
            }
            boss.addHeat(16f);
        }
    }

    /**
     * Tempering Guard: mengangkat palu di atas kepala dan bertahan. Kalau pemain MEMUKULNYA saat bertahan,
     * ia langsung membalas dengan hantaman besar (counter). Kalau pemain sabar menunggu, hantamannya kecil
     * dan ia terbuka lama sesudahnya. Tahap: 0 angkat, 1 bertahan, 2 hantam, 3 pulih.
     */
    public static class TemperingGuardAction extends StagedAction {
        private boolean countered;

        TemperingGuardAction(AnvilWardenBoss boss) {
            super(boss, 0.35f, 1.3f, 0.15f, 1.0f);
        }

        @Override public boolean isInRange(Enemy self, Player target) { return Math.abs(target.getX() - self.getX()) <= 230f; }
        @Override public float getCooldown() { return 8f; }

        @Override
        protected float stageDuration(int s) {
            if (s == 3) return countered ? 0.55f : 1.1f;
            return super.stageDuration(s);
        }

        public boolean isGuarding() { return stage == 1; }
        public boolean wasCountered() { return countered; }

        @Override
        public void begin(Enemy self, Player target) {
            countered = false;
            super.begin(self, target);
        }

        /** Dipanggil saat boss dipukul. Return true bila serangan itu memicu counter. */
        boolean onHitWhileGuarding(Player target) {
            if (stage != 1 || countered) return false;
            countered = true;
            boss.lockFacing(false);
            if (target != null) boss.setFacingRight(target.getX() > boss.getX());
            boss.lockFacing(true);
            jumpTo(2, target);
            return true;
        }

        @Override
        protected void onStageEnter(int s, Player target) {
            if (s == 0) boss.setTelegraphing(true);
            if (s == 1) boss.setTelegraphing(false);
            if (s == 2) {
                float dir = boss.isFacingRight() ? 1f : -1f;
                float cx = boss.getX() + boss.getWidth() / 2f;
                if (countered) {
                    addBox(55f, 0f, 200f, 90f, 30f, 0.18f);              // balasan: lebar & keras
                    boss.emitImpact(cx + 80f * dir, boss.getGroundY(), 1f, 1);
                    boss.addHeat(25f);
                } else {
                    addBox(70f, 0f, 100f, 55f, 20f, 0.15f);
                    boss.emitImpact(cx + 82f * dir, boss.getGroundY(), 0.6f, 1);
                    boss.addHeat(10f);
                }
                boss.detonateMinesNear(cx + 82f * dir, 110f);
            }
        }
    }

    /**
     * Furnace Vacuum: tungku menghirup udara dan MENARIK pemain mendekat (1,4 dtk), lalu meledak
     * ke segala arah di sekitar badannya. Pemain harus berjalan/dash melawan tarikan.
     * Tahap: 0 menghirup, 1 ledakan, 2 pulih.
     */
    public static class FurnaceVacuumAction extends StagedAction {
        public static final float RADIUS = 150f;
        private final float pull;

        FurnaceVacuumAction(AnvilWardenBoss boss, float pull) {
            super(boss, 1.4f, 0.22f, 0.7f);
            this.pull = pull;
        }

        @Override public boolean isInRange(Enemy self, Player target) { return Math.abs(target.getX() - self.getX()) <= 520f; }
        @Override public float getCooldown() { return 9f; }

        @Override
        protected void onStageEnter(int s, Player target) {
            if (s == 0) boss.setTelegraphing(true);
            if (s == 1) {
                boss.setTelegraphing(false);
                float cx = boss.getX() + boss.getWidth() / 2f;
                Hitbox hb = addBox(0f, 0f, RADIUS * 2f, 120f, 26f, 0.22f);
                hb.setPosition(cx - RADIUS, boss.getGroundY());
                boss.emitImpact(cx, boss.getGroundY() + 60f, 1f, 2);
                boss.addFirePatch(cx - 95f, 50f, 2.5f);
                boss.addFirePatch(cx + 95f, 50f, 2.5f);
                boss.addHeat(22f);
            }
        }

        @Override
        protected void onStageUpdate(int s, Player target, float delta) {
            if (s != 0) return;
            float cx = boss.getX() + boss.getWidth() / 2f;
            float pcx = target.getX() + target.getWidth() / 2f;
            float d = cx - pcx;
            if (Math.abs(d) > 30f && Math.abs(d) < 520f) {
                // tarikan makin kuat di akhir hirupan
                float strength = pull * (0.6f + 0.6f * getStageProgress());
                target.setX(target.getX() + Math.signum(d) * Math.min(Math.abs(d) - 30f, strength * delta));
            }
        }
    }

    /**
     * Anvil Rhythm: melompat kecil di tempat beberapa kali mengikuti ketukan. Setiap mendarat, getaran
     * menyapu SELURUH lantai di sekitar arena: pemain harus melompat tepat waktu, seperti lompat tali.
     * Tahap per ketukan: jongkok -> naik -> mendarat. Lalu pulih.
     */
    public static class AnvilRhythmAction extends StagedAction {
        public static final float TREMOR_RANGE = 430f;
        private final int beats;
        private final float crouch;
        private final float air;

        AnvilRhythmAction(AnvilWardenBoss boss, int beats, float crouch, float air) {
            super(boss, new float[] { 0f });
            this.beats = beats;
            this.crouch = crouch;
            this.air = air;
        }

        @Override public boolean isInRange(Enemy self, Player target) { return Math.abs(target.getX() - self.getX()) <= TREMOR_RANGE - 40f; }
        @Override public float getCooldown() { return 9f; }

        // tahap 3k = jongkok, 3k+1 = di udara, 3k+2 = mendarat; tahap terakhir = pulih
        @Override protected int stageCount() { return beats * 3 + 1; }

        @Override
        protected float stageDuration(int s) {
            if (s == beats * 3) return 0.7f;
            int k = s % 3;
            if (k == 0) return s == 0 ? crouch + 0.35f : crouch;   // ketukan pertama sedikit lebih lama (peringatan)
            if (k == 1) return air;
            return 0.12f;
        }

        public int getBeatPart() { return stage >= beats * 3 ? 3 : stage % 3; }
        public int getBeatIndex() { return Math.min(beats - 1, stage / 3); }
        public boolean isFinalBeat() { return getBeatIndex() == beats - 1; }

        @Override
        protected void onStageEnter(int s, Player target) {
            if (s == 0) boss.setTelegraphing(true);
            if (s < beats * 3 && s % 3 == 2) {
                boss.setTelegraphing(false);
                boss.setY(boss.getGroundY());
                float cx = boss.getX() + boss.getWidth() / 2f;
                // getaran rendah selebar arena: hanya mengenai yang menapak tanah
                Hitbox hb = addBox(0f, 0f, TREMOR_RANGE * 2f, 14f, 14f, 0.12f);
                hb.setPosition(cx - TREMOR_RANGE, boss.getGroundY());
                boss.emitImpact(cx, boss.getGroundY(), 0.9f, 3);
                boss.addHeat(8f);
            }
        }

        @Override
        protected void onStageUpdate(int s, Player target, float delta) {
            if (s < beats * 3 && s % 3 == 1) {
                float t = getStageProgress();
                boss.setY(boss.getGroundY() + 4f * 34f * t * (1f - t));
            }
        }
    }
}
