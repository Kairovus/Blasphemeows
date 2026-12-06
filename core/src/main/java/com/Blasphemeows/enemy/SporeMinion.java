package com.Blasphemeows.enemy;

import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.ChaseMovement;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/**
 * Overgrown Spire - Minion.
 * Kecil, HP rendah, cepat. Mengejar pemain lalu meledak (8 damage) setelah telegraph 0,3 detik.
 * Minion yang meledak sendiri tidak memberi XP/skor.
 *
 * State : Swarm -> Detonate
 * Strategy: ChaseMovement + DetonateAction
 */
public class SporeMinion extends Enemy {
    public static final String STATE_DETONATE = "Minion Detonate";
    private final DetonateAction detonateAction;

    public SporeMinion(float x, float y) {
        super("Spore Minion", x, y, 20f, 20f, 25, 130f);
        this.xpReward = 1;
        this.scoreType = com.Blasphemeows.score.EnemyScoreType.MINION;

        ApproachState swarm = new ApproachState("Minion Swarm",
                new ChaseMovement(24f, ChaseMovement.SAME_PLATFORM_TOLERANCE));
        this.detonateAction = new DetonateAction();
        swarm.addOption(detonateAction, STATE_DETONATE);
        stateMachine.start(this, swarm);
    }

    public boolean isDetonating() {
        return STATE_DETONATE.equals(getStateName());
    }

    public float getDetonateProgress() {
        return isDetonating() ? detonateAction.getProgress() : 0f;
    }

    private static class DetonateAction implements EnemyActionStrategy {
        private static final float WINDUP = 0.3f;
        private float timer;

        @Override
        public boolean isInRange(Enemy self, Player target) {
            return Math.abs(target.getX() - self.getX()) <= 24f
                    && Math.abs(target.getY() - self.getY()) <= 48f;
        }

        @Override
        public float getCooldown() {
            return 0f;
        }

        @Override
        public void begin(Enemy self, Player target) {
            timer = 0f;
            self.setTelegraphing(true);
        }

        @Override
        public boolean update(Enemy self, Player target, float delta) {
            timer += delta;
            if (timer < WINDUP) return false;
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_EXPLODE);
            if (Math.abs(target.getX() - self.getX()) <= 40f && Math.abs(target.getY() - self.getY()) <= 36f) {
                target.takeDamage(8);
                System.out.println("[Spore Minion] Detonated on player for 8 damage!");
            }
            self.defeatWithoutReward();
            return true;
        }

        @Override
        public void end(Enemy self) {
            self.setTelegraphing(false);
        }

        float getProgress() {
            return Math.min(1f, timer / WINDUP);
        }
    }
}
