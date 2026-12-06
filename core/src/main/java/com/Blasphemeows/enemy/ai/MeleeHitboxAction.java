package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/**
 * Serangan jarak dekat berbasis hitbox: fase STARTUP = telegraph, ACTIVE = memberi damage,
 * RECOVERY = musuh terbuka. Damage hanya terjadi bila hitbox ACTIVE benar-benar menyentuh pemain,
 * jadi apa yang terlihat di layar sama dengan yang menghitung damage.
 */
public class MeleeHitboxAction implements EnemyActionStrategy {
    private final float range;
    private final float verticalTolerance;
    private final float damage;
    private final float hitboxWidth;
    private final float hitboxHeight;
    private final float hitboxOffsetY;
    private final float startup;
    private final float active;
    private final float recovery;
    private final float cooldown;
    private final boolean opensVulnerabilityWindow;
    private float lungeSpeed;
    private boolean attackSoundPlayed;

    public MeleeHitboxAction(float range, float verticalTolerance, float damage,
                             float hitboxWidth, float hitboxHeight, float hitboxOffsetY,
                             float startup, float active, float recovery, float cooldown,
                             boolean opensVulnerabilityWindow) {
        this.range = range;
        this.verticalTolerance = verticalTolerance;
        this.damage = damage;
        this.hitboxWidth = hitboxWidth;
        this.hitboxHeight = hitboxHeight;
        this.hitboxOffsetY = hitboxOffsetY;
        this.startup = startup;
        this.active = active;
        this.recovery = recovery;
        this.cooldown = cooldown;
        this.opensVulnerabilityWindow = opensVulnerabilityWindow;
    }

    /** Musuh maju sedikit (px/detik) selama fase startup dan active, seperti melangkah saat memukul. */
    public MeleeHitboxAction withLunge(float speed) {
        this.lungeSpeed = speed;
        return this;
    }

    @Override
    public boolean isInRange(Enemy self, Player target) {
        return Math.abs(target.getX() - self.getX()) <= range
                && Math.abs(target.getY() - self.getY()) <= verticalTolerance;
    }

    @Override
    public float getCooldown() {
        return cooldown;
    }

    @Override
    public void begin(Enemy self, Player target) {
        attackSoundPlayed = false;
        self.lockFacing(true);
        self.setTelegraphing(true);
        self.startAttackHitbox(new Hitbox(self.getX(), self.getY(), hitboxWidth, hitboxHeight,
                damage, startup, active, recovery, false), hitboxOffsetY);
        if (opensVulnerabilityWindow) {
            self.setVulnerableWindow(true);
        }
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        Hitbox current = self.getCurrentAttackHitbox();
        if (lungeSpeed > 0f && current != null && current.getCurrentPhase() != Hitbox.Phase.RECOVERY) {
            self.moveX((self.isFacingRight() ? 1f : -1f) * lungeSpeed * delta);
        }
        self.updateAttackHitbox(delta, target);
        Hitbox hb = self.getCurrentAttackHitbox();
        if (!attackSoundPlayed && hb != null && hb.isDamageActive()) {
            attackSoundPlayed = true;
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_MELEE);
        }
        boolean inStartup = hb != null && !hb.isFinished() && hb.getCurrentPhase() == Hitbox.Phase.STARTUP;
        self.setTelegraphing(inStartup);
        if (opensVulnerabilityWindow) {
            self.setVulnerableWindow(inStartup);
        }
        return hb == null || hb.isFinished();
    }

    @Override
    public void end(Enemy self) {
        self.lockFacing(false);
        self.setTelegraphing(false);
        if (opensVulnerabilityWindow) {
            self.setVulnerableWindow(false);
        }
        self.clearAttackHitbox();
    }
}
