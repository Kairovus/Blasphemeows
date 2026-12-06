package com.Blasphemeows.enemy;

import com.Blasphemeows.combat.Projectile;
import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.EvasiveDashAction;
import com.Blasphemeows.enemy.ai.KeepDistanceMovement;
import com.Blasphemeows.enemy.ai.ProjectileAction;
import com.Blasphemeows.player.Player;

/**
 * The Forgotten Temple - Ranged Enemy (Shadow Ninja / Bull Ninja).
 * Menjaga jarak 140-260 px, melempar shuriken, dan berguling mundur bila pemain menekan terlalu dekat.
 * Timing aksi disamakan dengan sprite sheet: lempar 10 frame x 0.06 s (shuriken lepas di frame ke-2),
 * guling 16 frame x 0.03 s = 0.48 s sejauh 120 px.
 *
 * State : Reposition -> (Evade Roll | Throw) -> Reposition
 * Strategy: KeepDistanceMovement + EvasiveDashAction + ProjectileAction
 */
public class ShurikenNinja extends Enemy {
    private static final String STATE_EVADE = "Ninja Evade";
    private static final String STATE_THROW = "Ninja Throw";

    private static final float ROLL_DURATION = 0.48f;
    private static final float ROLL_DISTANCE = 120f;
    private static final float THROW_RELEASE = 0.06f;
    private static final float THROW_ANIM = 0.60f;

    // Dibaca renderer untuk memilih animasi & arah hadap sprite
    private boolean moving;
    private float moveDir = 1f;
    private float rollDir = 1f;

    public ShurikenNinja(float x, float y) {
        super("Shadow Ninja", x, y, 28f, 44f, 45, 95f);

        ApproachState reposition = new ApproachState("Ninja Reposition", new KeepDistanceMovement(140f, 260f));
        reposition.addOption(new EvasiveDashAction(70f, ROLL_DISTANCE / ROLL_DURATION, ROLL_DURATION, 0f, 3.0f),
                STATE_EVADE);
        reposition.addOption(new ProjectileAction(Projectile.Type.SHURIKEN, 290f, 12f, 2.5f, 20f,
                THROW_RELEASE, THROW_ANIM - THROW_RELEASE, 2.0f, 700f, false, 0f), STATE_THROW);
        stateMachine.start(this, reposition);
    }

    @Override
    public void update(float delta, Player player) {
        float prevX = x;
        super.update(delta, player);
        float dx = x - prevX;
        if (isEvading()) {
            if (dx != 0f) rollDir = Math.signum(dx);
            moving = false;
        } else {
            moving = !isThrowing() && Math.abs(dx) > 0.01f;
            if (moving) moveDir = Math.signum(dx);
        }
    }

    public boolean isThrowing() {
        return STATE_THROW.equals(getStateName());
    }

    public boolean isEvading() {
        return STATE_EVADE.equals(getStateName());
    }

    /** Alias untuk renderer: guling menghindar = animasi ninja_roll. */
    public boolean isRolling() {
        return isEvading() && !isStunnedOrFrozen();
    }

    public float getRollDir() {
        return rollDir;
    }

    public boolean isMoving() {
        return moving && !isStunnedOrFrozen();
    }

    public float getMoveDir() {
        return moveDir;
    }
}
