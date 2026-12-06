package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Memanggil bawahan. Musuh yang dipanggil masuk ke daftar musuh aktif lewat Enemy.queueSpawn(),
 * dan jumlah yang hidup bersamaan dibatasi {@code maxAlive}.
 */
public class SummonAction implements EnemyActionStrategy {
    private final EnemySpawner spawner;
    private final int perCast;
    private final int maxAlive;
    private final float windup;
    private final float recovery;
    private final float cooldown;
    private final float spread;
    private final List<Enemy> summoned = new ArrayList<Enemy>();
    private float timer;
    private boolean done;

    public SummonAction(EnemySpawner spawner, int perCast, int maxAlive, float spread,
                        float windup, float recovery, float cooldown) {
        this.spawner = spawner;
        this.perCast = perCast;
        this.maxAlive = maxAlive;
        this.spread = spread;
        this.windup = windup;
        this.recovery = recovery;
        this.cooldown = cooldown;
    }

    private int alive() {
        for (int i = summoned.size() - 1; i >= 0; i--) {
            if (!summoned.get(i).isAlive()) summoned.remove(i);
        }
        return summoned.size();
    }

    @Override
    public boolean isInRange(Enemy self, Player target) {
        return alive() < maxAlive;
    }

    @Override
    public float getCooldown() {
        return cooldown;
    }

    @Override
    public void begin(Enemy self, Player target) {
        timer = 0f;
        done = false;
        self.setTelegraphing(true);
    }

    @Override
    public boolean update(Enemy self, Player target, float delta) {
        timer += delta;
        if (!done && timer >= windup) {
            done = true;
            self.setTelegraphing(false);
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_SUMMON);
            float cx = self.getX() + self.getWidth() / 2f;
            for (int i = 0; i < perCast && alive() < maxAlive; i++) {
                float offset = (i % 2 == 0 ? -1f : 1f) * spread * (1 + i / 2);
                Enemy minion = spawner.spawn(cx + offset, self.getGroundY());
                if (minion != null) {
                    summoned.add(minion);
                    self.queueSpawn(minion);
                }
            }
        }
        return done && timer >= windup + recovery;
    }

    @Override
    public void end(Enemy self) {
        self.setTelegraphing(false);
    }
}
