package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Beberapa zona serangan dari atas (daun/ranting jatuh, bola es jatuh) di sekitar pemain.
 * Telegraph = bayangan di lantai, lalu zona aktif sebentar.
 *  - RANDOM_AROUND_PLAYER : zona pertama tepat di pemain, sisanya acak dalam jarak {@code spread}.
 *  - LINE_WITH_GAP        : zona berjajar rata dari kiri ke kanan pemain, satu posisi acak dikosongkan
 *                           sebagai celah aman. Semua muncul bersamaan.
 */
public class ZoneBarrageAction implements EnemyActionStrategy {
    public enum Mode { RANDOM_AROUND_PLAYER, LINE_WITH_GAP }

    private final Mode mode;
    private final int count;
    private final float interval;
    private final float windup;
    private final float telegraph;
    private final float active;
    private final float recovery;
    private final float damage;
    private final float width;
    private final float height;
    private final float spread;
    private final float cooldown;
    private final float maxRange;
    private final Random random = new Random();

    private final List<Hitbox> zones = new ArrayList<Hitbox>();
    private final List<Boolean> landed = new ArrayList<Boolean>();
    private final List<Boolean> impacted = new ArrayList<Boolean>();
    private final List<Float> plannedX = new ArrayList<Float>();
    private float timer;
    private int spawned;
    private float baseY;

    public ZoneBarrageAction(Mode mode, int count, float interval, float windup, float telegraph, float active,
                             float recovery, float damage, float width, float height, float spread,
                             float cooldown, float maxRange) {
        this.mode = mode;
        this.count = count;
        this.interval = interval;
        this.windup = windup;
        this.telegraph = telegraph;
        this.active = active;
        this.recovery = recovery;
        this.damage = damage;
        this.width = width;
        this.height = height;
        this.spread = spread;
        this.cooldown = cooldown;
        this.maxRange = maxRange;
    }

    /** Untuk animasi: waktu sejak serangan dimulai, lama ancang-ancang, dan rentang munculnya semua zona. */
    public float getElapsed() { return timer; }
    public float getWindup() { return windup; }
    public float getSpawnSpan() { return mode == Mode.LINE_WITH_GAP ? 0f : (getPlannedZoneCount() - 1) * interval; }

    @Override
    public boolean isInRange(Enemy self, Player target) {
        return Math.abs(target.getX() - self.getX()) <= maxRange;
    }

    @Override
    public float getCooldown() {
        return cooldown;
    }

    @Override
    public void begin(Enemy self, Player target) {
        timer = 0f;
        spawned = 0;
        clear(self);
        plannedX.clear();
        self.setTelegraphing(true);
        baseY = self.getGroundY();
        float px = target.getX() + target.getWidth() / 2f;
        if (mode == Mode.LINE_WITH_GAP) {
            int gap = random.nextInt(count);
            for (int i = 0; i < count; i++) {
                if (i == gap) continue;
                float t = count == 1 ? 0.5f : i / (float) (count - 1);
                plannedX.add(px - spread + 2f * spread * t);
            }
        }
    }

    public int getPlannedZoneCount() {
        return mode == Mode.LINE_WITH_GAP ? count - 1 : count;
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        timer += delta;
        if (timer < windup) return false;
        self.setTelegraphing(false);
        float t = timer - windup;
        int total = getPlannedZoneCount();
        while (spawned < total && (mode == Mode.LINE_WITH_GAP || t >= spawned * interval)) {
            float cx;
            if (mode == Mode.LINE_WITH_GAP) {
                cx = plannedX.get(spawned);
            } else {
                float px = target.getX() + target.getWidth() / 2f;
                cx = spawned == 0 ? px : px + (random.nextFloat() * 2f - 1f) * spread;
            }
            Hitbox zone = new Hitbox(cx - width / 2f, baseY, width, height, damage, telegraph, active, recovery, false);
            zones.add(zone);
            landed.add(Boolean.FALSE);
            impacted.add(Boolean.FALSE);
            self.getExtraAttackHitboxes().add(zone);
            spawned++;
        }
        boolean allDone = spawned >= total;
        boolean playedThisFrame = false;
        for (int i = 0; i < zones.size(); i++) {
            Hitbox zone = zones.get(i);
            zone.update(delta);
            if (!impacted.get(i) && zone.isDamageActive()) {
                impacted.set(i, Boolean.TRUE);
                if (!playedThisFrame) {
                    playedThisFrame = true;
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_SLAM);
                }
            }
            if (!landed.get(i) && zone.isDamageActive()
                    && zone.overlaps(target.getX(), target.getY(), target.getWidth(), target.getHeight())) {
                landed.set(i, Boolean.TRUE);
                target.takeDamage((int) damage);
            }
            if (!zone.isFinished()) allDone = false;
        }
        return allDone;
    }

    private void clear(Enemy self) {
        self.getExtraAttackHitboxes().removeAll(zones);
        zones.clear();
        landed.clear();
        impacted.clear();
    }

    @Override
    public void end(Enemy self) {
        clear(self);
        self.setTelegraphing(false);
    }
}
