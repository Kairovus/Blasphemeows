package com.Blasphemeows.enemy;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.KeepDistanceMovement;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/**
 * Overgrown Spire - Special / Controller Enemy.
 * Mengunci posisi pemain lalu menumbuhkan akar dari tanah di titik itu setelah telegraph 1 detik.
 * Pemain yang masih berada di zona akar (di tanah, tidak i-frame) masuk RootedState dan harus menekan
 * kiri-kanan bergantian untuk lepas. Berpindah tempat, lompat, atau dodge saat akar muncul menghindarinya.
 *
 * State : Reposition -> Channel Roots (Telegraph -> Eruption -> Recovery) -> Reposition
 * Strategy: KeepDistanceMovement + RootEruptionAction
 */
public class RootWeaver extends Enemy {
    private static final String STATE_CHANNEL = "Weaver Channel Roots";

    public RootWeaver(float x, float y) {
        super("Root Weaver", x, y, 34f, 54f, 105, 65f);
        this.xpReward = 5;
        this.scoreType = com.Blasphemeows.score.EnemyScoreType.SPECIAL_REGIONAL;

        ApproachState reposition = new ApproachState("Weaver Reposition", new KeepDistanceMovement(120f, 200f));
        reposition.addOption(new RootEruptionAction(), STATE_CHANNEL);
        reposition.setInitialTimer(0, 3.0f); // cast pertama siap setelah 3 detik
        stateMachine.start(this, reposition);
    }

    public boolean isChanneling() {
        return STATE_CHANNEL.equals(getStateName());
    }

    private static class RootEruptionAction implements EnemyActionStrategy {
        private static final float ZONE_WIDTH = 64f;
        private static final float ZONE_HEIGHT = 48f;
        private Hitbox zone;
        private float zoneX;
        private float zoneY;
        private boolean trapped;
        private boolean eruptSoundPlayed;

        @Override
        public boolean isInRange(Enemy self, Player target) {
            return Math.abs(target.getX() - self.getX()) < 260f;
        }

        @Override
        public float getCooldown() {
            return 6.0f;
        }

        @Override
        public void begin(Enemy self, Player target) {
            trapped = false;
            eruptSoundPlayed = false;
            zoneX = target.getX() + target.getWidth() / 2f - ZONE_WIDTH / 2f;
            zoneY = target.getY(); // akar tumbuh dari pijakan pemain (tanah atau platform)
            zone = new Hitbox(zoneX, zoneY, ZONE_WIDTH, ZONE_HEIGHT, 0f, 1.0f, 0.25f, 0.35f, false);
            self.startAttackHitbox(zone, 0f);
            zone.setPosition(zoneX, zoneY);
            self.lockFacing(true);
            self.setTelegraphing(true);
            System.out.println("[Root Weaver] Chanting: roots will erupt at the player's position (1.0s telegraph)");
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
            self.lockFacing(false);
            self.setTelegraphing(false);
            self.clearAttackHitbox();
        }
    }
}
