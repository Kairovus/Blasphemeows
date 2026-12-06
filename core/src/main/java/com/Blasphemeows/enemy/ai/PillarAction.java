package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Pilar dari tanah, beberapa kali berurutan. Tiap pilar mengunci posisi pemain saat dimunculkan,
 * diberi telegraph, lalu aktif sebentar. Pemain harus terus bergerak supaya tidak terkena.
 */
public class PillarAction implements EnemyActionStrategy {
    private final int count;
    private final float interval;
    private final float telegraph;
    private final float active;
    private final float recovery;
    private final float damage;
    private final float width;
    private final float height;
    private final float cooldown;
    private final float maxRange;

    private final List<Hitbox> pillars = new ArrayList<Hitbox>();
    private final List<Boolean> landed = new ArrayList<Boolean>();
    private final List<Boolean> erupted = new ArrayList<Boolean>();
    private float timer;
    private int spawned;

    public PillarAction(int count, float interval, float telegraph, float active, float recovery,
                        float damage, float width, float height, float cooldown, float maxRange) {
        this.count = count;
        this.interval = interval;
        this.telegraph = telegraph;
        this.active = active;
        this.recovery = recovery;
        this.damage = damage;
        this.width = width;
        this.height = height;
        this.cooldown = cooldown;
        this.maxRange = maxRange;
    }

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
        clearPillars(self);
        self.lockFacing(true);
        self.setTelegraphing(true);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        timer += delta;
        while (spawned < count && timer >= spawned * interval) {
            float px = target.getX() + target.getWidth() / 2f - width / 2f;
            Hitbox pillar = new Hitbox(px, target.getY(), width, height, damage, telegraph, active, recovery, false);
            pillars.add(pillar);
            landed.add(Boolean.FALSE);
            erupted.add(Boolean.FALSE);
            self.getExtraAttackHitboxes().add(pillar);
            spawned++;
        }

        boolean allDone = spawned >= count;
        for (int i = 0; i < pillars.size(); i++) {
            Hitbox pillar = pillars.get(i);
            pillar.update(delta);
            if (!erupted.get(i) && pillar.isDamageActive()) {
                erupted.set(i, Boolean.TRUE);
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_FLAME);
            }
            if (!landed.get(i) && pillar.isDamageActive()
                    && pillar.overlaps(target.getX(), target.getY(), target.getWidth(), target.getHeight())) {
                landed.set(i, Boolean.TRUE); // satu pilar hanya mengenai sekali
                target.takeDamage((int) damage);
            }
            if (!pillar.isFinished()) allDone = false;
        }
        if (spawned >= count) self.setTelegraphing(false);
        return allDone;
    }

    private void clearPillars(Enemy self) {
        self.getExtraAttackHitboxes().removeAll(pillars);
        pillars.clear();
        landed.clear();
        erupted.clear();
    }

    @Override
    public void end(Enemy self) {
        clearPillars(self);
        self.lockFacing(false);
        self.setTelegraphing(false);
    }
}
