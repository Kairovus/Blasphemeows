package com.Blasphemeows.enemy;

import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.KeepDistanceMovement;
import com.Blasphemeows.enemy.ai.ProjectileAction;

/**
 * Ashen Foundry - Ranged Enemy (sprite: Golem Lava).
 * Menjaga jarak 120-280 px dan memuntahkan slag cair secara melengkung (parabola) ke posisi pemain.
 *
 * State : Reposition -> Hurl Slag -> Reposition
 * Strategy: KeepDistanceMovement + ProjectileAction (mode lob)
 */
public class SlagHurler extends Enemy {
    public static final String STATE_HURL = "Hurler Hurl Slag";
    public static final float WINDUP_TIME = 0.5f;   // ancang-ancang (frame attack 0..1)
    public static final float RECOVER_TIME = 0.5f;  // muntah lava + bangkit (frame 2..4)
    private final ProjectileAction hurl;

    public SlagHurler(float x, float y) {
        // Hurtbox 52x84 = badan golem di layar (skala 0.8)
        super("Slag Hurler", x, y, 52f, 84f, 100, 40f);

        ApproachState reposition = new ApproachState("Hurler Reposition", new KeepDistanceMovement(120f, 280f));
        // lava keluar dari mulut golem (45 px dari kaki)
        hurl = new ProjectileAction(Projectile.Type.MOLTEN_SLAG, 0f, 22f, 3.0f, 45f,
                WINDUP_TIME, RECOVER_TIME, 3.2f, 600f, true, 300f);
        reposition.addOption(hurl, STATE_HURL);
        stateMachine.start(this, reposition);
    }

    public boolean isHurling() {
        return STATE_HURL.equals(getStateName());
    }

    /** True setelah lava dilempar (fase muntah + bangkit). */
    public boolean hasFired() {
        return isHurling() && hurl.hasFired();
    }

    /** 0..1 di fase saat ini (ancang-ancang atau muntah+bangkit). */
    public float getAttackProgress() {
        return hurl.getPhaseProgress();
    }
}
