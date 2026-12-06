package com.Blasphemeows.enemy.boss;

import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.enemy.RootNode;
import com.Blasphemeows.enemy.ai.BossPhase;
import com.Blasphemeows.enemy.ai.ChaseMovement;
import com.Blasphemeows.enemy.ai.ComboAction;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.EnemyState;
import com.Blasphemeows.enemy.ai.MeleeHitboxAction;
import com.Blasphemeows.enemy.ai.ProjectileAction;
import com.Blasphemeows.enemy.ai.RootSnareAction;
import com.Blasphemeows.enemy.ai.RootWaveAction;
import com.Blasphemeows.enemy.ai.ZoneBarrageAction;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Regional Boss - Overgrown Spire: Rootwarden.
 * Golem kayu tua penjaga menara. Di dadanya tertanam Frost Heart (Glacial Orb) yang ia pakai untuk
 * menembakkan es. Saat kalah, Frost Heart jatuh dan harus diambil pemain untuk membuka Glacial Orb.
 *
 * Phase 1 (HP 100-60%): Root Lash (2 sabetan), Thorn Line, Bramble Grab, Frost Shot
 * Phase 2 (HP 60-20%) : +20% cepat, Root Lash 3 sabetan, Frost Bloom (petak es), Falling Canopy, Thorn Line panjang
 * Phase 3 (HP < 20%)  : +25% cepat, Glacial Cataclysm (bola es berjajar dengan 1 celah), tanpa Take Root
 *
 * Take Root (di HP 80%, 60%, 40%, atau kalau pemain terlalu lama menempel):
 *   TakingRoot (1 dtk) -> Rooted (maks 10 dtk, damage -75%, HP pulih 1%/dtk, muncul Root Node)
 *     - semua Root Node hancur -> tercabut paksa: stagger 3 dtk + damage x1.5
 *     - waktu habis            -> tercabut sendiri, node layu
 */
public class RootwardenBoss extends BossEnemy {
    public static final String ROOT_LASH = "Rootwarden Root Lash";
    public static final String THORN_LINE = "Rootwarden Thorn Line";
    public static final String BRAMBLE_GRAB = "Rootwarden Bramble Grab";
    public static final String FROST_SHOT = "Rootwarden Frost Shot";
    public static final String FROST_BLOOM = "Rootwarden Frost Bloom";
    public static final String FALLING_CANOPY = "Rootwarden Falling Canopy";
    public static final String GLACIAL_CATACLYSM = "Rootwarden Glacial Cataclysm";
    public static final String STATE_TAKING_ROOT = "Rootwarden Taking Root";
    public static final String STATE_ROOTED = "Rootwarden Rooted";
    /** Lama animasi menanamkan diri (detik). */
    public static final float TAKE_ROOT_TIME = 1.0f;

    private static final float TRIGGER_OFFSET = 340f;
    private static final float ARENA_OFFSET = 380f;
    private static final float[] ROOT_THRESHOLDS = { 0.8f, 0.6f, 0.4f };
    private static final float ROOTED_MAX_TIME = 10f;
    private static final float VULNERABLE_TIME = 3f;
    private static final float CLINGY_TIME = 8f;        // pemain menempel selama ini -> Take Root
    private static final float CLINGY_DISTANCE = 100f;
    public static final float FROST_FIELD_TIME = 6f;

    private int nextRootThreshold;
    private float clingyTimer;
    private float clingyCooldown;
    private float vulnerableTimer;
    private final List<RootNode> nodes = new ArrayList<RootNode>();
    /** Petak es aktif: {x, y, lebar, tinggi, sisa waktu}. Pemain di atasnya melambat. */
    private final List<float[]> frostFields = new ArrayList<float[]>();

    private final EnemyState takingRootState = new TakingRootState();
    private final RootedState rootedState = new RootedState();

    private static final float LASH_W = 45f;
    private static final float LASH_H = 65f;
    private static final float LASH_Y = 40f;
    // Hantaman ke-3 (Ground Slam): kepalan + debu menjangkau ~60 px di depan badan, rendah di tanah
    private static final float SLAM_W = 60f;
    private static final float SLAM_H = 45f;

    public RootwardenBoss(float x, float y) {
        super("Rootwarden", x, y, 90f, 130f, 1100, 55f, x - TRIGGER_OFFSET, x - ARENA_OFFSET);
        setPoise(220f, 1.5f);

        // ---- Serangan ----
        // Hitbox sabetan disesuaikan dengan art Root Lash: kepalan + jejak sabetan
        // menjangkau ~35 px di depan badan, setinggi dada (40..105 px dari kaki).
        ComboAction rootLash2 = new ComboAction(2.2f,
                new MeleeHitboxAction(120f, 90f, 14f, LASH_W, LASH_H, LASH_Y, 0.45f, 0.12f, 0.20f, 0f, false).withLunge(120f),
                new MeleeHitboxAction(120f, 90f, 14f, LASH_W, LASH_H, LASH_Y, 0.35f, 0.12f, 0.45f, 0f, false).withLunge(120f));
        ComboAction rootLash3 = new ComboAction(2.2f,
                new MeleeHitboxAction(120f, 90f, 14f, LASH_W, LASH_H, LASH_Y, 0.40f, 0.12f, 0.15f, 0f, false).withLunge(120f),
                new MeleeHitboxAction(120f, 90f, 14f, LASH_W, LASH_H, LASH_Y, 0.30f, 0.12f, 0.15f, 0f, false).withLunge(120f),
                new MeleeHitboxAction(120f, 90f, 22f, SLAM_W, SLAM_H, 0f, 0.55f, 0.15f, 0.60f, 0f, false).withLunge(160f));
        RootWaveAction thornLine = new RootWaveAction(6, 55f, 30f, 0.12f, 0.6f, 0.35f, 0.2f, 0.2f, 14f,
                40f, 60f, 4.0f, 80f, 700f);
        RootWaveAction thornLineLong = new RootWaveAction(9, 55f, 30f, 0.10f, 0.5f, 0.30f, 0.2f, 0.2f, 16f,
                40f, 70f, 4.0f, 80f, 800f);
        RootSnareAction brambleGrab = new RootSnareAction(64f, 48f, 0.9f, 0.25f, 0.6f, 9.0f, 500f);
        // Frost Shot dilepas dari telapak tangan (sesuai art Frost Cast) dan dibidik ke pemain:
        // arah dikunci di 85% ancang-ancang, sudut maksimal 35 derajat naik/turun.
        ProjectileAction frostShot = new ProjectileAction(Projectile.Type.FROST_ORB, 170f, 12f, 4.0f, 85f,
                0.6f, 0.4f, 3.5f, 800f, false, 0f).withAim(35f, 0.85f, 40f);
        ZoneBarrageAction fallingCanopy = new ZoneBarrageAction(ZoneBarrageAction.Mode.RANDOM_AROUND_PLAYER,
                5, 0.2f, 0.5f, 0.9f, 0.15f, 0.2f, 14f, 40f, 220f, 160f, 7.0f, 900f);
        ZoneBarrageAction glacialCataclysm = new ZoneBarrageAction(ZoneBarrageAction.Mode.LINE_WITH_GAP,
                6, 0f, 0.8f, 1.1f, 0.2f, 0.3f, 20f, 60f, 220f, 200f, 8.0f, 900f);
        FrostBloomAction frostBloom = new FrostBloomAction();

        BossPhase phase1 = new BossPhase("Phase 1: The Old Warden", 1.0f, new ChaseMovement(80f), 0.6f, 1.0f)
                .add(ROOT_LASH, rootLash2, 3, 0f, 130f)
                .add(THORN_LINE, thornLine, 2, 80f, 700f)
                .add(BRAMBLE_GRAB, brambleGrab, 1, 0f, 500f)
                .add(FROST_SHOT, frostShot, 2, 150f, 800f);
        BossPhase phase2 = new BossPhase("Phase 2: Frost Bloom", 1.2f, new ChaseMovement(80f), 0.45f, 0.8f)
                .add(ROOT_LASH, rootLash3, 3, 0f, 140f)
                .add(THORN_LINE, thornLineLong, 2, 80f, 800f)
                .add(FROST_BLOOM, frostBloom, 2, 0f, 900f)
                .add(FALLING_CANOPY, fallingCanopy, 2, 0f, 900f)
                .add(FROST_SHOT, frostShot, 1, 150f, 800f);
        BossPhase phase3 = new BossPhase("Phase 3: Withering Heart", 1.25f, new ChaseMovement(80f), 0.4f, 0.7f)
                .add(ROOT_LASH, rootLash3, 3, 0f, 140f)
                .add(THORN_LINE, thornLineLong, 2, 80f, 800f)
                .add(GLACIAL_CATACLYSM, glacialCataclysm, 3, 0f, 900f)
                .add(FALLING_CANOPY, fallingCanopy, 1, 0f, 900f);

        addPhase(phase1, 1.0f);
        addPhase(phase2, 0.6f);
        addPhase(phase3, 0.2f);
        startEncounter();
    }

    @Override
    public void update(float delta, Player player) {
        super.update(delta, player);
        if (!isAlive()) {
            witherNodes();
            frostFields.clear();
            return;
        }
        updateFrostFields(delta, player);

        if (vulnerableTimer > 0f) {
            vulnerableTimer -= delta;
            if (vulnerableTimer <= 0f) setDefenseStrategy(new NormalDefense());
        }
        if (clingyCooldown > 0f) clingyCooldown -= delta;

        if (!isAwake() || isInvulnerable() || !isInCombatState() || isStunnedOrFrozen()) return;
        if (getPhaseIndex() >= 2) return; // fase 3: tidak bisa Take Root lagi

        // Take Root saat HP turun melewati 80% / 60% / 40%
        if (nextRootThreshold < ROOT_THRESHOLDS.length && (float) hp / maxHp <= ROOT_THRESHOLDS[nextRootThreshold]) {
            nextRootThreshold++;
            changeState(takingRootState);
            return;
        }
        // ... atau kalau pemain terlalu lama menempel
        if (Math.abs(player.getX() - x) < CLINGY_DISTANCE) {
            clingyTimer += delta;
            if (clingyTimer >= CLINGY_TIME && clingyCooldown <= 0f) {
                clingyTimer = 0f;
                clingyCooldown = 20f;
                changeState(takingRootState);
            }
        } else {
            clingyTimer = Math.max(0f, clingyTimer - delta);
        }
    }

    @Override
    protected boolean canShiftPhase() {
        return !isRootedOrRooting();
    }

    public boolean isRootedOrRooting() {
        String s = getStateName();
        return STATE_TAKING_ROOT.equals(s) || STATE_ROOTED.equals(s);
    }

    public boolean isRooted() {
        return STATE_ROOTED.equals(getStateName());
    }

    public boolean isVulnerable() {
        return vulnerableTimer > 0f;
    }

    /** Sisa waktu rentan/pusing setelah akarnya dicabut (untuk animasi). */
    public float getVulnerableTimeLeft() {
        return Math.max(0f, vulnerableTimer);
    }

    public List<RootNode> getRootNodes() {
        return nodes;
    }

    public List<float[]> getFrostFields() {
        return frostFields;
    }

    public float getRootedTimeLeft() {
        return isRooted() ? Math.max(0f, ROOTED_MAX_TIME - rootedState.timer) : 0f;
    }

    private void spawnNodes() {
        witherNodes();
        int count = getPhaseIndex() >= 1 ? 4 : 3;
        float cx = x + width / 2f;
        float[] offsets = { -170f, 170f, -320f, 320f };
        for (int i = 0; i < count; i++) {
            RootNode node = new RootNode(cx + offsets[i] - 14f, groundY);
            nodes.add(node);
            queueSpawn(node);
        }
    }

    private void witherNodes() {
        for (RootNode n : nodes) {
            if (n.isAlive()) n.wither();
        }
        nodes.clear();
    }

    private boolean allNodesDestroyed() {
        for (RootNode n : nodes) {
            if (n.isAlive()) return false;
        }
        return true;
    }

    private void updateFrostFields(float delta, Player player) {
        for (int i = frostFields.size() - 1; i >= 0; i--) {
            float[] f = frostFields.get(i);
            f[4] -= delta;
            if (f[4] <= 0f) {
                frostFields.remove(i);
                continue;
            }
            boolean onField = player.getX() + player.getWidth() > f[0] && player.getX() < f[0] + f[2]
                    && player.getY() <= f[1] + f[3] + 2f && player.getY() + player.getHeight() > f[1];
            if (onField) player.applySlow(0.25f, 0.45f);
        }
    }

    // ================= State khusus =================

    /** Berlutut dan menanamkan kaki ke tanah (1 detik, sudah mulai lebih tahan). */
    private class TakingRootState implements EnemyState {
        private float timer;

        @Override
        public void enter(Enemy enemy) {
            timer = 0f;
            setTelegraphing(true);
            setDefenseStrategy(new RootedDefense(0.5f, 0f));
            clearAttackHitbox();
            extraAttackHitboxes.clear();
            System.out.println("[BOSS] Rootwarden is taking root!");
        }

        @Override
        public void update(Enemy enemy, Player player, float delta) {
            timer += delta;
            if (timer >= TAKE_ROOT_TIME) changeState(rootedState);
        }

        @Override
        public void exit(Enemy enemy) {
            setTelegraphing(false);
        }

        @Override
        public String getName() {
            return STATE_TAKING_ROOT;
        }
    }

    /** Tertanam: tidak bergerak, damage -75%, HP pulih, menyerang dari tempat sampai node hancur / waktu habis. */
    private class RootedState implements EnemyState {
        private float timer;
        private EnemyActionStrategy current;
        private boolean started;
        private float shotTimer;
        private float spikeTimer;
        private final ProjectileAction rootedShot = new ProjectileAction(Projectile.Type.FROST_ORB, 190f, 12f,
                4.0f, 85f, 0.45f, 0.35f, 0f, 900f, false, 0f).withAim(35f, 0.85f, 0f);
        private final ZoneBarrageAction rootSpikes = new ZoneBarrageAction(ZoneBarrageAction.Mode.RANDOM_AROUND_PLAYER,
                3, 0.3f, 0.3f, 0.7f, 0.2f, 0.2f, 12f, 44f, 70f, 90f, 0f, 900f);

        @Override
        public void enter(Enemy enemy) {
            timer = 0f;
            current = null;
            started = false;
            shotTimer = 1.0f;
            spikeTimer = 3.0f;
            setDefenseStrategy(new RootedDefense(0.25f, 0.01f));
            spawnNodes();
            System.out.println("[BOSS] Rootwarden is ROOTED: damage -75%, regenerating. Destroy the Root Nodes!");
        }

        @Override
        public void update(Enemy enemy, Player player, float delta) {
            timer += delta;

            if (allNodesDestroyed()) {
                // Tercabut paksa: hukuman terbesar dalam pertarungan
                nodes.clear();
                setDefenseStrategy(new VulnerableDefense(1.5f));
                vulnerableTimer = VULNERABLE_TIME;
                resumeCombat();
                stun(VULNERABLE_TIME);
                System.out.println("[BOSS] Rootwarden is ripped from the ground! Vulnerable!");
                return;
            }
            if (timer >= ROOTED_MAX_TIME) {
                witherNodes();
                setDefenseStrategy(new NormalDefense());
                resumeCombat();
                System.out.println("[BOSS] Rootwarden uproots itself.");
                return;
            }

            // Menyerang dari tempat: Frost Shot berulang, sesekali duri akar di sekitar pemain
            if (current != null) {
                if (!started) {
                    started = true;
                    current.begin(enemy, player);
                }
                if (current.update(enemy, player, delta)) {
                    current.end(enemy);
                    current = null;
                }
                return;
            }
            shotTimer -= delta;
            spikeTimer -= delta;
            if (spikeTimer <= 0f) {
                spikeTimer = 4.0f;
                current = rootSpikes;
                started = false;
            } else if (shotTimer <= 0f) {
                shotTimer = 1.6f;
                current = rootedShot;
                started = false;
            }
        }

        @Override
        public void exit(Enemy enemy) {
            if (current != null && started) current.end(enemy);
            current = null;
            setTelegraphing(false);
        }

        @Override
        public String getName() {
            return STATE_ROOTED;
        }
    }

    /** Frost Bloom: Frost Heart ditanam ke tanah, muncul 3 petak es (6 dtk) yang memperlambat pemain. */
    /** Frost Bloom: 0.7 dtk ancang-ancang, lalu tanah di sekitar pemain membeku. */
    public class FrostBloomAction implements EnemyActionStrategy {
        public static final float WINDUP = 0.7f;
        public static final float TOTAL = 1.1f;
        private float timer;
        private boolean bloomed;

        /** Untuk animasi Frost Cast. */
        public float getElapsed() { return timer; }

        @Override
        public boolean isInRange(Enemy self, Player target) {
            return frostFields.isEmpty();
        }

        @Override
        public float getCooldown() {
            return 12f;
        }

        @Override
        public void begin(Enemy self, Player target) {
            timer = 0f;
            bloomed = false;
            self.setTelegraphing(true);
        }

        @Override
        public boolean update(Enemy self, Player target, float delta) {
            timer += delta;
            if (!bloomed && timer >= WINDUP) {
                bloomed = true;
                self.setTelegraphing(false);
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_FREEZE);
                float px = target.getX() + target.getWidth() / 2f;
                float[] offsets = { 0f, -170f, 170f };
                for (float off : offsets) {
                    frostFields.add(new float[] { px + off - 45f, groundY, 90f, 12f, FROST_FIELD_TIME });
                }
                System.out.println("[BOSS] Frost Bloom! The ground freezes.");
            }
            return bloomed && timer >= TOTAL;
        }

        @Override
        public void end(Enemy self) {
            self.setTelegraphing(false);
        }
    }
}
