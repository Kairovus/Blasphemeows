package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/** Berjalan mendekati pemain sampai jarak {@code stopDistance}. */
public class ChaseMovement implements EnemyMovementStrategy {
    private final float stopDistance;

    public ChaseMovement(float stopDistance) {
        this.stopDistance = stopDistance;
    }

    @Override
    public void move(Enemy self, Player target, float delta) {
        float dist = Math.abs(target.getX() - self.getX());
        if (dist > stopDistance) {
            self.moveX((self.isFacingRight() ? 1f : -1f) * self.getMoveSpeed() * delta);
        }
    }
}
