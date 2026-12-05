package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * State dasar musuh: bergerak memakai EnemyMovementStrategy sambil menunggu salah satu aksi
 * (EnemyActionStrategy) siap dipakai. Opsi dicek berurutan, jadi urutan menentukan prioritas.
 */
public class ApproachState implements EnemyState {
    private static class Option {
        final EnemyActionStrategy action;
        final ActionState state;
        float timer;

        Option(EnemyActionStrategy action, ActionState state) {
            this.action = action;
            this.state = state;
        }
    }

    private final String name;
    private final EnemyMovementStrategy movement;
    private final List<Option> options = new ArrayList<Option>();

    public ApproachState(String name, EnemyMovementStrategy movement) {
        this.name = name;
        this.movement = movement;
    }

    /** Mendaftarkan aksi beserta ActionState-nya; setelah aksi selesai, ActionState kembali ke state ini. */
    public ApproachState addOption(EnemyActionStrategy action, String stateName) {
        ActionState state = new ActionState(stateName, action, this);
        options.add(new Option(action, state));
        return this;
    }

    /** Memberi cooldown awal (detik) pada aksi ke-{@code index}, misalnya agar serangan pertama tidak langsung muncul. */
    public ApproachState setInitialTimer(int index, float seconds) {
        options.get(index).timer = seconds;
        return this;
    }

    @Override
    public void enter(Enemy enemy) {
        enemy.setTelegraphing(false);
    }

    @Override
    public void update(Enemy enemy, Player player, float delta) {
        movement.move(enemy, player, delta);
        for (Option option : options) {
            option.timer += delta;
        }
        for (Option option : options) {
            if (option.timer >= option.action.getCooldown() && option.action.isInRange(enemy, player)) {
                option.timer = 0f;
                enemy.changeState(option.state);
                return;
            }
        }
    }

    @Override
    public void exit(Enemy enemy) {
    }

    @Override
    public String getName() {
        return name;
    }
}
