package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/** Dash serang: telegraph singkat, melesat lurus ke arah pemain dengan hitbox di depan, lalu recovery. */
public class DashStrikeAction implements EnemyActionStrategy {
    private final float minRange;
    private final float maxRange;
    private final float speed;
    private final float damage;
    private final float windup;
    private final float dashTime;
    private final float recovery;
    private final float cooldown;
    private final float hitboxWidth;
    private final float hitboxHeight;
    private float maxElevationDiff = Float.POSITIVE_INFINITY;
    private boolean dashSoundPlayed;

    public DashStrikeAction(float minRange, float maxRange, float speed, float damage,
                            float windup, float dashTime, float recovery, float cooldown,
                            float hitboxWidth, float hitboxHeight) {
        this.minRange = minRange;
        this.maxRange = maxRange;
        this.speed = speed;
        this.damage = damage;
        this.windup = windup;
        this.dashTime = dashTime;
        this.recovery = recovery;
        this.cooldown = cooldown;
        this.hitboxWidth = hitboxWidth;
        this.hitboxHeight = hitboxHeight;
    }

    /** Membatasi agar dash hanya dipicu bila selisih elevasi pemain <= {@code maxElevationDiff}. */
    public DashStrikeAction withElevationTolerance(float maxElevationDiff) {
        this.maxElevationDiff = maxElevationDiff;
        return this;
    }

    @Override
    public boolean isInRange(Enemy self, Player target) {
        if (Math.abs(target.getY() - self.getY()) > maxElevationDiff) {
            return false;
        }
        float dist = Math.abs(target.getX() - self.getX());
        return dist > minRange && dist < maxRange;
    }

    @Override
    public float getCooldown() {
        return cooldown;
    }

    @Override
    public void begin(Enemy self, Player target) {
        dashSoundPlayed = false;
        self.lockFacing(true);
        self.setTelegraphing(true);
        self.startAttackHitbox(new Hitbox(self.getX(), self.getY(), hitboxWidth, hitboxHeight,
                damage, windup, dashTime, recovery, false), 4f);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        self.updateAttackHitbox(delta, target);
        Hitbox hb = self.getCurrentAttackHitbox();
        if (hb == null || hb.isFinished()) return true;
        Hitbox.Phase phase = hb.getCurrentPhase();
        self.setTelegraphing(phase == Hitbox.Phase.STARTUP);
        if (phase == Hitbox.Phase.ACTIVE) {
            if (!dashSoundPlayed) {
                dashSoundPlayed = true;
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_DASH);
            }
            self.moveX((self.isFacingRight() ? 1f : -1f) * speed * delta);
        }
        return false;
    }

    @Override
    public void end(Enemy self) {
        self.lockFacing(false);
        self.setTelegraphing(false);
        self.clearAttackHitbox();
    }
}
