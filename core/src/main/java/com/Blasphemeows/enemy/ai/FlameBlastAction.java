package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/**
 * Semburan api dari telapak tangan yang dibidik ke arah pemain.
 *
 * WINDUP   : musuh mengikuti posisi pemain dengan bidikan (dibatasi maxAngle ke atas/bawah).
 *            Pada {@code lockAt} bagian akhir ancang-ancang, bidikan dikunci, jadi pemain masih sempat menghindar.
 * ACTIVE   : semburan menyala. Hitbox berbentuk "kapsul" miring mengikuti gambar api:
 *            tebal di dekat telapak, menipis ke ujung. Satu semburan hanya mengenai pemain sekali.
 * RECOVERY : musuh terbuka untuk diserang.
 */
public class FlameBlastAction implements EnemyActionStrategy {
    public enum Phase { WINDUP, ACTIVE, RECOVERY }

    private final float minRange;
    private final float maxRange;
    private final float windup;
    private final float lockAt;
    private final float active;
    private final float recovery;
    private final float cooldown;
    private final float damage;
    private final float length;
    private final float baseRadius;
    private final float tipRadius;
    private final float palmOffsetX;
    private final float palmOffsetY;
    private final float maxAngleDeg;

    private Phase phase = Phase.WINDUP;
    private float timer;
    private float aimDeg;          // sudut bidikan relatif arah hadap: + ke atas, - ke bawah
    private boolean aimLocked;
    private boolean connected;

    /**
     * @param palmOffsetX jarak horizontal telapak dari tengah badan (ke arah hadap)
     * @param palmOffsetY tinggi telapak dari kaki
     */
    public FlameBlastAction(float minRange, float maxRange, float windup, float lockAt, float active,
                            float recovery, float cooldown, float damage, float length,
                            float baseRadius, float tipRadius, float palmOffsetX, float palmOffsetY,
                            float maxAngleDeg) {
        this.minRange = minRange;
        this.maxRange = maxRange;
        this.windup = windup;
        this.lockAt = lockAt;
        this.active = active;
        this.recovery = recovery;
        this.cooldown = cooldown;
        this.damage = damage;
        this.length = length;
        this.baseRadius = baseRadius;
        this.tipRadius = tipRadius;
        this.palmOffsetX = palmOffsetX;
        this.palmOffsetY = palmOffsetY;
        this.maxAngleDeg = maxAngleDeg;
    }

    @Override
    public boolean isInRange(Enemy self, Player target) {
        float dist = Math.abs(target.getX() - self.getX());
        return dist >= minRange && dist <= maxRange;
    }

    @Override
    public float getCooldown() {
        return cooldown;
    }

    @Override
    public void begin(Enemy self, Player target) {
        phase = Phase.WINDUP;
        timer = 0f;
        aimLocked = false;
        connected = false;
        self.lockFacing(true);
        self.setTelegraphing(true);
        aimAt(self, target, 1f);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        timer += delta;
        switch (phase) {
            case WINDUP:
                if (!aimLocked) {
                    aimAt(self, target, Math.min(1f, delta * 10f)); // mengikuti dengan halus
                    if (timer >= windup * lockAt) aimLocked = true;
                }
                if (timer >= windup) {
                    phase = Phase.ACTIVE;
                    timer = 0f;
                    self.setTelegraphing(false);
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_FLAME);
                }
                return false;
            case ACTIVE:
                if (!connected && hits(self, target)) {
                    connected = true;
                    target.takeDamage((int) damage);
                }
                if (timer >= active) {
                    phase = Phase.RECOVERY;
                    timer = 0f;
                }
                return false;
            case RECOVERY:
            default:
                return timer >= recovery;
        }
    }

    private void aimAt(Enemy self, Player target, float blend) {
        float dir = self.isFacingRight() ? 1f : -1f;
        float dx = (target.getX() + target.getWidth() / 2f - getOriginX(self)) * dir;
        float dy = target.getY() + target.getHeight() / 2f - getOriginY(self);
        float want = (float) Math.toDegrees(Math.atan2(dy, Math.max(20f, dx)));
        want = Math.max(-maxAngleDeg, Math.min(maxAngleDeg, want));
        aimDeg += (want - aimDeg) * blend;
    }

    /** Uji tabrakan kapsul miring (dicek sebagai deretan lingkaran) dengan kotak pemain. */
    private boolean hits(Enemy self, Player p) {
        float ox = getOriginX(self);
        float oy = getOriginY(self);
        float dir = self.isFacingRight() ? 1f : -1f;
        float rad = (float) Math.toRadians(aimDeg);
        float ux = (float) Math.cos(rad) * dir;
        float uy = (float) Math.sin(rad);
        int samples = 12;
        for (int i = 0; i <= samples; i++) {
            float t = i / (float) samples;
            float cx = ox + ux * length * t;
            float cy = oy + uy * length * t;
            float r = baseRadius + (tipRadius - baseRadius) * t;
            float nx = Math.max(p.getX(), Math.min(cx, p.getX() + p.getWidth()));
            float ny = Math.max(p.getY(), Math.min(cy, p.getY() + p.getHeight()));
            float ddx = cx - nx;
            float ddy = cy - ny;
            if (ddx * ddx + ddy * ddy <= r * r) return true;
        }
        return false;
    }

    @Override
    public void end(Enemy self) {
        self.lockFacing(false);
        self.setTelegraphing(false);
    }

    // ---- info untuk renderer ----
    public Phase getPhase() { return phase; }
    public float getPhaseTime() { return timer; }
    public float getAimDeg() { return aimDeg; }
    public boolean isAimLocked() { return aimLocked; }
    public float getLength() { return length; }
    public float getBaseRadius() { return baseRadius; }
    public float getTipRadius() { return tipRadius; }
    public float getOriginX(Enemy self) {
        float dir = self.isFacingRight() ? 1f : -1f;
        return self.getX() + self.getWidth() / 2f + dir * palmOffsetX;
    }
    public float getOriginY(Enemy self) {
        return self.getY() + palmOffsetY;
    }
}
