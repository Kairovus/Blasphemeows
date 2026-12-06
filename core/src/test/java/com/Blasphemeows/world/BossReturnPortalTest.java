package com.Blasphemeows.world;

import static org.junit.jupiter.api.Assertions.*;

import com.Blasphemeows.core.GameManager;
import org.junit.jupiter.api.Test;

class BossReturnPortalTest {

    @Test
    void createsCenteredUnlockedSanctuaryPortalAtBossGround() {
        float bossCenterX = 1200f;
        float bossGroundY = 80f;

        RegionPortal portal = RegionPortal.createSanctuaryReturnPortal(bossCenterX, bossGroundY, 0f, 2000f);

        assertEquals(bossCenterX - RegionPortal.BOSS_RETURN_WIDTH * 0.5f, portal.getX(), 0.001f);
        assertEquals(bossGroundY, portal.getY(), 0.001f);
        assertEquals(RegionPortal.BOSS_RETURN_WIDTH, portal.getWidth(), 0.001f);
        assertEquals(RegionPortal.BOSS_RETURN_HEIGHT, portal.getHeight(), 0.001f);
        assertEquals(GameManager.Region.TUTORIAL_HUB, portal.getDestination());
        assertFalse(portal.isLocked());
        assertEquals("Sanctuary", portal.getLabel());
        assertTrue(portal.getPromptText().contains("Enter Sanctuary"));
        assertTrue(portal.isPlayerNearby(bossCenterX, bossGroundY));
    }

    @Test
    void clampsPortalInsideArenaBoundariesWhenBossDiesNearEdges() {
        float arenaMinX = 100f;
        float arenaMaxX = 1900f;

        RegionPortal leftPortal = RegionPortal.createSanctuaryReturnPortal(90f, 120f, arenaMinX, arenaMaxX);
        assertEquals(arenaMinX + 6f, leftPortal.getX(), 0.001f);
        assertEquals(120f, leftPortal.getY(), 0.001f);

        RegionPortal rightPortal = RegionPortal.createSanctuaryReturnPortal(1910f, 120f, arenaMinX, arenaMaxX);
        assertEquals(arenaMaxX - RegionPortal.BOSS_RETURN_WIDTH - 6f, rightPortal.getX(), 0.001f);
        assertEquals(120f, rightPortal.getY(), 0.001f);
    }
}
