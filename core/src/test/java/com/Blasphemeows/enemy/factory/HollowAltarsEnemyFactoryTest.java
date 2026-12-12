package com.Blasphemeows.enemy.factory;

import static org.junit.jupiter.api.Assertions.*;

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
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

class HollowAltarsEnemyFactoryTest {

    @Test
    void spawnsAllNineBranchEnemyTypesAcrossHollowAltarsSlots() {
        HollowAltarsEnemyFactory factory = new HollowAltarsEnemyFactory(new Random(42L));

        Set<Class<?>> meleeClasses = new HashSet<Class<?>>();
        for (int i = 0; i < 8; i++) {
            Enemy e = factory.createMeleeEnemy(100f * i, 200f);
            meleeClasses.add(e.getClass());
        }
        assertEquals(
                new HashSet<Class<?>>(Arrays.asList(TempleMonk.class, ForgeBrute.class, SporeSummoner.class)),
                meleeClasses);

        Set<Class<?>> rangedClasses = new HashSet<Class<?>>();
        for (int i = 0; i < 5; i++) {
            Enemy e = factory.createRangedEnemy(100f * i, 200f);
            rangedClasses.add(e.getClass());
        }
        assertEquals(
                new HashSet<Class<?>>(Arrays.asList(ShurikenNinja.class, SlagHurler.class, Pyromancer.class)),
                rangedClasses);

        Set<Class<?>> specialClasses = new HashSet<Class<?>>();
        for (int i = 0; i < 6; i++) {
            Enemy e = factory.createSpecialEnemy(100f * i, 200f);
            specialClasses.add(e.getClass());
        }
        assertEquals(
                new HashSet<Class<?>>(Arrays.asList(DivingHarpy.class, ShieldBulwark.class, RootWeaver.class)),
                specialClasses);

        assertInstanceOf(SuperMegaCrazyKillerBoss.class, factory.createBoss(5344f, 320f));
    }

    @Test
    void differentSeedsProduceDifferentRandomizedLineups() {
        List<Class<?>> firstLoad = sampleLineup(new HollowAltarsEnemyFactory(new Random(1L)));
        List<Class<?>> secondLoad = sampleLineup(new HollowAltarsEnemyFactory(new Random(999L)));

        assertNotEquals(firstLoad, secondLoad);
    }

    private List<Class<?>> sampleLineup(HollowAltarsEnemyFactory factory) {
        List<Class<?>> lineup = new ArrayList<Class<?>>();
        for (int i = 0; i < 8; i++) {
            lineup.add(factory.createMeleeEnemy(i * 10f, 100f).getClass());
        }
        for (int i = 0; i < 5; i++) {
            lineup.add(factory.createRangedEnemy(i * 10f, 100f).getClass());
        }
        for (int i = 0; i < 6; i++) {
            lineup.add(factory.createSpecialEnemy(i * 10f, 100f).getClass());
        }
        return lineup;
    }
}
