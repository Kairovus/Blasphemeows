package com.Blasphemeows.enemy;

import com.Blasphemeows.player.Player;

/**
 * Branch 1: The Forgotten Temple - Ranged Enemy
 * ShurikenNinja: Keeps distance, throws shurikens, and executes evasive rolls when pressured.
 */
public class ShurikenNinja extends Enemy {
    private float throwTimer = 0f;
    private final float throwInterval = 2.0f;
    private float escapeDashTimer = 0f;

    // --- Animasi lempar: 10 frame x 0.06s. Shuriken dilepas di frame ke-2 (swoosh) ---
    private static final float THROW_ANIM_DURATION = 0.60f;
    private static final float THROW_RELEASE_TIME = 0.06f;
    private boolean throwing = false;
    private boolean throwSpawned = false;
    private float throwAnimTimer = 0f;

    // --- Guling menghindar: 16 frame x 0.03s, total jarak tetap 120px seperti sebelumnya ---
    private static final float ROLL_DURATION = 0.48f;
    private static final float ROLL_DISTANCE = 120f;
    private boolean rolling = false;
    private float rollTimer = 0f;
    private float rollDir = 1f;

    // --- Jalan (menjaga jarak) = guling pelan; renderer membaca flag ini ---
    private boolean moving = false;
    private float moveDir = 1f;

    public ShurikenNinja(float x, float y) {
        super("Shuriken Ninja", x, y, 28f, 44f, 45, 95f);
    }

    @Override
    public void update(float delta, Player player) {
        updateStatusEffects(delta);
        moving = false;
        if (isStunnedOrFrozen() || !isAlive() || player == null) {
            throwing = false;
            rolling = false;
            return;
        }

        // Sedang guling menghindar: bergerak mulus menjauh sampai animasi selesai
        if (rolling) {
            rollTimer += delta;
            x += rollDir * (ROLL_DISTANCE / ROLL_DURATION) * delta;
            if (rollTimer >= ROLL_DURATION) {
                rolling = false;
            }
            return;
        }

        facingRight = player.getX() > x;
        float distToPlayer = Math.abs(player.getX() - x);

        escapeDashTimer += delta;
        // Evasive roll if player gets within close quarters
        if (distToPlayer < 70f && escapeDashTimer >= 3.0f) {
            escapeDashTimer = 0f;
            throwing = false; // batalkan lemparan yang sedang berjalan
            rolling = true;
            rollTimer = 0f;
            rollDir = facingRight ? -1f : 1f; // menjauh dari player
            System.out.println("💨 [Shuriken Ninja] Evasive smoke roll backwards!");
            return;
        }

        // Sedang animasi lempar: diam di tempat, lepas shuriken di frame release
        if (throwing) {
            throwAnimTimer += delta;
            if (!throwSpawned && throwAnimTimer >= THROW_RELEASE_TIME) {
                throwSpawned = true;
                float spawnX = facingRight ? (x + width) : (x - 14f);
                float vx = facingRight ? 290f : -290f;
                spawnProjectile(new com.Blasphemeows.combat.Projectile(
                    spawnX, y + 20f, vx, 0f, 12f, 2.5f, true, com.Blasphemeows.combat.Projectile.Type.SHURIKEN
                ));
                System.out.println("🗡️ [Shuriken Ninja] Threw a razor shuriken projectile!");
            }
            if (throwAnimTimer >= THROW_ANIM_DURATION) {
                throwing = false;
            }
            return;
        }

        // Maintain distance (around 150-250px)
        if (distToPlayer < 140f) {
            moveDir = facingRight ? -1f : 1f;
            moving = true;
            x += moveDir * moveSpeed * delta;
        } else if (distToPlayer > 260f) {
            moveDir = facingRight ? 1f : -1f;
            moving = true;
            x += moveDir * moveSpeed * delta;
        }

        // Mulai lempar shuriken
        throwTimer += delta;
        if (throwTimer >= throwInterval) {
            throwTimer = 0f;
            throwing = true;
            throwSpawned = false;
            throwAnimTimer = 0f;
        }
    }

    /** True saat Ninja sedang guling menghindar (renderer pakai animasi ninja_roll). */
    public boolean isRolling() {
        return rolling;
    }

    /** Arah guling: +1 = ke kanan, -1 = ke kiri (renderer menghadapkan sprite ke arah ini). */
    public float getRollDir() {
        return rollDir;
    }

    /** True saat Ninja sedang animasi melempar (renderer pakai animasi ninja_attack). */
    public boolean isThrowing() {
        return throwing;
    }

    /** True saat Ninja berpindah menjaga jarak (renderer pakai animasi ninja_walk = guling). */
    public boolean isMoving() {
        return moving;
    }

    /** Arah jalan: +1 = ke kanan, -1 = ke kiri. */
    public float getMoveDir() {
        return moveDir;
    }
}
