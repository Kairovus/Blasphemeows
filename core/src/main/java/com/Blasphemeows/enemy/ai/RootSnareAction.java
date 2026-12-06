package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/**
 * Jerat akar dari tanah di posisi kaki pemain (dikunci saat mulai). Pemain yang masih di zona saat
 * akar aktif masuk RootedState (tekan kiri-kanan untuk lepas). Pindah, lompat, atau dash = lolos.
 */
public class RootSnareAction implements EnemyActionStrategy {
    private final float zoneWidth;
    private final float zoneHeight;
    private final float telegraph;
    private final float active;
    private final float recovery;
    private final float cooldown;
    private final float maxRange;

    private Hitbox zone;
    private float zoneX;
    private float zoneY;
    private boolean trapped;
    private boolean eruptSoundPlayed;

    public RootSnareAction(float zoneWidth, float zoneHeight, float telegraph, float active, float recovery,
                           float cooldown, float maxRange) {
        this.zoneWidth = zoneWidth;
        this.zoneHeight = zoneHeight;
        this.telegraph = telegraph;
        this.active = active;
        this.recovery = recovery;
        this.cooldown = cooldown;
        this.maxRange = maxRange;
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
        trapped = false;
        eruptSoundPlayed = false;
        zoneX = target.getX() + target.getWidth() / 2f - zoneWidth / 2f;
        zoneY = target.getY();
        zone = new Hitbox(zoneX, zoneY, zoneWidth, zoneHeight, 0f, telegraph, active, recovery, false);
        self.startAttackHitbox(zone, 0f);
        zone.setPosition(zoneX, zoneY);
        self.setTelegraphing(true);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        zone.setPosition(zoneX, zoneY);
        zone.update(delta);
        self.setTelegraphing(zone.getCurrentPhase() == Hitbox.Phase.STARTUP);
        if (!eruptSoundPlayed && zone.isDamageActive()) {
            eruptSoundPlayed = true;
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_ROOT);
        }
        if (!trapped && zone.isDamageActive()
                && zone.overlaps(target.getX(), target.getY(), target.getWidth(), target.getHeight())) {
            trapped = true;
            target.applyRootTrap();
        }
        return zone.isFinished();
    }

    @Override
    public void end(Enemy self) {
        self.setTelegraphing(false);
        self.clearAttackHitbox();
    }
}
