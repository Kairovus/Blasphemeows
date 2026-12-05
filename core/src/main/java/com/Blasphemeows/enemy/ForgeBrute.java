package com.Blasphemeows.enemy;

import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.ChaseMovement;
import com.Blasphemeows.enemy.ai.MeleeHitboxAction;

/**
 * Ashen Foundry - Melee Enemy.
 * Lambat, HP tinggi (160), palu tempa 32 damage dengan telegraph 0,8 detik.
 *
 * State : Approach -> Hammer Smash -> Approach
 * Strategy: ChaseMovement + MeleeHitboxAction
 */
public class ForgeBrute extends Enemy {
    public ForgeBrute(float x, float y) {
        super("Forge Brute", x, y, 48f, 60f, 160, 45f);

        ApproachState approach = new ApproachState("Brute Approach", new ChaseMovement(50f));
        approach.addOption(new MeleeHitboxAction(60f, 40f, 32f, 72f, 50f, 0f, 0.80f, 0.25f, 0.30f, 2.8f, false),
                "Brute Hammer Smash");
        stateMachine.start(this, approach);
    }
}
