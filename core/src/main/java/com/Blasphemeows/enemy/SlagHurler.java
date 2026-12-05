package com.Blasphemeows.enemy;

import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.KeepDistanceMovement;
import com.Blasphemeows.enemy.ai.ProjectileAction;

/**
 * Ashen Foundry - Ranged Enemy.
 * Menjaga jarak 120-280 px dan melempar slag cair secara melengkung (parabola) ke posisi pemain.
 *
 * State : Reposition -> Hurl Slag -> Reposition
 * Strategy: KeepDistanceMovement + ProjectileAction (mode lob)
 */
public class SlagHurler extends Enemy {
    public SlagHurler(float x, float y) {
        super("Slag Hurler", x, y, 36f, 50f, 100, 40f);

        ApproachState reposition = new ApproachState("Hurler Reposition", new KeepDistanceMovement(120f, 280f));
        reposition.addOption(new ProjectileAction(Projectile.Type.MOLTEN_SLAG, 0f, 22f, 3.0f, 30f,
                0.55f, 0.35f, 3.2f, 600f, true, 300f), "Hurler Hurl Slag");
        stateMachine.start(this, reposition);
    }
}
