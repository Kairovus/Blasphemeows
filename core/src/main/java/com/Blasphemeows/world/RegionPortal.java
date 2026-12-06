package com.Blasphemeows.world;

import com.badlogic.gdx.graphics.Color;
import com.Blasphemeows.command.KeyBindings;
import com.Blasphemeows.core.GameManager;

/**
 * Represents an interactive travel gateway / portal in the game world.
 * Allows transitioning between the central Tutorial Hub and regional branches.
 */
public class RegionPortal {
    public static final float BOSS_RETURN_WIDTH = 46f;
    public static final float BOSS_RETURN_HEIGHT = 76f;
    private static final float PORTAL_FRAME_MARGIN = 6f;

    private final float x;
    private final float y;
    private final float width;
    private final float height;
    private final GameManager.Region destination;
    private final Color color;
    private final String label;

    public static RegionPortal createSanctuaryReturnPortal(
            float bossCenterX, float bossGroundY, float arenaMinX, float arenaMaxX) {
        float rawX = bossCenterX - BOSS_RETURN_WIDTH * 0.5f;
        float clampedMin = arenaMinX + PORTAL_FRAME_MARGIN;
        float clampedMax = Math.max(clampedMin, arenaMaxX - BOSS_RETURN_WIDTH - PORTAL_FRAME_MARGIN);
        float portalX = Math.max(clampedMin, Math.min(clampedMax, rawX));
        return new RegionPortal(
                portalX,
                bossGroundY,
                BOSS_RETURN_WIDTH,
                BOSS_RETURN_HEIGHT,
                GameManager.Region.TUTORIAL_HUB,
                new Color(0.95f, 0.78f, 0.28f, 1f),
                "Sanctuary");
    }

    public RegionPortal(float x, float y, float width, float height, GameManager.Region destination, Color color, String label) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.destination = destination;
        this.color = color;
        this.label = label;
    }

    public boolean isPlayerNearby(float playerX, float playerY) {
        return Math.abs(playerX - (x + width / 2f)) < 45f && Math.abs(playerY - y) < 60f;
    }

    public boolean isLocked() {
        if (destination == GameManager.Region.HOLLOW_ALTARS) {
            return !GameManager.getInstance().isFinalRegionUnlocked();
        }
        return false;
    }

    public String getPromptText() {
        if (isLocked()) {
            return "[Locked] " + label + " (Clear 3 Regions)";
        }
        String key = KeyBindings.getInstance().getKeyLabel(KeyBindings.Action.INTERACT);
        return "[" + key + "] Enter " + label;
    }

    public float getX() { return x; }
    public float getY() { return y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public GameManager.Region getDestination() { return destination; }
    public Color getColor() { return color; }
    public String getLabel() { return label; }
}
