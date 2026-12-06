package com.Blasphemeows.enemy;

import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.KeepDistanceMovement;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Overgrown Spire - Summoner.
 * Menjaga jarak (>=160 px) dan memanggil SporeMinion tiap 5 detik (maksimal 4 minion hidup sekaligus).
 * Minion dimasukkan ke daftar musuh aktif lewat queueSpawn(), sehingga bisa dilihat, diserang, dan dikalahkan
 * seperti musuh biasa.
 *
 * State : Reposition -> Summon -> Reposition
 * Strategy: KeepDistanceMovement + SummonAction
 */
public class SporeSummoner extends Enemy {
    private static final int MAX_MINIONS = 4;
    public static final String STATE_SUMMON = "Summoner Summon";
    private final List<SporeMinion> minions = new ArrayList<SporeMinion>();
    private final SummonAction summonAction;

    public SporeSummoner(float x, float y) {
        super("Spore Summoner", x, y, 32f, 52f, 85, 60f);

        ApproachState reposition = new ApproachState("Summoner Reposition", new KeepDistanceMovement(160f, 400f));
        this.summonAction = new SummonAction();
        reposition.addOption(summonAction, STATE_SUMMON);
        stateMachine.start(this, reposition);
    }

    public boolean isSummoning() {
        return STATE_SUMMON.equals(getStateName());
    }

    public boolean hasSummonedThisCast() {
        return isSummoning() && summonAction.hasSummoned();
    }

    public float getSummonProgress() {
        return isSummoning() ? summonAction.getProgress() : 0f;
    }

    private int aliveMinions() {
        for (int i = minions.size() - 1; i >= 0; i--) {
            if (!minions.get(i).isAlive()) minions.remove(i);
        }
        return minions.size();
    }

    private void spawnMinion() {
        if (aliveMinions() >= MAX_MINIONS) return;
        SporeMinion minion = new SporeMinion(x + (facingRight ? 24f : -24f), y);
        minions.add(minion);
        queueSpawn(minion);
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_SUMMON);
        System.out.println("[Spore Summoner] Summoned a toxic Spore Minion!");
    }

    public List<SporeMinion> getSpawnedMinions() {
        return minions;
    }

    private class SummonAction implements EnemyActionStrategy {
        private static final float WINDUP = 0.65f;
        private static final float RECOVERY = 0.35f;
        private float timer;
        private boolean summoned;

        @Override
        public boolean isInRange(Enemy self, Player target) {
            return aliveMinions() < MAX_MINIONS;
        }

        @Override
        public float getCooldown() {
            return 5.0f;
        }

        @Override
        public void begin(Enemy self, Player target) {
            timer = 0f;
            summoned = false;
            self.setTelegraphing(true);
        }

        @Override
        public boolean update(Enemy self, Player target, float delta) {
            timer += delta;
            if (!summoned && timer >= WINDUP) {
                summoned = true;
                self.setTelegraphing(false);
                spawnMinion();
            }
            return summoned && timer >= WINDUP + RECOVERY;
        }

        @Override
        public void end(Enemy self) {
            self.setTelegraphing(false);
        }

        boolean hasSummoned() {
            return summoned;
        }

        float getProgress() {
            return Math.min(1f, timer / (WINDUP + RECOVERY));
        }
    }
}
