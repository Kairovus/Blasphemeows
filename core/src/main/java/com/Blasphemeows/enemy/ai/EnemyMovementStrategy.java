package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/**
 * Strategy Pattern: cara sebuah musuh bergerak terhadap posisi pemain
 * (mengejar, menjaga jarak, melayang). Dapat ditukar tanpa mengubah class musuhnya.
 */
public interface EnemyMovementStrategy {
    void move(Enemy self, Player target, float delta);
}
