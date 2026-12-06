package com.Blasphemeows.state;

import com.Blasphemeows.player.Player;

/**
 * SeismicSlamState: Unlocked from Ashen Foundry.
 * Player leaps upward and slams downward violently, causing a devastating
 * ground shockwave that damages enemies in a wide radius.
 */
public class SeismicSlamState implements PlayerState {
    private enum Phase { ASCENT, DESCENT, IMPACT }
    private Phase phase = Phase.ASCENT;
    private float phaseTimer = 0f;

    @Override
    public void enter(Player player) {
        phase = Phase.ASCENT;
        phaseTimer = 0f;
        player.setVelocityX(0);
        player.setVelocityY(280.0f); // Launch upward
        player.setGrounded(false);
        player.setInvincible(true);
        player.getAttributes().notifyCombatLog("[Ability] Seismic Slam initiated!");
    }

    @Override
    public void update(Player player, float delta) {
        phaseTimer += delta;

        switch (phase) {
            case ASCENT:
                if (phaseTimer >= 0.22f) {
                    phase = Phase.DESCENT;
                    phaseTimer = 0f;
                    player.setVelocityY(-450.0f); // Slam downward
                }
                break;

            case DESCENT:
                if (player.isGrounded() || player.getY() <= player.getGroundY()) {
                    phase = Phase.IMPACT;
                    phaseTimer = 0f;
                    player.setVelocityY(0);
                    if (!player.isGrounded()) {
                        player.setY(player.getGroundY());
                    }

                    // Unleash ground shockwave hitbox
                    float shockwaveDmg = 45.0f * player.getAttributes().getPhysicalDamageScaling();
                    player.spawnShockwave(shockwaveDmg, 160.0f, 40.0f);
                    player.getAttributes().notifyCombatLog("💥 Seismic Slam IMPACT! Ground shockwave triggered!");
                }
                break;

            case IMPACT:
                if (phaseTimer >= 0.25f) {
                    player.getStateMachine().changeState(new IdleState());
                }
                break;
        }
    }

    /**
     * Frame sprite (0-7) di sheet Meong_SeismicSlam.png untuk fase slam saat ini.
     *  0 jongkok | 1-2 naik | 3 menukik (tebasan) | 4 impact | 5 shockwave | 6-7 recovery
     * Dipakai renderer, jadi animasi selalu sinkron dengan fase gerakan & damage shockwave.
     */
    public int getSlamFrame() {
        switch (phase) {
            case ASCENT:
                if (phaseTimer < 0.06f) return 0;
                if (phaseTimer < 0.14f) return 1;
                return 2;
            case DESCENT:
                return phaseTimer < 0.05f ? 2 : 3;
            case IMPACT:
            default:
                if (phaseTimer < 0.06f) return 4;
                if (phaseTimer < 0.13f) return 5;
                if (phaseTimer < 0.20f) return 6;
                return 7;
        }
    }

    @Override
    public void exit(Player player) {
        player.setInvincible(false);
        player.setVelocityY(0);
    }

    @Override
    public String getName() {
        return "Seismic Slam";
    }

    /**
     * Frame sprite (0-7) di sheet Meong_SeismicSlam.png untuk fase slam saat ini.
     *  0 jongkok | 1-2 naik | 3 menukik (tebasan) | 4 impact | 5 shockwave | 6-7 recovery
     * Dipakai renderer, jadi animasi selalu sinkron dengan fase gerakan & damage shockwave.
     */
    public int getSlamFrame() {
        switch (phase) {
            case ASCENT:
                if (phaseTimer < 0.06f) return 0;
                if (phaseTimer < 0.14f) return 1;
                return 2;
            case DESCENT:
                return phaseTimer < 0.05f ? 2 : 3;
            case IMPACT:
            default:
                if (phaseTimer < 0.06f) return 4;
                if (phaseTimer < 0.13f) return 5;
                if (phaseTimer < 0.20f) return 6;
                return 7;
        }
    }
}
