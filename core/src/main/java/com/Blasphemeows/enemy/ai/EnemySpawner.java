package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;

/** Membuat musuh baru di posisi tertentu (dipakai SummonAction). */
public interface EnemySpawner {
    Enemy spawn(float x, float y);
}
