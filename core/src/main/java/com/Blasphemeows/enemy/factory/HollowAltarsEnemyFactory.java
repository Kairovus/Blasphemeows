package com.Blasphemeows.enemy.factory;

import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.enemy.DivingHarpy;
import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.enemy.ForgeBrute;
import com.Blasphemeows.enemy.Pyromancer;
import com.Blasphemeows.enemy.RootWeaver;
import com.Blasphemeows.enemy.ShieldBulwark;
import com.Blasphemeows.enemy.ShurikenNinja;
import com.Blasphemeows.enemy.SlagHurler;
import com.Blasphemeows.enemy.SporeSummoner;
import com.Blasphemeows.enemy.TempleMonk;
import com.Blasphemeows.enemy.boss.SuperMegaCrazyKillerBoss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Concrete Factory for the Final Region:
 * The Hollow Altars of the Crooked Saints.
 * Uses per-archetype shuffled bags so every map load randomizes enemy placement
 * while guaranteeing all 9 regular branch enemy types appear across the arena.
 */
public class HollowAltarsEnemyFactory extends EnemyFactory {
    private static final int VARIANTS_PER_ARCHETYPE = 3;

    private final Random random;
    private final List<Integer> meleeBag = new ArrayList<Integer>(VARIANTS_PER_ARCHETYPE);
    private final List<Integer> rangedBag = new ArrayList<Integer>(VARIANTS_PER_ARCHETYPE);
    private final List<Integer> specialBag = new ArrayList<Integer>(VARIANTS_PER_ARCHETYPE);

    public HollowAltarsEnemyFactory() {
        this(new Random());
    }

    public HollowAltarsEnemyFactory(Random random) {
        this.random = random != null ? random : new Random();
        if (!GameManager.getInstance().isFinalRegionUnlocked()) {
            System.out.println("Warning: Accessing HollowAltarsEnemyFactory before clearing all 3 branch regions!");
        }
    }

    private int drawVariant(List<Integer> bag) {
        if (bag.isEmpty()) {
            for (int i = 0; i < VARIANTS_PER_ARCHETYPE; i++) {
                bag.add(i);
            }
            Collections.shuffle(bag, random);
        }
        return bag.remove(bag.size() - 1);
    }

    @Override
    public Enemy createMeleeEnemy(float x, float y) {
        switch (drawVariant(meleeBag)) {
            case 0:
                return new TempleMonk(x, y);
            case 1:
                return new ForgeBrute(x, y);
            case 2:
            default:
                return new SporeSummoner(x, y);
        }
    }

    @Override
    public Enemy createRangedEnemy(float x, float y) {
        switch (drawVariant(rangedBag)) {
            case 0:
                return new ShurikenNinja(x, y);
            case 1:
                return new SlagHurler(x, y);
            case 2:
            default:
                return new Pyromancer(x, y);
        }
    }

    @Override
    public Enemy createSpecialEnemy(float x, float y) {
        switch (drawVariant(specialBag)) {
            case 0:
                return new DivingHarpy(x, y);
            case 1:
                return new ShieldBulwark(x, y);
            case 2:
            default:
                return new RootWeaver(x, y);
        }
    }

    public Enemy createRootController(float x, float y) {
        return new RootWeaver(x, y);
    }

    /** Final boss: anak kucing di atas altar, SUPER_MEGA_CRAZY_KILLER_BOSS. */
    @Override
    public Enemy createBoss(float x, float y) {
        return new SuperMegaCrazyKillerBoss(x, y);
    }

    @Override
    public String getRegionName() {
        return "The Hollow Altars of the Crooked Saints";
    }
}
