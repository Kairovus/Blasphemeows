package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/**
 * Lompat menghantam: ancang-ancang, melompat dalam lintasan parabola ke posisi pemain yang dikunci,
 * lalu mendarat dengan hitbox area di sekitar kaki dan dua gelombang kejut ke kiri dan kanan.
 */
public class LeapSlamAction implements EnemyActionStrategy {
    private enum Phase { WINDUP, AIRBORNE, LANDING }

    private final float minRange;
    private final float maxRange;
    private final float windup;
    private final float airTime;
    private final float peakHeight;
    private final float landRecovery;
    private final float slamDamage;
    private final float slamWidth;
    private final float slamHeight;
    private final float shockwaveSpeed;
    private final float shockwaveDamage;
    private final float cooldown;

    private Phase phase;
    private float timer;
    private float startX;
    private float startY;
    private float targetX;
    private Hitbox slam;

    public LeapSlamAction(float minRange, float maxRange, float windup, float airTime, float peakHeight,
                          float landRecovery, float slamDamage, float slamWidth, float slamHeight,
                          float shockwaveSpeed, float shockwaveDamage, float cooldown) {
        this.minRange = minRange;
        this.maxRange = maxRange;
        this.windup = windup;
        this.airTime = airTime;
        this.peakHeight = peakHeight;
        this.landRecovery = landRecovery;
        this.slamDamage = slamDamage;
        this.slamWidth = slamWidth;
        this.slamHeight = slamHeight;
        this.shockwaveSpeed = shockwaveSpeed;
        this.shockwaveDamage = shockwaveDamage;
        this.cooldown = cooldown;
    }

    @Override
    public boolean isInRange(Enemy self, Player target) {
        float dist = Math.abs(target.getX() - self.getX());
        return dist >= minRange && dist <= maxRange;
    }

    @Override
    public float getCooldown() {
        return cooldown;
    }

    @Override
    public void begin(Enemy self, Player target) {
        phase = Phase.WINDUP;
        timer = 0f;
        slam = null;
        self.lockFacing(true);
        self.setTelegraphing(true);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        timer += delta;
        switch (phase) {
            case WINDUP:
                if (timer >= windup) {
                    phase = Phase.AIRBORNE;
                    timer = 0f;
                    startX = self.getX();
                    startY = self.getGroundY();
                    // Posisi pemain dikunci saat lepas landas: pemain bisa menghindar dengan berpindah
                    targetX = target.getX() + target.getWidth() / 2f - self.getWidth() / 2f;
                    self.setTelegraphing(false);
                }
                return false;

            case AIRBORNE: {
                float t = Math.min(1f, timer / airTime);
                self.setX(startX + (targetX - startX) * t);
                float baseY = startY + (self.getGroundY() - startY) * t;
                self.setY(baseY + 4f * peakHeight * t * (1f - t));
                if (t >= 1f) {
                    land(self);
                }
                return false;
            }

            case LANDING:
            default:
                if (slam != null) {
                    slam.setPosition(self.getX() + self.getWidth() / 2f - slamWidth / 2f, self.getGroundY());
                    slam.update(delta);
                    self.resolveAttackHit(target);
                    return slam.isFinished();
                }
                return true;
        }
    }

    private void land(Enemy self) {
        phase = Phase.LANDING;
        timer = 0f;
        self.setY(self.getGroundY());
        float centerX = self.getX() + self.getWidth() / 2f;
        slam = new Hitbox(centerX - slamWidth / 2f, self.getGroundY(), slamWidth, slamHeight,
                slamDamage, 0.01f, 0.15f, landRecovery, false);
        self.startAttackHitbox(slam, 0f);
        slam.setPosition(centerX - slamWidth / 2f, self.getGroundY());
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_SLAM);

        if (shockwaveSpeed > 0f) {
            float waveY = self.getGroundY() + 1f; // tepat di atas tanah supaya tidak langsung hilang
            float halfW = Projectile.Type.SHOCKWAVE.getWidth() / 2f;
            self.spawnProjectile(new Projectile(centerX - halfW, waveY, shockwaveSpeed, 0f,
                    shockwaveDamage, 1.6f, true, Projectile.Type.SHOCKWAVE));
            self.spawnProjectile(new Projectile(centerX - halfW, waveY, -shockwaveSpeed, 0f,
                    shockwaveDamage, 1.6f, true, Projectile.Type.SHOCKWAVE));
        }
    }

    @Override
    public void end(Enemy self) {
        self.lockFacing(false);
        self.setTelegraphing(false);
        self.clearAttackHitbox();
        self.setY(self.getGroundY());
        slam = null;
    }

    public boolean isAirborne() {
        return phase == Phase.AIRBORNE;
    }

    public boolean isWindingUp() {
        return phase == Phase.WINDUP;
    }

    public boolean isLanding() {
        return phase == Phase.LANDING;
    }
}
