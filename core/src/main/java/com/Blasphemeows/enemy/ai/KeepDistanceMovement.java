package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/** Menjaga jarak ideal: mundur jika terlalu dekat, maju jika terlalu jauh (untuk musuh ranged/caster). */
public class KeepDistanceMovement implements EnemyMovementStrategy {
    private final float minDistance;
    private final float maxDistance;

    public KeepDistanceMovement(float minDistance, float maxDistance) {
        this.minDistance = minDistance;
        this.maxDistance = maxDistance;
    }

    @Override
    public void move(Enemy self, Player target, float delta) {
        float dist = Math.abs(target.getX() - self.getX());
        float dir = self.isFacingRight() ? 1f : -1f;
        if (dist < minDistance) {
            self.moveX(-dir * self.getMoveSpeed() * delta);
        } else if (dist > maxDistance) {
            self.moveX(dir * self.getMoveSpeed() * delta);
        }
    }
}
