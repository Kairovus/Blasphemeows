package com.Blasphemeows.enemy;

import com.Blasphemeows.player.Player;

/**
 * Branch 2: Ashen Foundry - Ranged Enemy
 * SlagHurler: Uses tongs to hurl molten slag and crucible fire from afar.
 */
public class SlagHurler extends Enemy {
    private float tossTimer = 0f;
    private final float tossInterval = 3.2f;

    // Waktu animasi serangan (detik)
    private static final float WINDUP_TIME = 0.5f;   // ancang-ancang sebelum lempar
    private static final float RECOVER_TIME = 0.5f;  // muntah lava + bangkit
    private float recoverTimer = 0f;
    private boolean moving = false;

    public SlagHurler(float x, float y) {
        super("Slag Hurler", x, y, 36f, 50f, 100, 40f);
    }

    @Override
    public void update(float delta, Player player) {
        updateStatusEffects(delta);
        moving = false;
        if (isStunnedOrFrozen() || !isAlive() || player == null) return;

        tossTimer += delta;

        // Habis lempar: diam dulu sampai animasinya selesai
        if (recoverTimer > 0f) {
            recoverTimer -= delta;
            return;
        }

        // Ancang-ancang: diam, arah hadap dikunci
        if (!isWindingUp()) {
            facingRight = player.getX() > x;
            float distToPlayer = Math.abs(player.getX() - x);

            // Keep distance
            if (distToPlayer < 120f) {
                x += (facingRight ? -1f : 1f) * moveSpeed * delta;
                moving = true;
            } else if (distToPlayer > 280f) {
                x += (facingRight ? 1f : -1f) * moveSpeed * delta;
                moving = true;
            }
        }

        if (tossTimer >= tossInterval) {
            tossTimer = 0f;
            recoverTimer = RECOVER_TIME;
            facingRight = player.getX() > x;
            float spawnX = facingRight ? (x + width) : (x - 18f);
            float vx = (player.getX() - x) * 1.15f;
            float vy = 280f; // Lob upward in an arc!
            spawnProjectile(new com.Blasphemeows.combat.Projectile(
                spawnX, y + 45f, vx, vy, 22f, 3.0f, true, com.Blasphemeows.combat.Projectile.Type.MOLTEN_SLAG
            ));
            System.out.println("🔥 [Slag Hurler] Hurled an arcing glob of molten slag!");
        }
    }

    // ---------- Info buat animasi di Main ----------

    public boolean isMoving() { return moving; }

    public boolean facesRight() { return facingRight; }

    public boolean isWindingUp() { return recoverTimer <= 0f && tossTimer >= tossInterval - WINDUP_TIME; }

    public boolean isRecovering() { return recoverTimer > 0f; }

    public float getWindupProgress() {
        return Math.max(0f, Math.min(1f, (tossTimer - (tossInterval - WINDUP_TIME)) / WINDUP_TIME));
    }

    public float getRecoverProgress() {
        return Math.max(0f, Math.min(1f, 1f - recoverTimer / RECOVER_TIME));
    }
}
