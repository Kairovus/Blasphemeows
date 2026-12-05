package com.Blasphemeows.enemy;

import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.KeepDistanceMovement;
import com.Blasphemeows.enemy.ai.ProjectileAction;

/**
 * Overgrown Spire - Magic Caster.
 * Menjaga jarak 140-260 px dan melepas bola api setelah 0,45 detik chant.
 *
 * State : Reposition -> Cast Fireball -> Reposition
 * Strategy: KeepDistanceMovement + ProjectileAction
 */
public class Pyromancer extends Enemy {
    public Pyromancer(float x, float y) {
        super("Spire Pyromancer", x, y, 30f, 48f, 70, 75f);

        ApproachState reposition = new ApproachState("Pyromancer Reposition", new KeepDistanceMovement(140f, 260f));
        reposition.addOption(new ProjectileAction(Projectile.Type.FIREBALL, 260f, 18f, 3.0f, 24f,
                0.45f, 0.30f, 2.6f, 700f, false, 0f), "Pyromancer Cast Fireball");
        stateMachine.start(this, reposition);
    }
}
