package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/** Melayang di ketinggian tetap (relatif terhadap tanah) sambil membuntuti pemain secara horizontal. */
public class HoverTrackMovement implements EnemyMovementStrategy {
    private final float altitude;
    private final float sideOffset;
    private final float bobAmplitude;
    private final float climbSpeed;
    private float time;

    public HoverTrackMovement(float altitude, float sideOffset, float bobAmplitude, float climbSpeed) {
        this.altitude = altitude;
        this.sideOffset = sideOffset;
        this.bobAmplitude = bobAmplitude;
        this.climbSpeed = climbSpeed;
    }

    @Override
    public void move(Enemy self, Player target, float delta) {
        time += delta;
        float targetX = target.getX() + (self.isFacingRight() ? -sideOffset : sideOffset);
        float dx = targetX - self.getX();
        float step = self.getMoveSpeed() * delta;
        if (Math.abs(dx) > step) {
            self.moveX(Math.signum(dx) * step);
        }

        float targetY = self.getGroundY() + altitude + (float) Math.sin(time * 4f) * bobAmplitude;
        float dy = targetY - self.getY();
        float climb = climbSpeed * delta;
        self.setY(self.getY() + Math.max(-climb, Math.min(climb, dy)));
    }
}
