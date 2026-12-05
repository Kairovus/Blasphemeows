package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/**
 * Aksi ranged: telegraph (windup) lalu melempar proyektil. Mode lurus untuk shuriken/fireball,
 * mode lob (parabola) untuk molten slag yang dibidik ke posisi pemain.
 */
public class ProjectileAction implements EnemyActionStrategy {
    private final Projectile.Type type;
    private final float speed;
    private final float damage;
    private final float lifetime;
    private final float spawnYOffset;
    private final float windup;
    private final float recovery;
    private final float cooldown;
    private final float maxRange;
    private final boolean lob;
    private final float lobVelocityY;

    private float timer;
    private boolean fired;

    public ProjectileAction(Projectile.Type type, float speed, float damage, float lifetime, float spawnYOffset,
                            float windup, float recovery, float cooldown, float maxRange,
                            boolean lob, float lobVelocityY) {
        this.type = type;
        this.speed = speed;
        this.damage = damage;
        this.lifetime = lifetime;
        this.spawnYOffset = spawnYOffset;
        this.windup = windup;
        this.recovery = recovery;
        this.cooldown = cooldown;
        this.maxRange = maxRange;
        this.lob = lob;
        this.lobVelocityY = lobVelocityY;
    }

    @Override
    public boolean isInRange(Enemy self, Player target) {
        return Math.abs(target.getX() - self.getX()) <= maxRange;
    }

    @Override
    public float getCooldown() {
        return cooldown;
    }

    @Override
    public void begin(Enemy self, Player target) {
        timer = 0f;
        fired = false;
        self.setTelegraphing(true);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        timer += delta;
        if (!fired && timer >= windup) {
            fired = true;
            self.setTelegraphing(false);
            fire(self, target);
        }
        return fired && timer >= windup + recovery;
    }

    private void fire(Enemy self, Player target) {
        boolean right = self.isFacingRight();
        float spawnX = right ? (self.getX() + self.getWidth()) : (self.getX() - type.getWidth());
        float spawnY = self.getY() + spawnYOffset;
        float vx;
        float vy;
        if (lob) {
            float targetX = target.getX() + target.getWidth() / 2f;
            float targetY = target.getY() + target.getHeight() / 2f;
            float g = -Projectile.GRAVITY;
            vy = lobVelocityY;
            float disc = vy * vy + 2f * g * (spawnY - targetY);
            float flightTime = disc > 0f ? (vy + (float) Math.sqrt(disc)) / g : vy / g;
            vx = (targetX - spawnX) / Math.max(0.2f, flightTime);
        } else {
            vx = right ? speed : -speed;
            vy = 0f;
        }
        self.spawnProjectile(new Projectile(spawnX, spawnY, vx, vy, damage, lifetime, true, type));
    }

    @Override
    public void end(Enemy self) {
        self.setTelegraphing(false);
    }
}
