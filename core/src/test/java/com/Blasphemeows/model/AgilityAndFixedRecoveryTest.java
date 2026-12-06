package com.Blasphemeows.model;

import static org.junit.jupiter.api.Assertions.*;

import com.Blasphemeows.combat.AttackData;
import com.Blasphemeows.combat.AttackStrategy;
import com.Blasphemeows.combat.GreatswordAttackStrategy;
import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.combat.SpearAttackStrategy;
import com.Blasphemeows.combat.SwordAttackStrategy;
import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.state.AttackState;
import com.Blasphemeows.state.DashState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AgilityAndFixedRecoveryTest {

    @BeforeEach
    void setUp() {
        GameManager.getInstance().resetProgress();
    }

    @AfterEach
    void tearDown() {
        GameManager.getInstance().resetProgress();
    }

    @Test
    void agilityInvestmentAndScalingCapsWorkAsExpected() {
        PlayerAttributes attrs = new PlayerAttributes();
        assertEquals(10, attrs.getAgility());
        assertEquals(10, attrs.getAttributeValue(AttributeType.AGILITY));
        assertEquals(1.0f, attrs.getMoveSpeedMultiplier(), 0.0001f);
        assertEquals(1.0f, attrs.getJumpHeightMultiplier(), 0.0001f);
        assertEquals(1.0f, attrs.getDashRangeMultiplier(), 0.0001f);

        attrs.setAttributePoints(5);
        for (int i = 0; i < 5; i++) {
            assertTrue(attrs.spendAttributePoint(AttributeType.AGILITY));
        }
        assertEquals(15, attrs.getAgility());
        assertEquals(1.15f, attrs.getMoveSpeedMultiplier(), 0.0001f);
        assertEquals(1.125f, attrs.getJumpHeightMultiplier(), 0.0001f);
        assertEquals(1.15f, attrs.getDashRangeMultiplier(), 0.0001f);

        attrs.setAgility(20);
        assertEquals(1.30f, attrs.getMoveSpeedMultiplier(), 0.0001f);
        assertEquals(1.25f, attrs.getJumpHeightMultiplier(), 0.0001f);
        assertEquals(1.30f, attrs.getDashRangeMultiplier(), 0.0001f);

        // Caps at high agility
        attrs.setAgility(100);
        assertEquals(1.60f, attrs.getMoveSpeedMultiplier(), 0.0001f);
        assertEquals(1.50f, attrs.getJumpHeightMultiplier(), 0.0001f);
        assertEquals(1.60f, attrs.getDashRangeMultiplier(), 0.0001f);
    }

    @Test
    void playerMoveSpeedScalesWithAgility() {
        Player basePlayer = new Player(new PlayerAttributes(10, 10, 10, 10), new SwordAttackStrategy());
        Player agilePlayer = new Player(new PlayerAttributes(10, 10, 10, 20), new SwordAttackStrategy());

        basePlayer.move(1f);
        agilePlayer.move(1f);

        assertEquals(205f, basePlayer.getVelocityX(), 0.01f);
        assertEquals(205f * 1.30f, agilePlayer.getVelocityX(), 0.01f);
        assertEquals(agilePlayer.getEffectiveMoveSpeed(), agilePlayer.getVelocityX(), 0.01f);
    }

    @Test
    void playerJumpVelocityAndPeakHeightScaleWithAgility() {
        Player basePlayer = new Player(new PlayerAttributes(10, 10, 10, 10), new SwordAttackStrategy());
        Player agilePlayer = new Player(new PlayerAttributes(10, 10, 10, 20), new SwordAttackStrategy());

        basePlayer.jump();
        agilePlayer.jump();

        assertEquals(440f, basePlayer.getVelocityY(), 0.01f);
        assertEquals(440f * (float) Math.sqrt(1.25f), agilePlayer.getVelocityY(), 0.05f);

        float basePeak = simulatePeakJumpHeight(basePlayer);
        float agilePeak = simulatePeakJumpHeight(agilePlayer);
        assertEquals(basePeak * 1.25f, agilePeak, 1.5f);
    }

    @Test
    void playerDashAndMonkDashRangeScaleWithAgilityWithFixedDuration() {
        // Regular Dodge
        Player basePlayer = new Player(new PlayerAttributes(10, 10, 10, 10), new SwordAttackStrategy());
        Player agilePlayer = new Player(new PlayerAttributes(10, 10, 10, 20), new SwordAttackStrategy());

        basePlayer.performDodgeOrDash();
        agilePlayer.performDodgeOrDash();

        DashState baseDash = assertInstanceOf(DashState.class, basePlayer.getStateMachine().getCurrentState());
        DashState agileDash = assertInstanceOf(DashState.class, agilePlayer.getStateMachine().getCurrentState());
        assertEquals(baseDash.getDuration(), agileDash.getDuration(), 0.0001f);
        assertEquals(baseDash.getDashSpeed() * 1.30f, agileDash.getDashSpeed(), 0.01f);

        float baseDist = simulateDashDistance(basePlayer, baseDash.getDuration());
        float agileDist = simulateDashDistance(agilePlayer, agileDash.getDuration());
        assertEquals(baseDist * 1.30f, agileDist, 0.5f);

        // Monk Dash
        GameManager.getInstance().unlockAbility(GameManager.Ability.MONK_DASH);
        Player baseMonk = new Player(new PlayerAttributes(10, 10, 10, 10), new SwordAttackStrategy());
        Player agileMonk = new Player(new PlayerAttributes(10, 10, 10, 20), new SwordAttackStrategy());

        baseMonk.performDodgeOrDash();
        agileMonk.performDodgeOrDash();

        DashState baseMonkDash = assertInstanceOf(DashState.class, baseMonk.getStateMachine().getCurrentState());
        DashState agileMonkDash = assertInstanceOf(DashState.class, agileMonk.getStateMachine().getCurrentState());
        assertTrue(baseMonkDash.isMonkDashUpgraded());
        assertTrue(agileMonkDash.isMonkDashUpgraded());
        assertEquals(baseMonkDash.getDuration(), agileMonkDash.getDuration(), 0.0001f);

        float baseMonkDist = simulateDashDistance(baseMonk, baseMonkDash.getDuration());
        float agileMonkDist = simulateDashDistance(agileMonk, agileMonkDash.getDuration());
        assertEquals(baseMonkDist * 1.30f, agileMonkDist, 0.5f);
    }

    @Test
    void attackRecoveryAndDamageAreFixedRegardlessOfAgility() {
        AttackData sample = new AttackData("Test", false, 1.0f, 10f, 0.05f, 0.12f, 0.20f, 44f, 36f, false);
        assertEquals(0.20f, sample.getRecoveryDuration(), 0.0001f);
        assertEquals(0.37f, sample.getTotalDuration(), 0.0001f);

        AttackStrategy[] strategies = new AttackStrategy[] {
                new SwordAttackStrategy(),
                new GreatswordAttackStrategy(),
                new SpearAttackStrategy()
        };

        for (AttackStrategy strategy : strategies) {
            Player lowAgi = new Player(new PlayerAttributes(10, 12, 10, 10), strategy);
            Player highAgi = new Player(new PlayerAttributes(10, 12, 10, 30), strategy);

            lowAgi.performLightAttack();
            highAgi.performLightAttack();

            AttackState lowState = assertInstanceOf(AttackState.class, lowAgi.getStateMachine().getCurrentState());
            AttackState highState = assertInstanceOf(AttackState.class, highAgi.getStateMachine().getCurrentState());
            assertEquals(lowState.getTotalDuration(), highState.getTotalDuration(), 0.0001f);

            Hitbox lowHitbox = lowAgi.getActiveHitboxes().get(0);
            Hitbox highHitbox = highAgi.getActiveHitboxes().get(0);
            assertEquals(lowHitbox.getDamage(), highHitbox.getDamage(), 0.0001f);
        }
    }

    private static float simulatePeakJumpHeight(Player player) {
        float startY = player.getY();
        float maxY = startY;
        float dt = 0.002f;
        for (int i = 0; i < 600; i++) {
            player.update(dt);
            if (player.getY() > maxY) {
                maxY = player.getY();
            }
            if (player.getVelocityY() <= 0f) {
                break;
            }
        }
        return maxY - startY;
    }

    private static float simulateDashDistance(Player player, float duration) {
        float startX = player.getX();
        float dt = 0.002f;
        int steps = (int) Math.ceil((duration + 0.01f) / dt);
        for (int i = 0; i < steps; i++) {
            player.update(dt);
        }
        return player.getX() - startX;
    }
}
