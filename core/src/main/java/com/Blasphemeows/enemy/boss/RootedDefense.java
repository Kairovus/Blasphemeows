package com.Blasphemeows.enemy.boss;

/** Tertanam sebagai pohon: damage dikurangi dan HP pulih perlahan. */
public class RootedDefense implements DefenseStrategy {
    private final float damageMultiplier;
    private final float regenPercentPerSecond;
    private float regenBuffer;

    public RootedDefense(float damageMultiplier, float regenPercentPerSecond) {
        this.damageMultiplier = damageMultiplier;
        this.regenPercentPerSecond = regenPercentPerSecond;
    }

    @Override
    public float modifyDamage(float damage) {
        return damage * damageMultiplier;
    }

    @Override
    public void update(BossEnemy boss, float delta) {
        regenBuffer += boss.getMaxHp() * regenPercentPerSecond * delta;
        if (regenBuffer >= 1f) {
            int amount = (int) regenBuffer;
            regenBuffer -= amount;
            boss.heal(amount);
        }
    }

    @Override public String getName() { return "Rooted"; }
}
