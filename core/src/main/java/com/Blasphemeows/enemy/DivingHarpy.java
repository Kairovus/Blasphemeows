package com.Blasphemeows.enemy;

import com.Blasphemeows.player.Player;

/**
 * Branch 1: The Forgotten Temple - Special / Air Enemy
 * DivingHarpy: Hovers in the sky, tracks player, and dashes directly downward at high speed.
 */
public class DivingHarpy extends Enemy {
    private enum State { HOVER, WINDUP, DIVE, RECOVER }
    private State state = State.HOVER;
    private float stateTimer = 0f;
    private float targetX;
    private float targetY;
    private boolean hasHitPlayer;
    private final float hoverAltitude = 75f;
    private float anchorGroundY;
    private float postDivePause = 0f;

    public DivingHarpy(float x, float y) {
        super("Diving Harpy", x, y + 75f, 36f, 36f, 65, 85f);
        this.anchorGroundY = y;
        this.y = y + hoverAltitude;
        this.xpReward = 5; // Special enemy reward
        this.scoreType = com.Blasphemeows.score.EnemyScoreType.SPECIAL_REGIONAL;
    }

    @Override
    public void update(float delta, Player player) {
        updateStatusEffects(delta);
        if (isStunnedOrFrozen() || !isAlive() || player == null) {
            telegraphingAttack = false;
            // If stunned or frozen, fall to ground
            if (isStunnedOrFrozen() && y > anchorGroundY) {
                y = Math.max(anchorGroundY, y - 200f * delta);
            }
            return;
        }

        facingRight = player.getX() > x;
        stateTimer += delta;

        // Track the player's standing floor only when grounded (so jumping to hit the harpy never pushes it higher!)
        if (player.isGrounded()) {
            anchorGroundY = player.getY();
        }
        float dynamicHoverY = anchorGroundY + hoverAltitude;

        switch (state) {
            case HOVER:
                // Move towards player horizontally at reachable jump-attack height
                float targetHoverX = player.getX() + (facingRight ? -40f : 40f);
                x += (targetHoverX > x ? 1f : -1f) * moveSpeed * delta;
                float bobTargetY = dynamicHoverY + (float) Math.sin(stateTimer * 4f) * 8f;
                y += (bobTargetY - y) * Math.min(1f, 4.5f * delta);

                if (stateTimer >= 2.5f) {
                    state = State.WINDUP;
                    stateTimer = 0f;
                    targetX = player.getX();
                    targetY = player.getY();
                    hasHitPlayer = false;
                    telegraphingAttack = true;
                    System.out.println("🦅 [Diving Harpy] Locks onto the player before diving!");
                }
                break;

            case WINDUP:
                if (stateTimer >= 0.55f) {
                    state = State.DIVE;
                    stateTimer = 0f;
                    telegraphingAttack = false;
                }
                break;

            case DIVE:
                // High-speed dive dash towards targeted player position
                float dx = targetX - x;
                float dy = targetY - y;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);

                if (dist > 10f && stateTimer < 0.6f) {
                    x += (dx / dist) * 360f * delta;
                    y += (dy / dist) * 360f * delta;

                    // Contact damage during dive
                    if (!hasHitPlayer && Math.abs(player.getX() - x) < 32f && Math.abs(player.getY() - y) < 32f) {
                        player.takeDamage(18);
                        hasHitPlayer = true;
                    }
                } else {
                    state = State.RECOVER;
                    stateTimer = 0f;
                    postDivePause = 0.55f; // Brief punish window at low altitude after diving
                    telegraphingAttack = false;
                }
                break;

            case RECOVER:
                if (postDivePause > 0f) {
                    postDivePause -= delta;
                    break;
                }
                // Ascent back to reachable hover height above the player's ground level
                y += 120f * delta;
                if (y >= dynamicHoverY || stateTimer >= 1.4f) {
                    y = Math.min(y, dynamicHoverY);
                    state = State.HOVER;
                    stateTimer = 0f;
                }
                break;
        }
    }
}
