package com.Blasphemeows.enemy;

import com.Blasphemeows.player.Player;

/**
 * Branch 1: The Forgotten Temple - Melee Enemy
 * TempleMonk: Fast, agile martial artist with active dash strikes.
 */
public class TempleMonk extends Enemy {
    private float dashCooldown = 2.5f;
    private float dashTimer = 0f;
    private boolean isDashing = false;
    private float dashDuration = 0.25f;
    private float currentDashTime = 0f;
    private float punchAnimTimer = 0f; // untuk animasi serangan tusuk (dipakai renderer)

    public TempleMonk(float x, float y) {
        super("Temple Monk", x, y, 32f, 48f, 65, 110f);
    }

    @Override
    public void update(float delta, Player player) {
        updateStatusEffects(delta);
        if (punchAnimTimer > 0f) punchAnimTimer -= delta;
        if (isStunnedOrFrozen() || !isAlive() || player == null) {
            isDashing = false;
            clearAttackHitbox();
            return;
        }

        facingRight = player.getX() > x;
        float distToPlayer = Math.abs(player.getX() - x);

        if (isDashing) {
            currentDashTime += delta;
            x += (facingRight ? 1f : -1f) * 320f * delta;

            if (currentAttackHitbox == null || currentAttackHitbox.isFinished()) {
                float hbW = 44f;
                float hbH = 40f;
                float hbX = facingRight ? (x + width) : (x - hbW);
                currentAttackHitbox = new com.Blasphemeows.combat.Hitbox(hbX, y + 4f, hbW, hbH, 14f, 0.01f, dashDuration, 0.1f, false);
            } else {
                float hbX = facingRight ? (x + width) : (x - currentAttackHitbox.getWidth());
                currentAttackHitbox.setPosition(hbX, y + 4f);
                currentAttackHitbox.update(delta);
            }

            // Deal contact damage on dash
            if (distToPlayer < 36f && Math.abs(player.getY() - y) < 40f) {
                player.takeDamage(14);
            }

            if (currentDashTime >= dashDuration) {
                isDashing = false;
                dashTimer = 0f;
                clearAttackHitbox();
            }
            return;
        }

        dashTimer += delta;
        if (dashTimer >= dashCooldown && distToPlayer < 240f && distToPlayer > 50f) {
            // Trigger rapid martial arts dash towards player
            isDashing = true;
            currentDashTime = 0f;
            System.out.println("🥋 [Temple Monk] Palm Dash towards player!");
            return;
        }

        // Standard movement towards player
        if (distToPlayer > 40f) {
            x += (facingRight ? 1f : -1f) * moveSpeed * delta;
        } else {
            // Normal melee punch
            dashTimer += delta;
            if (dashTimer >= 1.2f) {
                dashTimer = 0f;
                player.takeDamage(10);
                punchAnimTimer = 0.36f; // = 4 frame x 0.09s
                System.out.println("👊 [Temple Monk] Landed a monastery strike!");
            }
        }
    }

    /** True saat Monk sedang Palm Dash (renderer pakai animasi monk_dash). */
    public boolean isDashing() {
        return isDashing;
    }

    /** True sebentar setelah Monk memukul/menusuk (renderer pakai animasi monk_attack). */
    public boolean isPunching() {
        return punchAnimTimer > 0f;
    }
}
