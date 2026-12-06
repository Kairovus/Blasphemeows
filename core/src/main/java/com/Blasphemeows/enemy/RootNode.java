package com.Blasphemeows.enemy;

/**
 * Bonggol akar yang muncul saat Rootwarden tertanam (Take Root). Tidak bergerak dan tidak menyerang.
 * Hancurkan semua node untuk mencabut boss secara paksa. Tidak memberi XP/skor.
 */
public class RootNode extends Enemy {
    public RootNode(float x, float y) {
        super("Root Node", x, y, 28f, 40f, 40, 0f);
        this.awardsReward = false;
        this.xpReward = 0;
    }

    /** Dipanggil saat boss tercabut sendiri: node layu tanpa memberi hadiah. */
    public void wither() {
        defeatWithoutReward();
    }
}
