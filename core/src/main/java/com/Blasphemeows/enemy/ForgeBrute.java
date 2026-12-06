package com.Blasphemeows.enemy;

import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.ChaseMovement;
import com.Blasphemeows.enemy.ai.MeleeHitboxAction;

/**
 * Ashen Foundry - Melee Enemy (sprite: Lionhead Blacksmith).
 * Lambat, HP tinggi (160), gada tempa 32 damage dengan telegraph 0,8 detik.
 * Setelah gada menghantam tanah ia butuh ~1 detik untuk bangkit: celah bagi pemain untuk menyerang.
 *
 * State : Approach -> Hammer Smash -> Approach
 * Strategy: ChaseMovement + MeleeHitboxAction
 */
public class ForgeBrute extends Enemy {
    public static final String STATE_SMASH = "Brute Hammer Smash";
    // Waktu fase serangan. Animasi attack (28 frame): 0..10 selama STARTUP, 11..27 selama ACTIVE + RECOVERY.
    public static final float WINDUP_TIME = 0.80f;
    public static final float ACTIVE_TIME = 0.25f;
    public static final float RECOVER_TIME = 0.75f;

    public ForgeBrute(float x, float y) {
        // Hurtbox 56x78 = badan Lionhead di layar (skala 0.7)
        super("Forge Brute", x, y, 56f, 78f, 160, 45f);

        ApproachState approach = new ApproachState("Brute Approach",
                new ChaseMovement(56f, ChaseMovement.SAME_PLATFORM_TOLERANCE));
        // Hitbox 82x60: dari depan badan (+28) sampai kepala gada saat menghantam tanah (+110 dari tengah badan)
        approach.addOption(new MeleeHitboxAction(70f, 40f, 32f, 82f, 60f, 0f,
                WINDUP_TIME, ACTIVE_TIME, RECOVER_TIME, 2.8f, false), STATE_SMASH);
        stateMachine.start(this, approach);
    }

    public boolean isSmashing() {
        return STATE_SMASH.equals(getStateName());
    }
}
