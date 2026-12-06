package com.Blasphemeows.enemy.boss;

/** Rentan (mis. setelah tercabut paksa): damage yang diterima dikali {@code multiplier}. */
public class VulnerableDefense implements DefenseStrategy {
    private final float multiplier;

    public VulnerableDefense(float multiplier) {
        this.multiplier = multiplier;
    }

    @Override public float modifyDamage(float damage) { return damage * multiplier; }
    @Override public void update(BossEnemy boss, float delta) { }
    @Override public String getName() { return "Vulnerable"; }
}
