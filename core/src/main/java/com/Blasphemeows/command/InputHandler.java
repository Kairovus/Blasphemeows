package com.Blasphemeows.command;

import com.badlogic.gdx.Gdx;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.state.ComboRecoveryState;
import com.Blasphemeows.state.RootedState;

/**
 * Translates configured keyboard inputs into Command objects and dispatches them to the Player.
 */
public class InputHandler {
    private InteractCommand.InteractionHandler interactionHandler;

    public void setInteractionHandler(InteractCommand.InteractionHandler handler) {
        this.interactionHandler = handler;
    }

    public void handleInput(Player player) {
        if (player == null || Gdx.input == null) return;

        if (player.getStateMachine().getCurrentState() instanceof ComboRecoveryState) return;

        KeyBindings keys = KeyBindings.getInstance();
        boolean isRooted = player.getStateMachine().getCurrentState() instanceof RootedState;

        // QTE Mash when Rooted
        if (isRooted) {
            if (keys.isJustPressed(KeyBindings.Action.MOVE_LEFT)) {
                new QTEMashCommand(true).execute(player);
            }
            if (keys.isJustPressed(KeyBindings.Action.MOVE_RIGHT)) {
                new QTEMashCommand(false).execute(player);
            }
            return;
        }

        // Interactions (Portals, Sanctuary Altar, Checkpoints)
        if (keys.isJustPressed(KeyBindings.Action.INTERACT)) {
            new InteractCommand(interactionHandler).execute(player);
        }

        // Horizontal movement
        float moveDir = 0f;
        if (keys.isPressed(KeyBindings.Action.MOVE_LEFT)) {
            moveDir -= 1f;
        }
        if (keys.isPressed(KeyBindings.Action.MOVE_RIGHT)) {
            moveDir += 1f;
        }
        new MoveCommand(moveDir).execute(player);

        // Jump
        if (keys.isJustPressed(KeyBindings.Action.JUMP)) {
            new JumpCommand().execute(player);
        }

        // Drop through platform
        if (keys.isJustPressed(KeyBindings.Action.DROP_PLATFORM)) {
            player.dropThroughPlatform();
        }

        // Attacks
        if (keys.isJustPressed(KeyBindings.Action.LIGHT_ATTACK)) {
            new LightAttackCommand().execute(player);
        } else if (keys.isJustPressed(KeyBindings.Action.HEAVY_ATTACK)) {
            new HeavyAttackCommand().execute(player);
        }

        // Heal (Max 3 charges)
        if (keys.isJustPressed(KeyBindings.Action.HEAL)) {
            new HealCommand().execute(player);
        }

        // Dodge / Monk Dash
        if (keys.isJustPressed(KeyBindings.Action.DODGE_DASH)) {
            new DodgeOrDashCommand().execute(player);
        }

        // Abilities
        if (keys.isJustPressed(KeyBindings.Action.SEISMIC_SLAM)) {
            new SeismicSlamCommand().execute(player);
        }
        if (keys.isJustPressed(KeyBindings.Action.GLACIAL_ORB)) {
            new GlacialOrbCommand().execute(player);
        }
    }
}
