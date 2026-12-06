package com.Blasphemeows.enemy;

import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.KeepDistanceMovement;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/**
 * Overgrown Spire - Magic Caster.
 * Nature Wizard (dulu "Spire Pyromancer"): penyihir hutan bertopeng kayu yang melayang pelan di udara.
 * Menjaga jarak lalu melempar orb energi cyan-hijau yang meluncur ke arah posisi player.
 *
 * State : Reposition -> Cast Orb -> Reposition
 * Strategy: KeepDistanceMovement + CastOrbAction
 */
public class Pyromancer extends Enemy {
    private static final float HOVER_HEIGHT = 70f;
    private static final float BOB_AMPLITUDE = 6f;
    private static final float BOB_SPEED = 2.4f;

    private static final float KEEP_MIN = 150f;
    private static final float KEEP_MAX = 270f;
    private static final float CAST_RANGE = 420f;

    public static final float CHARGE_TIME = 0.6f;
    public static final float RECOVER_TIME = 0.35f;
    private static final float CAST_INTERVAL = 2.6f;
    private static final float ORB_SPEED = 190f;
    private static final float ORB_DAMAGE = 18f;
    private static final float ORB_LIFETIME = 3.5f;
    private static final float ORB_SPAWN_DX = 41f;
    private static final float ORB_SPAWN_DY = 7f;

    public static final String STATE_CAST = "Wizard Cast Orb";

    private final CastOrbAction castOrb;
    private float hoverTime = 0f;

    public Pyromancer(float x, float y) {
        super("Nature Wizard", x, y, 36f, 62f, 70, 60f);
        this.y = groundY + HOVER_HEIGHT;

        ApproachState reposition = new ApproachState("Wizard Reposition", new KeepDistanceMovement(KEEP_MIN, KEEP_MAX));
        this.castOrb = new CastOrbAction();
        reposition.addOption(castOrb, STATE_CAST);
        stateMachine.start(this, reposition);
    }

    @Override
    public void update(float delta, Player player) {
        if (isAlive()) {
            // Tetap melayang (naik-turun pelan) walau sedang stun / beku
            hoverTime += delta;
            y = groundY + HOVER_HEIGHT + (float) Math.sin(hoverTime * BOB_SPEED) * BOB_AMPLITUDE;
        }
        super.update(delta, player);
    }

    public boolean isCasting() {
        return STATE_CAST.equals(getStateName());
    }

    public boolean isCharging() {
        return isCasting() && !castOrb.hasFired();
    }

    public boolean isRecovering() {
        return isCasting() && castOrb.hasFired();
    }

    public float getChargeProgress() {
        return isCharging() ? castOrb.getChargeProgress() : 0f;
    }

    public float getRecoverProgress() {
        return isRecovering() ? castOrb.getRecoverProgress() : 0f;
    }

    private static final class CastOrbAction implements EnemyActionStrategy {
        private float timer;
        private boolean fired;

        @Override
        public boolean isInRange(Enemy self, Player target) {
            return Math.abs(target.getX() - self.getX()) < CAST_RANGE;
        }

        @Override
        public float getCooldown() {
            return CAST_INTERVAL;
        }

        @Override
        public void begin(Enemy self, Player target) {
            timer = 0f;
            fired = false;
            self.lockFacing(true);
            self.setTelegraphing(true);
        }

        @Override
        public boolean update(Enemy self, Player target, float delta) {
            timer += delta;
            if (!fired && timer >= CHARGE_TIME) {
                fired = true;
                self.setTelegraphing(false);
                fireOrb(self, target);
            }
            return fired && timer >= CHARGE_TIME + RECOVER_TIME;
        }

        @Override
        public void end(Enemy self) {
            self.lockFacing(false);
            self.setTelegraphing(false);
        }

        boolean hasFired() {
            return fired;
        }

        float getChargeProgress() {
            return Math.min(1f, timer / CHARGE_TIME);
        }

        float getRecoverProgress() {
            return Math.min(1f, Math.max(0f, (timer - CHARGE_TIME) / RECOVER_TIME));
        }

        private void fireOrb(Enemy self, Player player) {
            boolean right = self.isFacingRight();
            float cx = self.getX() + self.getWidth() / 2f;
            float cy = self.getY() + self.getHeight() / 2f;
            float sx = cx + (right ? ORB_SPAWN_DX : -ORB_SPAWN_DX);
            float sy = cy + ORB_SPAWN_DY;

            float tx = player.getX() + player.getWidth() / 2f;
            float ty = player.getY() + player.getHeight() / 2f;
            float dx = tx - sx;
            float dy = ty - sy;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len < 1f) {
                dx = right ? 1f : -1f;
                dy = 0f;
                len = 1f;
            }
            float vx = dx / len * ORB_SPEED;
            float vy = dy / len * ORB_SPEED;

            self.spawnProjectile(new Projectile(
                    sx - Projectile.Type.FIREBALL.getWidth() / 2f,
                    sy - Projectile.Type.FIREBALL.getHeight() / 2f,
                    vx, vy, ORB_DAMAGE, ORB_LIFETIME, true, Projectile.Type.FIREBALL
            ));
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_RANGED);
        }
    }
}
