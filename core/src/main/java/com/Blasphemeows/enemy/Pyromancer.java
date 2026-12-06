package com.Blasphemeows.enemy;

import com.Blasphemeows.player.Player;

/**
 * Branch 3: Overgrown Spire - Magic Caster
 * Nature Wizard (dulu "Spire Pyromancer"): penyihir hutan bertopeng kayu yang MELAYANG pelan di udara.
 * Nggak menyerang langsung seperti Diving Harpy, tapi menjaga jarak lalu melempar orb energi
 * cyan-hijau yang meluncur ke arah posisi player.
 *
 * Alur serangan: CHARGE (orb membesar di tangan) -> lepas orb ke arah player -> RECOVER (tangan turun).
 * Main memilih frame sprite dari progres fase ini, jadi orb lepas dari tangan tepat saat proyektil muncul.
 */
public class Pyromancer extends Enemy {
    // ---- Melayang ----
    private static final float HOVER_HEIGHT = 70f;   // tinggi melayang dari lantai (px)
    private static final float BOB_AMPLITUDE = 6f;   // naik-turun pelan
    private static final float BOB_SPEED = 2.4f;     // kecepatan naik-turun (radian / detik)

    // ---- Jarak jaga ----
    private static final float KEEP_MIN = 150f;      // terlalu dekat -> mundur
    private static final float KEEP_MAX = 270f;      // terlalu jauh -> maju
    private static final float CAST_RANGE = 420f;    // cuma nembak kalau player dalam jarak ini

    // ---- Serangan orb ----
    public static final float CHARGE_TIME = 0.6f;    // frame cast 0..3
    public static final float RECOVER_TIME = 0.35f;  // frame cast 4..5
    private static final float CAST_INTERVAL = 2.6f;
    private static final float ORB_SPEED = 190f;     // kecepatan orb (px / detik)
    private static final float ORB_SIZE = 18f;
    private static final float ORB_LIFETIME = 3.5f;
    // Titik orb lepas dari tangan, relatif ke tengah badan (px dunia, sprite menghadap kanan)
    private static final float ORB_SPAWN_DX = 41f;
    private static final float ORB_SPAWN_DY = 7f;

    private final float baseY;
    private float hoverTime = 0f;
    private float castTimer = 0f;
    private boolean charging = false;
    private boolean recovering = false;
    private float phaseTimer = 0f;
    private boolean moving = false;

    public Pyromancer(float x, float y) {
        super("Nature Wizard", x, y, 36f, 62f, 70, 60f);
        this.baseY = y;
        this.y = y + HOVER_HEIGHT;
    }

    @Override
    public void update(float delta, Player player) {
        moving = false;
        updateStatusEffects(delta);

        // Tetap melayang (naik-turun pelan) walau sedang stun / beku
        hoverTime += delta;
        y = baseY + HOVER_HEIGHT + (float) Math.sin(hoverTime * BOB_SPEED) * BOB_AMPLITUDE;

        if (isStunnedOrFrozen() || !isAlive() || player == null) {
            charging = false;
            recovering = false;
            return;
        }

        float distToPlayer = Math.abs(player.getX() - x);

        // ---- Sedang ngecast: diam di tempat, arah hadap dikunci ----
        if (charging) {
            phaseTimer += delta;
            if (phaseTimer >= CHARGE_TIME) {
                fireOrb(player);
                charging = false;
                recovering = true;
                phaseTimer = 0f;
            }
            return;
        }
        if (recovering) {
            phaseTimer += delta;
            if (phaseTimer >= RECOVER_TIME) {
                recovering = false;
                phaseTimer = 0f;
            }
            return;
        }

        facingRight = player.getX() > x;

        // ---- Jaga jarak sambil melayang ----
        if (distToPlayer < KEEP_MIN) {
            x += (facingRight ? -1f : 1f) * moveSpeed * delta;
            moving = true;
        } else if (distToPlayer > KEEP_MAX) {
            x += (facingRight ? 1f : -1f) * moveSpeed * delta;
            moving = true;
        }

        castTimer += delta;
        if (castTimer >= CAST_INTERVAL && distToPlayer < CAST_RANGE) {
            castTimer = 0f;
            charging = true;
            phaseTimer = 0f;
            System.out.println("🌿✨ [Nature Wizard] Charging a spirit orb...");
        }
    }

    /** Lepas orb dari tangan, meluncur lurus ke arah tengah badan player saat itu. */
    private void fireOrb(Player player) {
        float cx = x + getWidth() / 2f;
        float cy = y + getHeight() / 2f;
        float sx = cx + (facingRight ? ORB_SPAWN_DX : -ORB_SPAWN_DX);
        float sy = cy + ORB_SPAWN_DY;

        float tx = player.getX() + player.getWidth() / 2f;
        float ty = player.getY() + player.getHeight() / 2f;
        float dx = tx - sx;
        float dy = ty - sy;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1f) { dx = facingRight ? 1f : -1f; dy = 0f; len = 1f; }
        float vx = dx / len * ORB_SPEED;
        float vy = dy / len * ORB_SPEED;

        spawnProjectile(new com.Blasphemeows.combat.Projectile(
            sx - ORB_SIZE / 2f, sy - ORB_SIZE / 2f, vx, vy, ORB_SIZE, ORB_LIFETIME, true,
            com.Blasphemeows.combat.Projectile.Type.FIREBALL
        ));
        System.out.println("🌿🔮 [Nature Wizard] Released a spirit orb toward the player!");
    }

    // ---- Dipakai Main buat milih animasi sprite ----
    public boolean isCasting() { return charging || recovering; }
    public boolean isCharging() { return charging; }
    public boolean isRecovering() { return recovering; }
    public boolean isMoving() { return moving; }
    public boolean facesRight() { return facingRight; }
    public float getChargeProgress() { return charging ? Math.min(1f, phaseTimer / CHARGE_TIME) : 0f; }
    public float getRecoverProgress() { return recovering ? Math.min(1f, phaseTimer / RECOVER_TIME) : 0f; }
}
