package com.Blasphemeows.model;

import static org.junit.jupiter.api.Assertions.*;

import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.observer.PlayerObserver;
import com.Blasphemeows.ui.NotificationPopup;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlayerLevelUpNotificationTest {

    private static class RecordingObserver implements PlayerObserver {
        static final class LevelUpEvent {
            final int newLevel;
            final int levelsGained;
            final int attributePoints;

            LevelUpEvent(int newLevel, int levelsGained, int attributePoints) {
                this.newLevel = newLevel;
                this.levelsGained = levelsGained;
                this.attributePoints = attributePoints;
            }
        }

        final List<LevelUpEvent> levelUps = new ArrayList<LevelUpEvent>();
        final List<String> combatLogs = new ArrayList<String>();

        @Override public void onHealthChanged(int currentHP, int maxHP) {}
        @Override public void onStaminaChanged(float currentStamina, float maxStamina) {}
        @Override public void onLevelChanged(int level, int currentXP, int nextLevelXP, int attributePoints) {}
        @Override public void onAbilityUnlocked(GameManager.Ability ability) {}
        @Override public void onStateChanged(String stateName) {}

        @Override
        public void onLevelUp(int newLevel, int levelsGained, int attributePoints) {
            levelUps.add(new LevelUpEvent(newLevel, levelsGained, attributePoints));
        }

        @Override
        public void onCombatLog(String message) {
            combatLogs.add(message);
        }
    }

    @Test
    void doesNotFireOnRegisterBelowThresholdSpendOrSaveLoad() {
        PlayerAttributes attrs = new PlayerAttributes();
        RecordingObserver observer = new RecordingObserver();

        attrs.registerObserver(observer);
        assertTrue(observer.levelUps.isEmpty(), "registerObserver must not emit level-up");

        // Level 1 needs 25 XP (15 + 1 * 10)
        attrs.addXP(24);
        assertEquals(1, attrs.getLevel());
        assertTrue(observer.levelUps.isEmpty(), "XP below threshold must not emit level-up");

        // Simulated save load: setLevel + notifyLevelChanged must not emit level-up
        attrs.setLevel(4);
        attrs.setAttributePoints(2);
        attrs.notifyLevelChanged();
        assertTrue(observer.levelUps.isEmpty(), "Loading a save must not emit level-up");

        // Spending an attribute point must not emit level-up
        assertTrue(attrs.spendAttributePoint(AttributeType.STRENGTH));
        assertTrue(observer.levelUps.isEmpty(), "Spending attribute point must not emit level-up");
    }

    @Test
    void firesOnceForSingleAndMultiLevelUp() {
        PlayerAttributes attrs = new PlayerAttributes();
        RecordingObserver observer = new RecordingObserver();
        attrs.registerObserver(observer);

        // Level 1 -> Level 2 requires 25 XP
        attrs.addXP(25);
        assertEquals(2, attrs.getLevel());
        assertEquals(1, attrs.getAttributePoints());
        assertEquals(1, observer.levelUps.size());
        assertEquals(2, observer.levelUps.get(0).newLevel);
        assertEquals(1, observer.levelUps.get(0).levelsGained);
        assertEquals(1, observer.levelUps.get(0).attributePoints);

        // From Level 2 (0 XP): Level 2->3 needs 35 XP, Level 3->4 needs 45 XP (total 80 XP)
        attrs.addXP(80);
        assertEquals(4, attrs.getLevel());
        assertEquals(3, attrs.getAttributePoints());
        assertEquals(2, observer.levelUps.size(), "Multi-level XP gain should fire one aggregated event");
        RecordingObserver.LevelUpEvent multi = observer.levelUps.get(1);
        assertEquals(4, multi.newLevel);
        assertEquals(2, multi.levelsGained);
        assertEquals(3, multi.attributePoints);
    }

    @Test
    void notificationPopupFormatsAndQueuesLevelUpBanners() {
        NotificationPopup popup = new NotificationPopup();
        popup.showLevelUp(2, 1);

        assertTrue(popup.isShowing());
        assertNotNull(popup.getActiveItem());
        assertEquals("LEVEL UP", popup.getActiveItem().getTitle());
        assertEquals("Level 2 (+1 Attribute Point)", popup.getActiveItem().getSubtitle());

        // Queue a second multi-level banner and advance past total duration (0.28 + 2.40 + 0.45 = 3.13s)
        popup.showLevelUp(4, 2);
        assertEquals("Level 2 (+1 Attribute Point)", popup.getActiveItem().getSubtitle());

        popup.update(3.2f);
        assertTrue(popup.isShowing());
        assertEquals("LEVEL UP", popup.getActiveItem().getTitle());
        assertEquals("Level 4 (+2 Attribute Points)", popup.getActiveItem().getSubtitle());

        popup.update(3.2f);
        assertFalse(popup.isShowing());
        popup.dispose();
    }
}
