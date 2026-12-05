package com.Blasphemeows.enemy.ai;

import java.util.ArrayList;
import java.util.List;

/**
 * Satu fase boss: cara bergerak, kecepatan, jeda antar-serangan, dan daftar serangan berbobot.
 * Tiap serangan punya bobot (seberapa sering dipilih) dan rentang jarak ke pemain.
 */
public class BossPhase {
    public static class Entry {
        public final String stateName;
        public final EnemyActionStrategy action;
        public final int weight;
        public final float minRange;
        public final float maxRange;

        Entry(String stateName, EnemyActionStrategy action, int weight, float minRange, float maxRange) {
            this.stateName = stateName;
            this.action = action;
            this.weight = weight;
            this.minRange = minRange;
            this.maxRange = maxRange;
        }
    }

    private final String name;
    private final float speedMultiplier;
    private final EnemyMovementStrategy movement;
    private final float gapMin;
    private final float gapMax;
    private final List<Entry> entries = new ArrayList<Entry>();

    public BossPhase(String name, float speedMultiplier, EnemyMovementStrategy movement, float gapMin, float gapMax) {
        this.name = name;
        this.speedMultiplier = speedMultiplier;
        this.movement = movement;
        this.gapMin = gapMin;
        this.gapMax = gapMax;
    }

    public BossPhase add(String stateName, EnemyActionStrategy action, int weight, float minRange, float maxRange) {
        entries.add(new Entry(stateName, action, weight, minRange, maxRange));
        return this;
    }

    public String getName() { return name; }
    public float getSpeedMultiplier() { return speedMultiplier; }
    public EnemyMovementStrategy getMovement() { return movement; }
    public float getGapMin() { return gapMin; }
    public float getGapMax() { return gapMax; }
    public List<Entry> getEntries() { return entries; }
}
