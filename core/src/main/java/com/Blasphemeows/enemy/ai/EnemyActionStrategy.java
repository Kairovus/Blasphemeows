package com.Blasphemeows.enemy.ai;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.player.Player;

/**
 * Strategy Pattern: satu aksi yang dapat dilakukan musuh (serangan melee, lemparan proyektil,
 * dash, summon, dll). Siklusnya: isInRange -> begin -> update berulang sampai true -> end.
 */
public interface EnemyActionStrategy {
    /** Apakah aksi ini boleh dimulai terhadap pemain saat ini (jarak/kondisi). */
    boolean isInRange(Enemy self, Player target);

    /** Jeda minimum (detik) sejak aksi ini selesai sebelum boleh dipakai lagi. */
    float getCooldown();

    void begin(Enemy self, Player target);

    /** @return true jika aksi sudah selesai sepenuhnya (termasuk recovery). */
    boolean update(Enemy self, Player target, float delta);

    /** Dipanggil saat aksi selesai atau diinterupsi: bersihkan telegraph/hitbox. */
    void end(Enemy self);
}
