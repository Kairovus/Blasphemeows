package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/**
 * Menyimpan state aktif sebuah musuh dan menangani transisi antar state.
 * Initial state dipakai sebagai "kondisi aman": musuh kembali ke sana saat di-stun, di-freeze, atau di-stagger.
 */
public class EnemyStateMachine {
    private EnemyState initialState;
    private EnemyState currentState;

    public void start(Enemy enemy, EnemyState initial) {
        this.initialState = initial;
        changeState(enemy, initial);
    }

    public void changeState(Enemy enemy, EnemyState next) {
        if (next == null) return;
        if (currentState != null) currentState.exit(enemy);
        currentState = next;
        currentState.enter(enemy);
    }

    public void update(Enemy enemy, Player player, float delta) {
        if (currentState != null) currentState.update(enemy, player, delta);
    }

    /** Dipanggil saat musuh terinterupsi (stun/freeze). Membatalkan aksi yang sedang berjalan. */
    public void interrupt(Enemy enemy) {
        if (initialState != null && currentState != initialState) {
            changeState(enemy, initialState);
        }
    }

    public EnemyState getCurrentState() {
        return currentState;
    }

    public String getCurrentStateName() {
        return currentState != null ? currentState.getName() : "None";
    }
}
