package com.Blasphemeows.enemy.boss;

/**
 * Strategy Pattern: cara boss menerima damage. Bisa ditukar saat state berganti
 * (mis. Rootwarden tertanam = pertahanan naik, tercabut paksa = rentan).
 */
public interface DefenseStrategy {
    /** Mengubah damage yang masuk sebelum mengurangi HP. */
    float modifyDamage(float damage);

    /** Efek per frame, mis. regenerasi HP. */
    void update(BossEnemy boss, float delta);

    String getName();
}
