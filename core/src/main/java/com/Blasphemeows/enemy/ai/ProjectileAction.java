package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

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

    // Mode bidik (opsional): arah tembakan dikunci ke posisi pemain sesaat sebelum melempar,
    // sudutnya dibatasi supaya tetap terasa "dilempar ke depan", bukan memutar ke segala arah.
    private float aimMaxDeg;
    private float aimLockFraction = 0.85f;
    private float spawnForward;
    private boolean aimLocked;
    private float aimTargetX;
    private float aimTargetY;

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

    /**
     * Bidik ke pemain. maxAngleDeg = batas sudut naik/turun dari garis datar, lockFraction = titik
     * di ancang-ancang (0..1) saat arah dikunci (pemain masih sempat menghindar), spawnForward = jarak
     * titik lepas di depan badan (mis. telapak tangan).
     */
    public ProjectileAction withAim(float maxAngleDeg, float lockFraction, float spawnForward) {
        this.aimMaxDeg = maxAngleDeg;
        this.aimLockFraction = lockFraction;
        this.spawnForward = spawnForward;
        return this;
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
        aimLocked = false;
        self.setTelegraphing(true);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        timer += delta;
        if (aimMaxDeg > 0f && !aimLocked && timer >= windup * aimLockFraction) {
            aimLocked = true;
            aimTargetX = target.getX() + target.getWidth() / 2f;
            aimTargetY = target.getY() + target.getHeight() * 0.55f;
        }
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
        } else if (aimMaxDeg > 0f) {
            if (!aimLocked) {
                aimTargetX = target.getX() + target.getWidth() / 2f;
                aimTargetY = target.getY() + target.getHeight() * 0.55f;
            }
            float originX = right ? self.getX() + self.getWidth() + spawnForward : self.getX() - spawnForward;
            spawnX = originX - type.getWidth() / 2f;
            float originY = spawnY + type.getHeight() / 2f;
            float dx = aimTargetX - originX;
            float dy = aimTargetY - originY;
            float ahead = right ? dx : -dx;
            float angle = ahead > 1f ? (float) Math.atan2(dy, ahead) : 0f;   // pemain di belakang: lempar lurus
            float max = (float) Math.toRadians(aimMaxDeg);
            angle = Math.max(-max, Math.min(max, angle));
            vx = (right ? 1f : -1f) * speed * (float) Math.cos(angle);
            vy = speed * (float) Math.sin(angle);
        } else {
            vx = right ? speed : -speed;
            vy = 0f;
        }
        self.spawnProjectile(new Projectile(spawnX, spawnY, vx, vy, damage, lifetime, true, type));
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_RANGED);
    }

    public boolean hasFired() {
        return fired;
    }

    /** 0..1: progres ancang-ancang sebelum lempar, lalu progres recovery setelah lempar. */
    public float getPhaseProgress() {
        if (!fired) return windup > 0f ? Math.min(1f, timer / windup) : 1f;
        return recovery > 0f ? Math.min(1f, (timer - windup) / recovery) : 1f;
    }

    @Override
    public void end(Enemy self) {
        self.setTelegraphing(false);
    }
}
