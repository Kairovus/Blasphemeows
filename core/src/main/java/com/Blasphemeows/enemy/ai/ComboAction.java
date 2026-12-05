package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/**
 * Composite Pattern: satu aksi yang terdiri dari beberapa aksi lain yang dijalankan berurutan
 * (mis. combo 3 pukulan). Dari luar, ComboAction diperlakukan sama seperti aksi tunggal.
 */
public class ComboAction implements EnemyActionStrategy {
    private final EnemyActionStrategy[] steps;
    private final float cooldown;
    private int index;
    private boolean running;

    public ComboAction(float cooldown, EnemyActionStrategy... steps) {
        if (steps == null || steps.length == 0) {
            throw new IllegalArgumentException("ComboAction butuh minimal satu langkah");
        }
        this.cooldown = cooldown;
        this.steps = steps;
    }

    @Override
    public boolean isInRange(Enemy self, Player target) {
        return steps[0].isInRange(self, target);
    }

    @Override
    public float getCooldown() {
        return cooldown;
    }

    @Override
    public void begin(Enemy self, Player target) {
        index = 0;
        running = true;
        steps[0].begin(self, target);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        if (!running) return true;
        if (steps[index].update(self, target, delta)) {
            steps[index].end(self);
            index++;
            if (index >= steps.length) {
                running = false;
                return true;
            }
            steps[index].begin(self, target);
        }
        return false;
    }

    @Override
    public void end(Enemy self) {
        if (running && index < steps.length) {
            steps[index].end(self);
        }
        running = false;
    }

    /** Langkah combo yang sedang berjalan (0 = pukulan pertama). Dipakai renderer memilih frame. */
    public int getStepIndex() {
        return Math.min(index, steps.length - 1);
    }

    public int getStepCount() {
        return steps.length;
    }
}
