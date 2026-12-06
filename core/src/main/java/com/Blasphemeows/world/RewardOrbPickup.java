package com.Blasphemeows.world;

import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/**
 * Hadiah boss yang harus diambil pemain (mis. Frost Heart = Glacial Orb dari Rootwarden).
 * Orb turun perlahan ke ketinggian melayang, lalu bisa diambil dengan menyentuhnya.
 *
 * Observer Pattern: pihak yang peduli (GameScreen -> GameManager) mendaftar sebagai ClaimListener
 * dan diberi tahu saat orb diambil.
 */
public class RewardOrbPickup {
    public interface ClaimListener {
        void onClaimed(RewardOrbPickup orb);
    }

    public static final float SIZE = 22f;
    private static final float HOVER_HEIGHT = 40f;
    private static final float ARM_DELAY = 0.8f; // jeda sebelum bisa diambil (biar terlihat jatuh dulu)

    private final String rewardName;
    private final float x;
    private final float groundY;
    private float y;
    private float age;
    private boolean claimed;
    private ClaimListener listener;

    public RewardOrbPickup(String rewardName, float centerX, float startY, float groundY) {
        this.rewardName = rewardName;
        this.x = centerX - SIZE / 2f;
        this.y = startY;
        this.groundY = groundY;
    }

    public void setListener(ClaimListener listener) {
        this.listener = listener;
    }

    public void update(float delta, Player player) {
        if (claimed) return;
        age += delta;
        float target = groundY + HOVER_HEIGHT + (float) Math.sin(age * 3f) * 4f;
        y += (target - y) * Math.min(1f, delta * 4f);
        if (age >= ARM_DELAY
                && player.getX() < x + SIZE && player.getX() + player.getWidth() > x
                && player.getY() < y + SIZE && player.getY() + player.getHeight() > y) {
            claimed = true;
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.REWARD_PICKUP);
            if (listener != null) listener.onClaimed(this);
        }
    }

    public boolean isClaimed() { return claimed; }
    public boolean isClaimable() { return !claimed && age >= ARM_DELAY; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getAge() { return age; }
    public String getRewardName() { return rewardName; }
}
