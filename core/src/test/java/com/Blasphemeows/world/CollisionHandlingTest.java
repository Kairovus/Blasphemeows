package com.Blasphemeows.world;

import static org.junit.jupiter.api.Assertions.*;

import com.Blasphemeows.combat.SwordAttackStrategy;
import com.Blasphemeows.model.PlayerAttributes;
import com.Blasphemeows.player.Player;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class CollisionHandlingTest {

    private static final float DT = 1f / 60f;

    private Player newPlayer(float x, float y) {
        Player player = new Player(new PlayerAttributes(10, 10, 10, 10), new SwordAttackStrategy());
        player.setGroundY(-200f);
        player.setX(x);
        player.setY(y);
        player.setVelocityX(0f);
        player.setVelocityY(0f);
        player.setGrounded(false);
        player.setWasGrounded(false);
        return player;
    }

    private void step(Player player, List<PolygonCollider> colliders) {
        float prevX = player.getX();
        float prevY = player.getY();
        player.update(DT);
        PolygonCollider.resolveAll(colliders, player, prevX, prevY);
    }

    // -------------------------------------------------------------------------
    // 1. One-way platforms: no upward/downward latching, clean pass & landing
    // -------------------------------------------------------------------------

    @Test
    void oneWayPlatformDoesNotLatchUpwardWhenJumpFallsShort() {
        // 14px tall arena one-way platform: y in [186, 200]
        PolygonCollider platform = PolygonCollider.fromRectangle(100f, 186f, 200f, 14f, true);
        List<PolygonCollider> world = Collections.singletonList(platform);

        // Test jumping from below so the apex is 5px, 10px, and 20px below topY (200)
        float[] shortOffsets = { 5f, 10f, 20f };
        for (float offset : shortOffsets) {
            Player player = newPlayer(160f, 200f - offset);
            player.setVelocityX(205f);
            player.setVelocityY(10f); // Peaks almost immediately, still below 200

            for (int f = 0; f < 15; f++) {
                step(player, world);
                assertFalse(player.isGrounded(),
                        "Should never latch onto platform when apex is " + offset + "px below top");
                assertTrue(player.getY() < 200f,
                        "Player must not teleport up to topY (offset=" + offset + ", y=" + player.getY() + ")");
            }
        }
    }

    @Test
    void oneWayPlatformDoesNotSnapDownFromMidairApex() {
        PolygonCollider platform = PolygonCollider.fromRectangle(100f, 186f, 200f, 14f, true);
        List<PolygonCollider> world = Collections.singletonList(platform);

        // Player is 22px ABOVE the platform at jump apex while moving horizontally
        Player player = newPlayer(150f, 222f);
        player.setVelocityX(205f);
        player.setVelocityY(5f);

        // First few frames after apex: must fall smoothly under gravity, NOT snap straight to 200
        step(player, world);
        step(player, world);
        assertFalse(player.isGrounded(), "Airborne player 20px above platform must not magnetically snap down");
        assertTrue(player.getY() > 215f, "Player should fall smoothly instead of teleporting to 200; y=" + player.getY());

        // Keep falling until actually crossing topY = 200 -> should land cleanly
        for (int f = 0; f < 30 && !player.isGrounded(); f++) {
            step(player, world);
        }
        assertTrue(player.isGrounded(), "Player should land once feet genuinely reach topY");
        assertTrue(player.isStandingOnOneWay());
        assertEquals(200f, player.getY(), 0.05f);
    }

    @Test
    void oneWayPlatformJumpThroughAndDropThrough() {
        PolygonCollider floor = PolygonCollider.fromRectangle(0f, 0f, 600f, 80f, false);
        PolygonCollider platform = PolygonCollider.fromRectangle(100f, 146f, 200f, 14f, true);
        List<PolygonCollider> world = Arrays.asList(floor, platform);

        Player player = newPlayer(160f, 80f);
        player.setGrounded(true);
        player.jump();

        // Simulate full jump arc up through platform (topY = 160) and landing on it
        boolean roseAboveTop = false;
        for (int f = 0; f < 80; f++) {
            step(player, world);
            if (player.getY() > 160f) {
                roseAboveTop = true;
            }
            if (roseAboveTop && player.isGrounded()) {
                break;
            }
        }
        assertTrue(roseAboveTop, "Jump should clear top of one-way platform");
        assertTrue(player.isGrounded(), "Should land cleanly on one-way platform");
        assertTrue(player.isStandingOnOneWay());
        assertEquals(160f, player.getY(), 0.05f);

        // Drop through with S/DOWN
        player.dropThroughPlatform();
        for (int f = 0; f < 40; f++) {
            step(player, world);
        }
        assertTrue(player.isGrounded(), "Should land back on solid floor");
        assertFalse(player.isStandingOnOneWay());
        assertEquals(80f, player.getY(), 0.05f);

        // Pressing drop-through on solid floor must NOT drop or detach
        player.dropThroughPlatform();
        assertTrue(player.isGrounded());
        assertFalse(player.isDroppingThroughPlatform());
    }

    // -------------------------------------------------------------------------
    // 2. Solid walls, corners, ceilings, and concave L-shapes
    // -------------------------------------------------------------------------

    @Test
    void jumpingIntoSideOfSolidWallNearTopDoesNotLatch() {
        // Solid wall: x in [432, 480], y in [300, 496]
        PolygonCollider wall = PolygonCollider.fromRectangle(432f, 300f, 48f, 196f, false);
        List<PolygonCollider> world = Collections.singletonList(wall);

        // Case A: Rising while pressing right into the wall 4px below top
        Player rising = newPlayer(398f, 486f);
        rising.setVelocityX(205f);
        rising.setVelocityY(120f); // moves up ~2px to 488 (still below 496)
        step(rising, world);

        assertFalse(rising.isGrounded(), "Rising into wall side must not ground or latch");
        assertEquals(400f, rising.getX(), 0.1f, "Should stop flush against left wall face");
        assertTrue(rising.getY() < 496f, "Should not pop upward onto wall top; y=" + rising.getY());
        assertTrue(rising.getVelocityY() > 0f, "Upward jump velocity must be preserved along wall");

        // Case B: Peaking / falling while pressing right into wall 4px below top
        Player falling = newPlayer(398f, 492f);
        falling.setVelocityX(205f);
        falling.setVelocityY(-20f);
        step(falling, world);

        assertFalse(falling.isGrounded(), "Falling against wall side below top must not latch onto top");
        assertEquals(400f, falling.getX(), 0.1f, "Should block horizontally against wall");
        assertTrue(falling.getY() < 492f, "Should continue falling smoothly down wall side");
    }

    @Test
    void jumpingUpPastWallTopClearsAndLandsCleanly() {
        PolygonCollider wall = PolygonCollider.fromRectangle(432f, 300f, 160f, 196f, false);
        List<PolygonCollider> world = Collections.singletonList(wall);

        Player player = newPlayer(398f, 440f);
        player.setVelocityY(440f);

        boolean clearedTop = false;
        for (int f = 0; f < 70; f++) {
            player.setVelocityX(205f); // continuously press right toward wall
            step(player, world);
            if (player.getY() > 496f && player.getX() > 400.5f) {
                clearedTop = true;
            }
            if (clearedTop && player.isGrounded()) {
                break;
            }
        }
        assertTrue(clearedTop, "Should smoothly clear wall top once feet rise above 496");
        assertTrue(player.isGrounded(), "Should land cleanly on top of wall after clearing");
        assertEquals(496f, player.getY(), 0.05f);
    }

    @Test
    void thinSolidCeilingSlabBonksHeadInsteadOfTeleportingOntoRoof() {
        // Exact Hub sanctuary ceiling thickness: 16.5px tall (y in [576, 592.5])
        PolygonCollider ceiling = PolygonCollider.fromRectangle(431.5f, 576f, 432.5f, 16.5f, false);
        List<PolygonCollider> world = Collections.singletonList(ceiling);

        // Player jumps straight up into the underside (feet at 500 -> head at 564)
        Player player = newPlayer(550f, 500f);
        player.setVelocityX(150f);
        player.setVelocityY(440f);

        for (int f = 0; f < 25; f++) {
            step(player, world);
            assertFalse(player.isGrounded(), "Bonking ceiling underside must never ground player");
            assertTrue(player.getY() + player.getHeight() <= 576.1f,
                    "Player must stay below ceiling underside, never pop onto roof; head="
                            + (player.getY() + player.getHeight()));
        }
    }

    @Test
    void concaveLShapedWallBlocksStemAndLipWithoutLatching() {
        // Exact Hub id=41 L-shaped wall in Y-up coords:
        // lip x in [432, 480], y in [480, 496]; stem x in [464, 480], y in [416, 480]
        PolygonCollider lWall = new PolygonCollider(new float[] {
            432f, 496f,
            432f, 480f,
            464f, 480f,
            464f, 416f,
            480f, 416f,
            480f, 496f
        }, false);
        List<PolygonCollider> world = Collections.singletonList(lWall);

        // Jumping up under the left lip (x=430..462, head rising into y=480)
        Player underLip = newPlayer(430f, 410f);
        underLip.setVelocityY(440f);
        for (int f = 0; f < 15; f++) {
            step(underLip, world);
            assertFalse(underLip.isGrounded());
            assertTrue(underLip.getY() + underLip.getHeight() <= 480.1f,
                    "Under L-wall lip must bonk at 480, not latch to 496; head="
                            + (underLip.getY() + underLip.getHeight()));
        }

        // Moving right into the vertical stem at y=416..480
        Player hitStem = newPlayer(430f, 416f);
        hitStem.setVelocityX(205f);
        hitStem.setVelocityY(-10f);
        step(hitStem, world);
        assertEquals(432f, hitStem.getX(), 0.1f, "Should stop flush against stem at x=464 (player x=432)");
    }

    // -------------------------------------------------------------------------
    // 3. Sloped terrain & grounded step-up vs airborne non-latching
    // -------------------------------------------------------------------------

    @Test
    void slopedTerrainWalksSmoothlyUpAndDownButNeverSnapsWhenJumpingOver() {
        // Ramp rising from (100, 100) to (300, 300) (45° slope)
        PolygonCollider ramp = new PolygonCollider(new float[] {
            100f, 0f,
            300f, 0f,
            300f, 300f,
            100f, 100f
        }, false);
        List<PolygonCollider> world = Collections.singletonList(ramp);

        // 1) Walking UPHILL while grounded
        Player walker = newPlayer(120f, 152f); // at x=120..152, highest surface under feet is ~151.75
        walker.setGrounded(true);
        for (int f = 0; f < 20; f++) {
            walker.setVelocityX(205f);
            step(walker, world);
            assertTrue(walker.isGrounded(), "Grounded player walking uphill on 45° ramp should stay grounded (frame " + f + ")");
        }
        assertTrue(walker.getY() > 200f, "Player should have climbed up the ramp; y=" + walker.getY());

        // 2) Walking DOWNHILL while grounded
        float startDownY = walker.getY();
        for (int f = 0; f < 20; f++) {
            walker.setVelocityX(-205f);
            step(walker, world);
            assertTrue(walker.isGrounded(), "Grounded player walking downhill on 45° ramp should stay glued (frame " + f + ")");
        }
        assertTrue(walker.getY() < startDownY - 40f, "Player should descend smoothly along ramp");

        // 3) Jumping UP off the ramp while holding uphill preserves horizontal momentum
        float jumpStartX = walker.getX();
        walker.jump();
        walker.setVelocityX(205f);
        step(walker, world);
        assertFalse(walker.isGrounded());
        assertTrue(walker.getX() > jumpStartX + 2.5f, "Uphill jump off slope must not snag X");
        assertTrue(walker.getVelocityY() > 350f, "Uphill jump must preserve upward velocity");

        // 4) Jumping OVER the ramp: apex 20px above slope must NOT snap down
        Player jumper = newPlayer(150f, 202f); // surface at x=150..182 is ~182 -> 20px above
        jumper.setVelocityX(205f);
        jumper.setVelocityY(5f);
        step(jumper, world);
        step(jumper, world);
        assertFalse(jumper.isGrounded(), "Airborne player 20px above slope must not snap down onto terrain");
        assertTrue(jumper.getY() > 195f);
    }

    @Test
    void groundedPlayerCanWalkOntoHubSanctuaryDaisStep() {
        // Main floor at y=304 and Hub Sanctuary dais (id=46): 14.8px lip + 45° ramp to y=335.8
        PolygonCollider floor = PolygonCollider.fromRectangle(0f, 0f, 1000f, 304f, false);
        PolygonCollider dais = new PolygonCollider(new float[] {
            432f, 304.1f,
            896f, 304.2f,
            895.6f, 320f,
            879.8f, 335.8f,
            447.8f, 335.8f,
            432.4f, 318.9f
        }, false);
        List<PolygonCollider> world = Arrays.asList(floor, dais);

        Player player = newPlayer(380f, 304f);
        player.setGrounded(true);
        for (int f = 0; f < 40; f++) {
            player.setVelocityX(205f);
            step(player, world);
        }
        assertTrue(player.isGrounded());
        assertTrue(player.getX() > 460f, "Grounded player should smoothly walk up the Sanctuary dais");
        assertEquals(335.8f, player.getY(), 0.2f);
    }

    // -------------------------------------------------------------------------
    // 4. Fallback Platform, Terrain, and Wall colliders
    // -------------------------------------------------------------------------

    @Test
    void fallbackPlatformAndTerrainAndWallDoNotLatch() {
        // Fallback Platform: top at y=200
        Platform plat = new Platform(100f, 186f, 200f, 14f);
        Player p1 = newPlayer(150f, 195f); // 5px below top
        p1.setVelocityY(-15f);
        float prevX = p1.getX();
        float prevY = p1.getY();
        p1.update(DT);
        assertFalse(plat.resolveSolidCollision(p1, prevX, prevY),
                "Fallback Platform must not latch upward from 5px below top");
        assertFalse(p1.isGrounded());

        // Fallback Terrain: flat at y=200
        Terrain terrain = new Terrain(0f, 200f, 500f, 200f);
        Player p2 = newPlayer(150f, 222f); // airborne 22px above terrain
        p2.setVelocityX(205f);
        p2.setVelocityY(-10f);
        prevX = p2.getX();
        prevY = p2.getY();
        p2.update(DT);
        assertFalse(terrain.resolveCollision(p2, prevX, prevY),
                "Fallback Terrain must not snap airborne player down from 22px above");
        assertFalse(p2.isGrounded());

        // Fallback Wall: falling onto top-left corner from above must land, not side-block
        Wall wall = new Wall(200f, 0f, 50f, 150f);
        Player p3 = newPlayer(166f, 152f); // right edge = 198 (left of 200), feet above 150
        p3.setVelocityX(205f); // moves right edge to ~201.4
        p3.setVelocityY(-240f); // moves feet to ~148
        prevX = p3.getX();
        prevY = p3.getY();
        p3.update(DT);
        assertTrue(wall.resolveCollision(p3, prevX, prevY));
        assertTrue(p3.isGrounded(), "Falling onto wall top corner from above should land cleanly");
        assertEquals(150f, p3.getY(), 0.05f);
    }
}
