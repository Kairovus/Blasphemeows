package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/** State yang menjalankan satu EnemyActionStrategy sampai selesai, lalu kembali ke state asal. */
public class ActionState implements EnemyState {
    private final String name;
    private final EnemyActionStrategy action;
    private final EnemyState returnState;
    private boolean started;

    public ActionState(String name, EnemyActionStrategy action, EnemyState returnState) {
        this.name = name;
        this.action = action;
        this.returnState = returnState;
    }

    @Override
    public void enter(Enemy enemy) {
        started = false;
    }

    @Override
    public void update(Enemy enemy, Player player, float delta) {
        if (!started) {
            started = true;
            action.begin(enemy, player);
        }
        if (action.update(enemy, player, delta)) {
            enemy.changeState(returnState);
        }
    }

    @Override
    public void exit(Enemy enemy) {
        if (started) {
            action.end(enemy);
        }
        started = false;
    }

    @Override
    public String getName() {
        return name;
    }
}
