package com.Blasphemeows.world;

import com.badlogic.gdx.graphics.Color;
import com.Blasphemeows.player.Player;

/**
 * One-way walkable ledge: solid on the top and sides, open on the underside
 * so the player can jump up through it and drop down with S/DOWN.
 */
public class Platform {
    private final float x;
    private final float y;
    private final float width;
    private final float height;
    private final Color color;
    private final boolean showTopRim;

    public Platform(float x, float y, float width, float height, Color color) {
        this(x, y, width, height, color, true);
    }

    public Platform(float x, float y, float width, float height, Color color, boolean showTopRim) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.color = color != null ? color : Color.DARK_GRAY;
        this.showTopRim = showTopRim;
    }

    public Platform(float x, float y, float width, float height) {
        this(x, y, width, height, new Color(0.18f, 0.18f, 0.20f, 1f));
    }

    private static final float LAND_EPSILON = 2.0f;
    private static final float FOOT_INSET = 2.0f;

    /** Lands the player on the top surface only when descending across it from above. */
    public boolean resolveCollision(Player player, float previousY) {
        if (player.isDroppingThroughPlatform()) {
            return false;
        }

        float px = player.getX();
        float py = player.getY();
        float pw = player.getWidth();
        float topY = y + height;

        if (px + pw - FOOT_INSET > x && px + FOOT_INSET < x + width) {
            if (previousY >= topY - LAND_EPSILON && py <= topY && player.getVelocityY() <= 0) {
                player.setY(topY);
                player.setVelocityY(0f);
                player.setGrounded(true);
                player.setStandingOnOneWay(true);
                return true;
            }
        }
        return false;
    }

    /**
     * Top + side hitboxes only. No underside collision, so platforms can be
     * jumped through from below and dropped through with S/DOWN.
     * Side checks run strictly when the player started below the top surface so
     * jumping into a platform side never latches onto the top.
     */
    public boolean resolveSolidCollision(Player player, float previousX, float previousY) {
        if (player.isDroppingThroughPlatform()) return false;

        float px = player.getX();
        float py = player.getY();
        float pw = player.getWidth();
        float ph = player.getHeight();
        float left = x;
        float right = x + width;
        float bottom = y;
        float top = y + height;

        // If the player started above the top surface, resolve top landing only.
        if (previousY >= top - LAND_EPSILON) {
            return resolveCollision(player, previousY);
        }

        // Started below the top surface: never latch onto the top; only block genuine side hits.
        if (py >= top - 1f) return false;
        if (px >= right || px + pw <= left || py + ph <= bottom) return false;

        boolean verticalOverlapAtPrev = previousY < top && previousY + ph > bottom;
        if (!verticalOverlapAtPrev) return false;

        float oldRight = previousX + pw;
        if (px > previousX && oldRight <= left && px + pw > left) {
            player.setX(left - pw);
            player.setVelocityX(0f);
            return true;
        }
        if (px < previousX && previousX >= right && px < right) {
            player.setX(right);
            player.setVelocityX(0f);
            return true;
        }
        return false;
    }

    public float getX() { return x; }
    public float getY() { return y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public Color getColor() { return color; }
    public boolean hasTopRim() { return showTopRim; }
}
