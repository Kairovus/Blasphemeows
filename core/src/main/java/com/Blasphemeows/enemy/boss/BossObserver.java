package com.Blasphemeows.enemy.boss;

/**
 * Observer Pattern: pihak yang ingin tahu kejadian penting boss (HUD bar HP, banner fase,
 * kunci arena, hadiah wilayah). Boss tidak perlu tahu siapa yang mendengarkan.
 */
public interface BossObserver {
    void onBossAwakened(BossEnemy boss);

    void onBossPhaseChanged(BossEnemy boss, int phaseNumber, String phaseName);

    void onBossStaggered(BossEnemy boss);

    void onBossDefeated(BossEnemy boss);
}
