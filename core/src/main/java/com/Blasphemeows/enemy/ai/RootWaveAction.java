package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Deretan duri akar yang merambat lurus dari depan musuh ke arah hadapnya, satu per satu.
 * Tiap duri punya telegraph singkat lalu aktif. Pemain menghindar dengan melompati ujung duri atau dash.
 */
public class RootWaveAction implements EnemyActionStrategy {
    private final int count;
    private final float spacing;
    private final float firstOffset;
    private final float stepInterval;
    private final float windup;
    private final float telegraph;
    private final float active;
    private final float recovery;
    private final float damage;
    private final float width;
    private final float height;
    private final float cooldown;
    private final float minRange;
    private final float maxRange;

    private final List<Hitbox> spikes = new ArrayList<Hitbox>();
    private final List<Boolean> landed = new ArrayList<Boolean>();
    private float timer;
    private int spawned;
    private float originX;
    private float dir;
    private boolean waveSoundPlayed;

    public RootWaveAction(int count, float spacing, float firstOffset, float stepInterval, float windup,
                          float telegraph, float active, float recovery, float damage,
                          float width, float height, float cooldown, float minRange, float maxRange) {
        this.count = count;
        this.spacing = spacing;
        this.firstOffset = firstOffset;
        this.stepInterval = stepInterval;
        this.windup = windup;
        this.telegraph = telegraph;
        this.active = active;
        this.recovery = recovery;
        this.damage = damage;
        this.width = width;
        this.height = height;
        this.cooldown = cooldown;
        this.minRange = minRange;
        this.maxRange = maxRange;
    }

    /** Untuk animasi: waktu sejak serangan dimulai, lama ancang-ancang, dan rentang munculnya semua zona. */
    public float getElapsed() { return timer; }
    public float getWindup() { return windup; }
    public float getSpawnSpan() { return (count - 1) * stepInterval; }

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
        timer = 0f;
        spawned = 0;
        waveSoundPlayed = false;
        clear(self);
        self.lockFacing(true);
        self.setTelegraphing(true);
        dir = self.isFacingRight() ? 1f : -1f;
        originX = self.getX() + self.getWidth() / 2f + dir * (self.getWidth() / 2f);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        timer += delta;
        if (timer < windup) return false;
        self.setTelegraphing(false);
        if (!waveSoundPlayed) {
            waveSoundPlayed = true;
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_ROOT);
        }

        float t = timer - windup;
        while (spawned < count && t >= spawned * stepInterval) {
            float cx = originX + dir * (firstOffset + spawned * spacing);
            Hitbox spike = new Hitbox(cx - width / 2f, self.getGroundY(), width, height,
                    damage, telegraph, active, recovery, false);
            spikes.add(spike);
            landed.add(Boolean.FALSE);
            self.getExtraAttackHitboxes().add(spike);
            spawned++;
        }

        boolean allDone = spawned >= count;
        for (int i = 0; i < spikes.size(); i++) {
            Hitbox spike = spikes.get(i);
            spike.update(delta);
            if (!landed.get(i) && spike.isDamageActive()
                    && spike.overlaps(target.getX(), target.getY(), target.getWidth(), target.getHeight())) {
                landed.set(i, Boolean.TRUE);
                target.takeDamage((int) damage);
            }
            if (!spike.isFinished()) allDone = false;
        }
        return allDone;
    }

    private void clear(Enemy self) {
        self.getExtraAttackHitboxes().removeAll(spikes);
        spikes.clear();
        landed.clear();
    }

    @Override
    public void end(Enemy self) {
        clear(self);
        self.lockFacing(false);
        self.setTelegraphing(false);
    }
}
