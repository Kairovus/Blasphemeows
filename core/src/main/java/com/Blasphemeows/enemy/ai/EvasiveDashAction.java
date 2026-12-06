package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/** Dash menjauh dari pemain yang terlalu dekat (dipakai musuh ranged yang menjaga jarak). */
public class EvasiveDashAction implements EnemyActionStrategy {
    private final float triggerDistance;
    private final float speed;
    private final float duration;
    private final float recovery;
    private final float cooldown;
    private float timer;

    public EvasiveDashAction(float triggerDistance, float speed, float duration, float recovery, float cooldown) {
        this.triggerDistance = triggerDistance;
        this.speed = speed;
        this.duration = duration;
        this.recovery = recovery;
        this.cooldown = cooldown;
    }

    @Override
    public boolean isInRange(Enemy self, Player target) {
        return Math.abs(target.getX() - self.getX()) < triggerDistance;
    }

    @Override
    public float getCooldown() {
        return cooldown;
    }

    @Override
    public void begin(Enemy self, Player target) {
        timer = 0f;
        self.lockFacing(true);
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_DASH);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        timer += delta;
        if (timer <= duration) {
            self.moveX((self.isFacingRight() ? -1f : 1f) * speed * delta);
        }
        return timer >= duration + recovery;
    }

    @Override
    public void end(Enemy self) {
        self.lockFacing(false);
    }
}
