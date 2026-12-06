package com.Blasphemeows.enemy.boss;

/** Pertahanan biasa: damage diterima utuh. */
public class NormalDefense implements DefenseStrategy {
    @Override public float modifyDamage(float damage) { return damage; }
    @Override public void update(BossEnemy boss, float delta) { }
    @Override public String getName() { return "Normal"; }
}
