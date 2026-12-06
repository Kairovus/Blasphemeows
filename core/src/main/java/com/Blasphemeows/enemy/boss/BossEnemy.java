package com.Blasphemeows.enemy.boss;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.enemy.ai.BossCombatState;
import com.Blasphemeows.enemy.ai.BossPhase;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.EnemyState;
import com.Blasphemeows.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Kerangka umum regional boss.
 *
 * State : Dormant -> Intro -> Phase 1 -> (PhaseShift -> Phase 2 ...) ; mati = dikalahkan
 *  - Dormant   : diam di ujung arena sampai pemain melewati triggerX.
 *  - Intro     : mengaum sebentar, kebal. (Dinding arena opsional lewat LOCK_ARENA, default mati.)
 *  - Phase N   : BossCombatState dengan daftar serangan fase itu.
 *  - PhaseShift: transisi kebal saat HP turun melewati ambang fase berikutnya.
 * Poise: damage yang menumpuk sampai poiseMax membuat boss stagger (stun) sebentar.
 * Observer: BossObserver diberi tahu saat bangun, ganti fase, stagger, dan kalah.
 *
 * Subclass cukup mendaftarkan fase lewat addPhase() lalu memanggil startEncounter().
 */
public abstract class BossEnemy extends Enemy {
    private static final float INTRO_DURATION = 1.6f;
    private static final float PHASE_SHIFT_DURATION = 1.2f;

    private final float triggerX;
    private final float arenaLeftX;
    private final List<BossCombatState> combatStates = new ArrayList<BossCombatState>();
    private final List<Float> phaseThresholds = new ArrayList<Float>();
    private final List<BossObserver> observers = new ArrayList<BossObserver>();
    protected final Random random = new Random();

    private int phaseIndex = -1;
    private boolean awake;
    private boolean invulnerable = true;
    private boolean defeatNotified;
    private float poiseDamage;
    private float poiseMax = 180f;
    private float staggerDuration = 1.5f;
    // Strategy Pattern: cara boss menerima damage (normal / tertanam / rentan)
    private DefenseStrategy defense = new NormalDefense();

    private final EnemyState dormantState = new DormantState();
    private final EnemyState introState = new TimedState("Boss Intro", INTRO_DURATION);
    private final EnemyState phaseShiftState = new TimedState("Boss Phase Shift", PHASE_SHIFT_DURATION);

    protected BossEnemy(String name, float x, float y, float width, float height, int maxHp, float moveSpeed,
                        float triggerX, float arenaLeftX) {
        super(name, x, y, width, height, maxHp, moveSpeed);
        this.triggerX = triggerX;
        this.arenaLeftX = arenaLeftX;
        this.scoreType = com.Blasphemeows.score.EnemyScoreType.REGIONAL_BOSS;
        this.xpReward = 50;
        this.facingRight = false;
    }

    /**
     * Mendaftarkan satu fase. {@code hpFractionToEnter} = fase ini mulai saat HP <= nilai ini
     * (fase pertama pakai 1.0).
     */
    protected void addPhase(BossPhase phase, float hpFractionToEnter) {
        combatStates.add(new BossCombatState(phase, random));
        phaseThresholds.add(hpFractionToEnter);
    }

    protected void setPoise(float poiseMax, float staggerDuration) {
        this.poiseMax = poiseMax;
        this.staggerDuration = staggerDuration;
    }

    /** Subclass bisa menahan pergantian fase sementara (mis. saat sedang tertanam). */
    protected boolean canShiftPhase() {
        return true;
    }

    /** Kembali ke state pertarungan fase yang sedang aktif (dipakai setelah state khusus selesai). */
    protected void resumeCombat() {
        if (phaseIndex >= 0) changeState(combatStates.get(phaseIndex));
    }

    protected int getPhaseIndex() {
        return phaseIndex;
    }

    protected boolean isInCombatState() {
        return stateMachine.getCurrentState() instanceof BossCombatState;
    }

    public void setDefenseStrategy(DefenseStrategy defense) {
        this.defense = defense != null ? defense : new NormalDefense();
    }

    public DefenseStrategy getDefenseStrategy() {
        return defense;
    }

    /** Memulihkan HP (dipakai regenerasi saat tertanam). */
    public void heal(int amount) {
        if (isAlive()) hp = Math.min(maxHp, hp + amount);
    }

    protected void startEncounter() {
        stateMachine.start(this, dormantState);
    }

    public void addObserver(BossObserver observer) {
        if (observer != null && !observers.contains(observer)) observers.add(observer);
    }

    @Override
    public void update(float delta, Player player) {
        super.update(delta, player);
        if (!isAlive()) {
            notifyDefeated();
            return;
        }
        // Ganti fase saat HP melewati ambang fase berikutnya
        int next = phaseIndex + 1;
        defense.update(this, delta);
        if (awake && !invulnerable && canShiftPhase() && next < combatStates.size()
                && (float) hp / maxHp <= phaseThresholds.get(next)) {
            phaseIndex = next;
            invulnerable = true;
            changeState(phaseShiftState);
            for (BossObserver o : observers) {
                o.onBossPhaseChanged(this, phaseIndex + 1, combatStates.get(phaseIndex).getPhase().getName());
            }
            System.out.println("[BOSS] " + name + " enters " + combatStates.get(phaseIndex).getPhase().getName());
        }
    }

    @Override
    public boolean takeHit(float damage, boolean canBreakShield, float attackerX) {
        if (!isAlive()) return false;
        if (invulnerable) {
            System.out.println("[BOSS] " + name + " is invulnerable right now.");
            return false;
        }
        damage = defense.modifyDamage(damage);
        boolean hit = super.takeHit(damage, canBreakShield, attackerX);
        if (hit && isAlive()) {
            poiseDamage += damage;
            if (poiseDamage >= poiseMax) {
                poiseDamage = 0f;
                stun(staggerDuration);
                for (BossObserver o : observers) o.onBossStaggered(this);
                System.out.println("[BOSS] " + name + " is STAGGERED!");
            }
        }
        if (!isAlive()) notifyDefeated();
        return hit;
    }

    /** Stun/freeze membatalkan serangan yang berjalan, tapi boss tetap di fase pertarungannya. */
    @Override
    protected void onInterrupted(float delta) {
        setTelegraphing(false);
        lockFacing(false);
        EnemyState cur = stateMachine.getCurrentState();
        if (cur instanceof BossCombatState) {
            ((BossCombatState) cur).cancelAction(this);
        }
        clearAttackHitbox();
        extraAttackHitboxes.clear();
        if (y > groundY) y = Math.max(groundY, y - 400f * delta); // jatuh kalau sedang melompat
    }

    private void notifyDefeated() {
        if (defeatNotified) return;
        defeatNotified = true;
        extraAttackHitboxes.clear();
        clearAttackHitbox();
        for (BossObserver o : observers) o.onBossDefeated(this);
        System.out.println("[BOSS] " + name + " has been defeated!");
    }

    // ---- Info untuk GameScreen / HUD ----
    public boolean isAwake() { return awake; }
    public boolean isInvulnerable() { return invulnerable; }
    /**
     * Kunci arena dimatikan: pemain tidak dikurung saat melawan boss.
     * Ubah ke {@code awake && isAlive()} kalau suatu saat ingin dinding arena aktif lagi.
     */
    public static final boolean LOCK_ARENA = false;

    public boolean isArenaLocked() { return LOCK_ARENA && awake && isAlive(); }
    public float getArenaLeftX() { return arenaLeftX; }
    public float getTriggerX() { return triggerX; }
    public int getPhaseNumber() { return Math.max(1, phaseIndex + 1); }
    public String getPhaseName() {
        return phaseIndex >= 0 ? combatStates.get(phaseIndex).getPhase().getName() : "Dormant";
    }
    public float getPoiseRatio() { return poiseMax > 0f ? poiseDamage / poiseMax : 0f; }

    /** Aksi yang sedang dijalankan (null saat diam/jeda), untuk memilih animasi saat sprite sudah ada. */
    public EnemyActionStrategy getCurrentAction() {
        EnemyState cur = stateMachine.getCurrentState();
        return cur instanceof BossCombatState ? ((BossCombatState) cur).getCurrentAction() : null;
    }

    // ---- States khusus boss ----
    private class DormantState implements EnemyState {
        @Override public void enter(com.Blasphemeows.enemy.Enemy enemy) { invulnerable = true; }

        @Override
        public void update(com.Blasphemeows.enemy.Enemy enemy, Player player, float delta) {
            if (player.getX() >= triggerX) {
                awake = true;
                for (BossObserver o : observers) o.onBossAwakened(BossEnemy.this);
                System.out.println("[BOSS] " + name + " awakens!");
                changeState(introState);
            }
        }

        @Override public void exit(com.Blasphemeows.enemy.Enemy enemy) { }
        @Override public String getName() { return "Boss Dormant"; }
    }

    /** Jeda kebal (intro / ganti fase) dengan pose telegraph, lalu masuk ke fase aktif. */
    private class TimedState implements EnemyState {
        private final String stateName;
        private final float duration;
        private float timer;

        TimedState(String stateName, float duration) {
            this.stateName = stateName;
            this.duration = duration;
        }

        @Override
        public void enter(com.Blasphemeows.enemy.Enemy enemy) {
            timer = 0f;
            invulnerable = true;
            setTelegraphing(true);
            clearAttackHitbox();
            extraAttackHitboxes.clear();
        }

        @Override
        public void update(com.Blasphemeows.enemy.Enemy enemy, Player player, float delta) {
            timer += delta;
            if (timer >= duration) {
                if (phaseIndex < 0) {
                    phaseIndex = 0;
                    for (BossObserver o : observers) {
                        o.onBossPhaseChanged(BossEnemy.this, 1, combatStates.get(0).getPhase().getName());
                    }
                }
                invulnerable = false;
                changeState(combatStates.get(phaseIndex));
            }
        }

        @Override
        public void exit(com.Blasphemeows.enemy.Enemy enemy) {
            setTelegraphing(false);
        }

        @Override public String getName() { return stateName; }
    }
}
