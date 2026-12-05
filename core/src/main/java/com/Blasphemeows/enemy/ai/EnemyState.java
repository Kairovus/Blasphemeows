package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/**
 * State Pattern (enemy side): satu kondisi perilaku musuh, misalnya Approach, Attack, atau Staggered.
 * Setiap musuh punya EnemyStateMachine sendiri sehingga transisi tidak menumpuk di satu method update().
 */
public interface EnemyState {
    void enter(Enemy enemy);

    void update(Enemy enemy, Player player, float delta);

    void exit(Enemy enemy);

    String getName();
}
