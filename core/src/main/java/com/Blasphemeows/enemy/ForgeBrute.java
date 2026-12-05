package com.Blasphemeows.enemy;

import com.Blasphemeows.player.Player;

/**
 * Branch 2: Ashen Foundry - Melee Enemy
 * ForgeBrute: Slow, tanky behemoth wielding an iron forge hammer. Heavy damage.
 * Visual: Lionhead blacksmith sprite (idle / walk / attack).
 */
public class ForgeBrute extends Enemy {
    private float swingTimer = 0f;
    private final float swingCooldown = 2.8f;
    private boolean isWindingUp = false;
    private float windupTimer = 0f;

    // Durasi fase serangan. Animasi attack Lionhead (28 frame) dibagi 2:
    //  - frame 0..10  = ancang-ancang (angkat gada)  -> diputar selama WINDUP_TIME
    //  - frame 11..27 = gada menghantam tanah + bangkit lagi -> diputar selama RECOVER_TIME
    // Damage masuk tepat di akhir windup (frame 11-12 = gada kena tanah).
    public static final float WINDUP_TIME = 0.8f;
    public static final float RECOVER_TIME = 1.0f;

    private boolean isRecovering = false;
    private float recoverTimer = 0f;
    private boolean moving = false;

    public ForgeBrute(float x, float y) {
        super("Forge Brute", x, y, 48f, 60f, 160, 45f); // High HP (160), slow speed (45)
    }

    @Override
    public void update(float delta, Player player) {
        moving = false;
        updateStatusEffects(delta);
        if (isStunnedOrFrozen() || !isAlive() || player == null) {
            isWindingUp = false;
            isRecovering = false;
            clearAttackHitbox();
            return;
        }

        float distToPlayer = Math.abs(player.getX() - x);

        if (isWindingUp) {
            // Arah hadap dikunci selama serangan biar sprite nggak kebalik di tengah ayunan
            windupTimer += delta;

            if (currentAttackHitbox == null || currentAttackHitbox.isFinished()) {
                float hbW = 72f;
                float hbH = 50f;
                float hbX = facingRight ? (x + width) : (x - hbW);
                currentAttackHitbox = new com.Blasphemeows.combat.Hitbox(hbX, y, hbW, hbH, 32f, 0.8f, 0.25f, 0.3f, true);
            } else {
                float hbX = facingRight ? (x + width) : (x - currentAttackHitbox.getWidth());
                currentAttackHitbox.setPosition(hbX, y);
                currentAttackHitbox.update(delta);
            }

            // Visual telegraph: heavy hammer raised
            if (windupTimer >= WINDUP_TIME) {
                isWindingUp = false;
                windupTimer = 0f;
                // Deliver hammer smash
                boolean playerInFront = facingRight ? player.getX() >= x - 10f : player.getX() <= x + 10f;
                if (playerInFront && distToPlayer < 70f && Math.abs(player.getY() - y) < 40f) {
                    player.takeDamage(32); // Heavy damage!
                    System.out.println("🔨💥 [Forge Brute] HEAVY FORGE SMASH! Crushed player for 32 damage!");
                }
                clearAttackHitbox();
                // Gada nancep di tanah -> brute diam sebentar sambil bangkit (celah buat player menyerang)
                isRecovering = true;
                recoverTimer = 0f;
            }
            return;
        }

        if (isRecovering) {
            recoverTimer += delta;
            if (recoverTimer >= RECOVER_TIME) {
                isRecovering = false;
                recoverTimer = 0f;
            }
            return;
        }

        facingRight = player.getX() > x;

        swingTimer += delta;
        if (distToPlayer < 60f && swingTimer >= swingCooldown) {
            swingTimer = 0f;
            isWindingUp = true;
            windupTimer = 0f;
            System.out.println("⚠️ [Forge Brute] Raising heavy forge hammer (windup)...");
            return;
        }

        if (distToPlayer >= 50f) {
            x += (facingRight ? 1f : -1f) * moveSpeed * delta;
            moving = true;
        }
    }

    // ---- Dipakai Main buat milih animasi sprite ----
    public boolean isWindingUp() { return isWindingUp; }
    public boolean isRecovering() { return isRecovering; }
    public boolean isMoving() { return moving; }
    public boolean facesRight() { return facingRight; }

    /** 0..1 progres ancang-ancang. */
    public float getWindupProgress() { return Math.min(1f, windupTimer / WINDUP_TIME); }

    /** 0..1 progres fase hantam + bangkit. */
    public float getRecoverProgress() { return Math.min(1f, recoverTimer / RECOVER_TIME); }
}
