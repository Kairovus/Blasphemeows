package com.Blasphemeows.world;

import static org.junit.jupiter.api.Assertions.*;

import com.Blasphemeows.combat.SwordAttackStrategy;
import com.Blasphemeows.enemy.DivingHarpy;
import com.Blasphemeows.enemy.ForgeBrute;
import com.Blasphemeows.enemy.ShieldBulwark;
import com.Blasphemeows.enemy.SporeMinion;
import com.Blasphemeows.enemy.TempleMonk;
import com.Blasphemeows.enemy.ai.BossPhase;
import com.Blasphemeows.enemy.ai.ChaseMovement;
import com.Blasphemeows.enemy.ai.LeapSlamAction;
import com.Blasphemeows.enemy.boss.BossEnemy;
import com.Blasphemeows.enemy.boss.FallenAbbotBoss;
import com.Blasphemeows.enemy.boss.RootwardenBoss;
import com.Blasphemeows.model.PlayerAttributes;
import com.Blasphemeows.player.Player;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnemyPlatformBehaviorTest {

    private static final float DT = 1f / 60f;

    private Player newPlayer(float x, float y, boolean grounded) {
        Player player = new Player(new PlayerAttributes(10, 10, 10, 10), new SwordAttackStrategy());
        player.setGroundY(y);
        player.setX(x);
        player.setY(y);
        player.setVelocityX(0f);
        player.setVelocityY(0f);
        player.setGrounded(grounded);
        return player;
    }

    @Test
    void harpyUnsticksFromSolidPlatformAndExitsPlunge() {
        PolygonCollider solidPlatform = PolygonCollider.fromRectangle(100f, 160f, 300f, 40f, false);
        List<PolygonCollider> colliders = Collections.singletonList(solidPlatform);

        DivingHarpy harpy = new DivingHarpy(220f, 80f);
        Player player = newPlayer(220f, 80f, true);

        // Step until Harpy enters Dive -> PLUNGE (cooldown is 2.5s = 150 frames)
        for (int i = 0; i < 180 && !harpy.isDiving(); i++) {
            harpy.update(DT, player);
        }
        assertTrue(harpy.isDiving(), "Harpy should enter diving state");

        // Advance through 0.55s LOCK_TIME into PLUNGE
        for (int i = 0; i < 45; i++) {
            harpy.update(DT, player);
        }

        // Simulate plunging directly into the solid platform
        harpy.setX(220f);
        harpy.setY(175f);
        boolean hitSolid = ArenaMapManager.resolveFlyingHarpyCollisions(colliders, harpy, 80f, 800f);

        assertTrue(hitSolid, "Harpy overlapping solid platform should trigger solid collision");
        assertFalse(solidPlatform.overlapsAnyBox(harpy.getX(), harpy.getY(), harpy.getWidth(), harpy.getHeight()),
                "Harpy must not remain overlapping inside solid platform");
        assertTrue(harpy.getY() >= 200f, "Harpy should be pushed above platform top (200), was y=" + harpy.getY());

        // Subsequent updates should climb/return cleanly to Hover without getting stuck
        for (int i = 0; i < 120 && harpy.isDiving(); i++) {
            harpy.update(DT, player);
            ArenaMapManager.resolveFlyingHarpyCollisions(colliders, harpy, 80f, 800f);
        }
        assertFalse(harpy.isDiving(), "Harpy should recover cleanly back to hover state after hitting a platform");
    }

    @Test
    void harpyClimbDoesNotSnapDownwardIntoPlatform() {
        PolygonCollider solidPlatform = PolygonCollider.fromRectangle(100f, 200f, 300f, 40f, false);
        List<PolygonCollider> colliders = Collections.singletonList(solidPlatform);

        // Start harpy well above platform (groundY=80 => hoverY=200, harpy at y=360)
        DivingHarpy harpy = new DivingHarpy(220f, 80f);
        Player player = newPlayer(220f, 80f, true);
        for (int i = 0; i < 180 && !harpy.isDiving(); i++) {
            harpy.update(DT, player);
        }
        assertTrue(harpy.isDiving(), "Harpy should enter diving state");
        for (int i = 0; i < 45; i++) {
            harpy.update(DT, player);
        }

        // Hit platform and ensure climb finishes cleanly without dropping downward into the platform
        harpy.setY(215f);
        ArenaMapManager.resolveFlyingHarpyCollisions(colliders, harpy, 80f, 800f);
        assertTrue(harpy.getY() >= 240f);
        float yAfterPush = harpy.getY();

        // Update once: climb above hoverY should NOT pull Harpy downward back into the platform
        harpy.update(DT, player);
        assertTrue(harpy.getY() >= yAfterPush,
                "CLIMB must not snap Harpy downward into platform (was " + yAfterPush + ", now " + harpy.getY() + ")");
    }

    @Test
    void harpyDoesNotHoverInsideOneWayPlatform() {
        PolygonCollider oneWayPlatform = PolygonCollider.fromRectangle(100f, 184f, 250f, 16f, true);
        List<PolygonCollider> colliders = Collections.singletonList(oneWayPlatform);

        DivingHarpy harpy = new DivingHarpy(200f, 80f);
        harpy.setY(190f); // overlaps one-way platform [184, 200] while hovering

        ArenaMapManager.resolveFlyingHarpyCollisions(colliders, harpy, 80f, 800f);

        assertFalse(oneWayPlatform.overlapsAnyBox(harpy.getX(), harpy.getY(), harpy.getWidth(), harpy.getHeight()),
                "Hovering Harpy must be nudged above one-way platform");
        assertTrue(harpy.getY() >= 200f, "Harpy y should be >= platform top 200, got " + harpy.getY());
        assertTrue(harpy.getGroundY() >= 200f, "Harpy groundY should update to >= 200, got " + harpy.getGroundY());
    }

    @Test
    void meleeEnemiesDoNotPursueOrDashWhenPlayerIsOnDifferentElevation() {
        // Player 140px higher than all 4 melee enemies
        Player highPlayer = newPlayer(350f, 240f, true);
        Player sameLevelPlayer = newPlayer(350f, 100f, true);

        TempleMonk monk = new TempleMonk(200f, 100f);
        ForgeBrute brute = new ForgeBrute(200f, 100f);
        ShieldBulwark bulwark = new ShieldBulwark(200f, 100f);
        SporeMinion minion = new SporeMinion(200f, 100f);

        for (int i = 0; i < 60; i++) {
            monk.update(DT, highPlayer);
            brute.update(DT, highPlayer);
            bulwark.update(DT, highPlayer);
            minion.update(DT, highPlayer);
        }

        assertEquals(200f, monk.getX(), 0.001f, "TempleMonk must not chase or dash at high player");
        assertFalse(monk.isDashing(), "TempleMonk must not initiate Palm Dash at high player");
        assertEquals(200f, brute.getX(), 0.001f, "ForgeBrute must not chase high player");
        assertEquals(200f, bulwark.getX(), 0.001f, "ShieldBulwark must not chase high player");
        assertEquals(200f, minion.getX(), 0.001f, "SporeMinion must not chase high player");

        // Now place player on the same elevation -> all melee enemies pursue
        for (int i = 0; i < 30; i++) {
            monk.update(DT, sameLevelPlayer);
            brute.update(DT, sameLevelPlayer);
            bulwark.update(DT, sameLevelPlayer);
            minion.update(DT, sameLevelPlayer);
        }

        assertTrue(monk.getX() > 200f, "TempleMonk should pursue same-elevation player");
        assertTrue(brute.getX() > 200f, "ForgeBrute should pursue same-elevation player");
        assertTrue(bulwark.getX() > 200f, "ShieldBulwark should pursue same-elevation player");
        assertTrue(minion.getX() > 200f, "SporeMinion should pursue same-elevation player");
    }

    @Test
    void meleeEnemyStopsAtPlatformEdgeAndDoesNotFall() {
        // Raised platform from x=100..300 at y=200 (top=200), plus lower floor at y=80
        PolygonCollider raisedPlatform = PolygonCollider.fromRectangle(100f, 184f, 200f, 16f, true);
        PolygonCollider floor = PolygonCollider.fromRectangle(0f, 0f, 800f, 80f, false);
        List<PolygonCollider> world = Arrays.asList(raisedPlatform, floor);

        TempleMonk monk = new TempleMonk(220f, 200f);
        // Player on same elevation (y=200) but to the right across a gap
        Player playerAcrossGap = newPlayer(380f, 200f, true);

        for (int i = 0; i < 180; i++) {
            float prevX = monk.getX();
            float prevY = monk.getY();
            monk.update(DT, playerAcrossGap);
            ArenaMapManager.resolveGroundedEnemyCollisions(world, monk, prevX, prevY, 80f, DT);
            assertEquals(200f, monk.getY(), 0.5f, "Monk must stay on platform at y=200 (frame " + i + ")");
            assertTrue(monk.getX() + monk.getWidth() <= 306f,
                    "Monk must stop at platform right edge x=300 (x=" + monk.getX() + ")");
        }

        // Also verify grounded enemy still walks cleanly down a gentle walkable slope
        PolygonCollider slope = new PolygonCollider(new float[] {
                0f, 80f,
                200f, 160f,
                400f, 160f,
                400f, 80f
        }, false);
        List<PolygonCollider> slopeWorld = Collections.singletonList(slope);

        TempleMonk slopeMonk = new TempleMonk(220f, 160f);
        Player downhillPlayer = newPlayer(60f, 104f, true);
        for (int i = 0; i < 90; i++) {
            float prevX = slopeMonk.getX();
            float prevY = slopeMonk.getY();
            slopeMonk.update(DT, downhillPlayer);
            ArenaMapManager.resolveGroundedEnemyCollisions(slopeWorld, slopeMonk, prevX, prevY, 80f, DT);
        }
        assertTrue(slopeMonk.getX() < 200f, "Enemy should walk down gentle slope past x=200, got x=" + slopeMonk.getX());
        assertTrue(slopeMonk.getY() < 160f && slopeMonk.getY() >= 80f,
                "Enemy should smoothly descend slope surface, got y=" + slopeMonk.getY());
    }

    @Test
    void bossFallsOntoLowerFloorAndFollowsSlopeInsteadOfFloating() {
        PolygonCollider floor = PolygonCollider.fromRectangle(0f, 0f, 800f, 160f, false);
        List<PolygonCollider> floorWorld = Collections.singletonList(floor);

        // Spawn Rootwarden high above the floor (y=400 while floor is at y=160)
        RootwardenBoss rootwarden = new RootwardenBoss(400f, 400f);
        for (int i = 0; i < 90; i++) {
            float prevX = rootwarden.getX();
            float prevY = rootwarden.getY();
            ArenaMapManager.resolveBossCollisions(floorWorld, rootwarden, prevX, prevY, 160f, DT);
        }
        assertEquals(160f, rootwarden.getY(), 0.5f, "Boss must fall onto lower floor instead of floating");
        assertEquals(160f, rootwarden.getGroundY(), 0.5f, "Boss groundY must match floor at 160");

        // Place FallenAbbot at top of a gentle slope (160 -> 80) and walk left downhill
        PolygonCollider slope = new PolygonCollider(new float[] {
                0f, 80f,
                200f, 160f,
                500f, 160f,
                500f, 80f
        }, false);
        List<PolygonCollider> slopeWorld = Collections.singletonList(slope);

        FallenAbbotBoss abbot = new FallenAbbotBoss(240f, 160f);
        for (int i = 0; i < 120; i++) {
            float prevX = abbot.getX();
            float prevY = abbot.getY();
            abbot.moveX(-70f * DT);
            ArenaMapManager.resolveBossCollisions(slopeWorld, abbot, prevX, prevY, 80f, DT);
        }
        assertTrue(abbot.getX() < 200f, "Boss should walk onto slope past x=200");
        assertTrue(abbot.getY() < 160f && abbot.getY() >= 80f,
                "Boss should follow slope down instead of floating at 160, got y=" + abbot.getY());
        assertEquals(abbot.getY(), abbot.getGroundY(), 1f, "Boss groundY must track slope elevation");
    }

    @Test
    void bossLeapSlamKeepsArcAndLandsOnLowerGround() {
        PolygonCollider highShelf = PolygonCollider.fromRectangle(300f, 120f, 200f, 56f, false);
        PolygonCollider lowFloor = PolygonCollider.fromRectangle(0f, 0f, 800f, 80f, false);
        List<PolygonCollider> world = Arrays.asList(highShelf, lowFloor);

        final LeapSlamAction leap = new LeapSlamAction(
                50f, 600f, 0.1f, 0.4f, 120f, 0.2f, 20f, 100f, 40f, 0f, 0f, 0f);
        BossEnemy testBoss = new BossEnemy("Leap Tester", 360f, 176f, 72f, 150f, 500, 70f, 100f, 50f) {
            {
                addPhase(new BossPhase("Leap Phase", 1.0f, new ChaseMovement(50f), 0.05f, 0.05f)
                        .add("Leap Slam", leap, 1, 50f, 600f), 1.0f);
                startEncounter();
            }
        };

        Player target = newPlayer(140f, 80f, true);
        boolean sawAirborneAboveStart = false;
        boolean landedOnLowFloor = false;

        for (int i = 0; i < 240; i++) {
            float prevX = testBoss.getX();
            float prevY = testBoss.getY();
            testBoss.update(DT, target);
            float terrainFloorY = testBoss.getX() + testBoss.getWidth() * 0.5f >= 300f ? 176f : 80f;
            ArenaMapManager.resolveBossCollisions(world, testBoss, prevX, prevY, terrainFloorY, DT);

            if (leap.isAirborne() && testBoss.getY() > 176f) {
                sawAirborneAboveStart = true;
            }
            if (sawAirborneAboveStart && leap.isLanding()) {
                assertEquals(80f, testBoss.getY(), 1f, "Boss should land cleanly on lower floor at y=80");
                assertEquals(80f, testBoss.getGroundY(), 1f, "Boss groundY should update to 80");
                landedOnLowFloor = true;
                break;
            }
        }

        assertTrue(sawAirborneAboveStart, "Boss leap slam should preserve airborne parabolic arc");
        assertTrue(landedOnLowFloor, "Boss leap slam should land on lower ground rather than mid-air at 176");
    }
}
