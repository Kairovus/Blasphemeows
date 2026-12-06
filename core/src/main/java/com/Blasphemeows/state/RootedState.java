package com.Blasphemeows.state;

import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/**
 * RootedState: Triggered by Overgrown Spire's Root Weaver enemy.
 * Entangles the player in choking mystic roots, immobilizing them.
 * The player must mash alternating Left and Right keys (e.g. A and D) to break free!
 * Sustains tick damage over time if not broken promptly.
 */
public class RootedState implements PlayerState {
    private int mashCounter = 0;
    private final int MASH_REQUIRED = 6;
    private Boolean lastKeyWasLeft = null;
    private float tickTimer = 0f;
    private final float DAMAGE_INTERVAL = 1.0f;
    private final int TICK_DAMAGE = 8;

    @Override
    public void enter(Player player) {
        player.setVelocityX(0);
        mashCounter = 0;
        lastKeyWasLeft = null;
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.PLAYER_ROOTED);
        player.getAttributes().notifyCombatLog("Rooted");
    }

    public void onMashInput(Player player, boolean isLeft) {
        // Player must alternate left and right inputs
        if (lastKeyWasLeft == null || lastKeyWasLeft != isLeft) {
            lastKeyWasLeft = isLeft;
            mashCounter++;
            player.getAttributes().notifyCombatLog("Roots " + mashCounter + "/" + MASH_REQUIRED);
            if (mashCounter >= MASH_REQUIRED) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.PLAYER_ROOT_BREAK);
                player.getAttributes().notifyCombatLog("Roots Broken");
                player.getStateMachine().changeState(new IdleState());
            }
        }
    }

    @Override
    public void update(Player player, float delta) {
        player.setVelocityX(0);
        tickTimer += delta;
        if (tickTimer >= DAMAGE_INTERVAL) {
            tickTimer = 0f;
            player.takeDamage(TICK_DAMAGE);
            player.getAttributes().notifyCombatLog("-" + TICK_DAMAGE + " HP (Roots)");
        }
    }

    @Override
    public void exit(Player player) {
    }

    @Override
    public String getName() {
        return "Rooted (Mash A/D to escape: " + mashCounter + "/" + MASH_REQUIRED + ")";
    }

    public int getMashCounter() {
        return mashCounter;
    }

    public int getMashRequired() {
        return MASH_REQUIRED;
    }
}
