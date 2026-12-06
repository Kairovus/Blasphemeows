package com.Blasphemeows.enemy;

import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.ChaseMovement;
import com.Blasphemeows.enemy.ai.DashStrikeAction;
import com.Blasphemeows.enemy.ai.MeleeHitboxAction;

/**
 * The Forgotten Temple - Melee Enemy (Corrupted Monk).
 * Musuh melee bela diri: mengejar pemain, memukul jarak dekat, dan memakai Palm Dash untuk menutup jarak.
 *
 * State : Approach -> (Strike | PalmDash) -> Approach
 * Strategy: ChaseMovement + MeleeHitboxAction + DashStrikeAction
 */
public class TempleMonk extends Enemy {
    private static final String STATE_STRIKE = "Monk Strike";
    private static final String STATE_DASH = "Monk Palm Dash";

    public TempleMonk(float x, float y) {
        super("Corrupted Monk", x, y, 32f, 48f, 65, 110f);

        ApproachState approach = new ApproachState("Monk Approach",
                new ChaseMovement(36f, ChaseMovement.SAME_PLATFORM_TOLERANCE));
        // Palm Dash dipakai sebagai gap-closer saat pemain berjarak 80-240 px; siap dipakai sejak awal
        approach.addOption(new DashStrikeAction(80f, 240f, 320f, 14f, 0.45f, 0.25f, 0.30f, 2.5f, 44f, 40f)
                .withElevationTolerance(ChaseMovement.SAME_PLATFORM_TOLERANCE), STATE_DASH);
        approach.setInitialTimer(0, 2.5f);
        approach.addOption(new MeleeHitboxAction(44f, 40f, 10f, 40f, 36f, 6f, 0.40f, 0.12f, 0.20f, 1.2f, false), STATE_STRIKE);
        approach.setInitialTimer(1, 0.6f);
        stateMachine.start(this, approach);
    }

    /** True saat Monk sedang Palm Dash (renderer pakai animasi monk_dash). */
    public boolean isDashing() {
        return STATE_DASH.equals(getStateName()) && !isTelegraphingAttack();
    }

    /** True saat Monk memukul/menusuk (renderer pakai animasi monk_attack). */
    public boolean isPunching() {
        return STATE_STRIKE.equals(getStateName());
    }
}
