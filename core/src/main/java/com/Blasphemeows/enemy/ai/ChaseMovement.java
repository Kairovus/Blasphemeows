package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/** Berjalan mendekati pemain sampai jarak {@code stopDistance}, bila selisih elevasi masih dalam batas. */
public class ChaseMovement implements EnemyMovementStrategy {
    public static final float SAME_PLATFORM_TOLERANCE = 64f;

    private final float stopDistance;
    private final float maxElevationDiff;

    public ChaseMovement(float stopDistance) {
        this(stopDistance, Float.POSITIVE_INFINITY);
    }

    public ChaseMovement(float stopDistance, float maxElevationDiff) {
        this.stopDistance = stopDistance;
        this.maxElevationDiff = maxElevationDiff;
    }

    @Override
    public void move(Enemy self, Player target, float delta) {
        if (Math.abs(target.getY() - self.getY()) > maxElevationDiff) {
            return;
        }
        float dist = Math.abs(target.getX() - self.getX());
        if (dist > stopDistance) {
            self.moveX((self.isFacingRight() ? 1f : -1f) * self.getMoveSpeed() * delta);
        }
    }
}
