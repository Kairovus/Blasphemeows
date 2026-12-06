package com.Blasphemeows.model;

import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.observer.PlayerObserver;
import com.Blasphemeows.systems.AudioManager;

import java.util.ArrayList;
import java.util.List;

/**
 * PlayerAttributes (Observer Subject)
 * Stores and manages player stats: Vitality, Strength, Endurance, Agility.
 * Also manages Level, Experience (XP), and Attribute Points.
 * Broadcasts changes to registered PlayerObserver instances.
 */
public class PlayerAttributes {
    private final List<PlayerObserver> observers = new ArrayList<PlayerObserver>();

    // RPG Attributes
    private int vitality = 10;   // HP Max = vitality * 12
    private int strength = 10;   // Primary Physical damage scaling = 1.0 + (strength * 0.06)
    private int endurance = 10;  // Max stamina = endurance * 10
    private int agility = 10;    // Move speed, jump height, and dash range scaling

    // Level & Experience Progression
    private int level = 1;
    private int currentXP = 0;
    private int attributePoints = 0;

    private int currentHP;
    private float currentStamina;
    private float staminaRegenRate = 18.0f; // stamina per second

    // Healing charges (max 3 times)
    private int maxHealCharges = 3;
    private int healCharges = 3;
    private int healAmount = 45;

    public PlayerAttributes() {
        this.currentHP = getMaxHP();
        this.currentStamina = getMaxStamina();
    }

    public PlayerAttributes(int vitality, int strength, int endurance, int agility) {
        this.vitality = vitality;
        this.strength = strength;
        this.endurance = endurance;
        this.agility = agility;
        this.currentHP = getMaxHP();
        this.currentStamina = getMaxStamina();
    }

    // Observer management
    public void registerObserver(PlayerObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
            observer.onHealthChanged(currentHP, getMaxHP());
            observer.onStaminaChanged(currentStamina, getMaxStamina());
            observer.onLevelChanged(level, currentXP, getNextLevelXP(), attributePoints);
        }
    }

    public void removeObserver(PlayerObserver observer) {
        observers.remove(observer);
    }

    public void notifyCombatLog(String message) {
        for (PlayerObserver observer : observers) {
            observer.onCombatLog(message);
        }
    }

    public void notifyAbilityUnlocked(GameManager.Ability ability) {
        for (PlayerObserver observer : observers) {
            observer.onAbilityUnlocked(ability);
        }
    }

    public void notifyStateChanged(String stateName) {
        for (PlayerObserver observer : observers) {
            observer.onStateChanged(stateName);
        }
    }

    public void notifyLevelChanged() {
        for (PlayerObserver observer : observers) {
            observer.onLevelChanged(level, currentXP, getNextLevelXP(), attributePoints);
        }
    }

    public void notifyLevelUp(int newLevel, int levelsGained, int totalAttributePoints) {
        for (PlayerObserver observer : observers) {
            observer.onLevelUp(newLevel, levelsGained, totalAttributePoints);
        }
    }

    // Experience and Leveling
    public int getNextLevelXP() {
        return 15 + (level * 10);
    }

    public void addXP(int amount) {
        if (amount <= 0) return;
        currentXP += amount;
        notifyCombatLog("+" + amount + " XP");

        int levelsGained = 0;
        while (currentXP >= getNextLevelXP()) {
            currentXP -= getNextLevelXP();
            level++;
            attributePoints++;
            levelsGained++;
            notifyCombatLog("Level " + level + " (+1 PT)");
        }
        if (levelsGained > 0) {
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.LEVEL_UP);
            notifyLevelUp(level, levelsGained, attributePoints);
        }
        notifyLevelChanged();
    }

    public boolean spendAttributePoint(AttributeType type) {
        if (attributePoints <= 0) {
            notifyCombatLog("No Points");
            return false;
        }
        attributePoints--;
        investPoint(type);
        notifyLevelChanged();
        return true;
    }

    // Health operations
    public void takeDamage(int dmg) {
        if (dmg <= 0) return;
        this.currentHP = Math.max(0, this.currentHP - dmg);
        for (PlayerObserver observer : observers) {
            observer.onHealthChanged(this.currentHP, getMaxHP());
        }
    }

    public void heal(int amount) {
        if (amount <= 0) return;
        this.currentHP = Math.min(getMaxHP(), this.currentHP + amount);
        for (PlayerObserver observer : observers) {
            observer.onHealthChanged(this.currentHP, getMaxHP());
        }
    }

    public boolean useHealCharge() {
        if (healCharges <= 0) {
            notifyCombatLog("No Flasks");
            return false;
        }
        if (currentHP >= getMaxHP()) {
            notifyCombatLog("HP Full");
            return false;
        }
        healCharges--;
        heal(healAmount);
        notifyCombatLog("+" + healAmount + " HP (" + healCharges + "/" + maxHealCharges + ")");
        return true;
    }

    public void refillHealCharges() {
        this.healCharges = maxHealCharges;
        notifyCombatLog("Flasks " + maxHealCharges + "/" + maxHealCharges);
    }

    public void restoreFullHealthAndStamina() {
        this.currentHP = getMaxHP();
        this.currentStamina = getMaxStamina();
        this.healCharges = maxHealCharges;
        for (PlayerObserver observer : observers) {
            observer.onHealthChanged(this.currentHP, getMaxHP());
            observer.onStaminaChanged(this.currentStamina, getMaxStamina());
        }
    }

    // Stamina operations
    public boolean consumeStamina(float cost) {
        if (currentStamina >= cost) {
            currentStamina -= cost;
            for (PlayerObserver observer : observers) {
                observer.onStaminaChanged(currentStamina, getMaxStamina());
            }
            return true;
        }
        notifyCombatLog("Stamina " + (int) currentStamina + "/" + (int) cost);
        return false;
    }

    public void regenerateStamina(float delta) {
        if (currentStamina < getMaxStamina()) {
            currentStamina = Math.min(getMaxStamina(), currentStamina + (staminaRegenRate * delta));
            for (PlayerObserver observer : observers) {
                observer.onStaminaChanged(currentStamina, getMaxStamina());
            }
        }
    }

    // Stat investment
    public void investPoint(AttributeType type) {
        switch (type) {
            case VITALITY:
                vitality++;
                currentHP = Math.min(getMaxHP(), currentHP + 12);
                break;
            case STRENGTH:
                strength++;
                break;
            case ENDURANCE:
                endurance++;
                currentStamina = Math.min(getMaxStamina(), currentStamina + 10f);
                break;
            case AGILITY:
                agility++;
                break;
        }
        for (PlayerObserver observer : observers) {
            observer.onHealthChanged(currentHP, getMaxHP());
            observer.onStaminaChanged(currentStamina, getMaxStamina());
        }
        notifyCombatLog(type.getLabel() + " " + getAttributeValue(type));
    }

    public int getAttributeValue(AttributeType type) {
        switch (type) {
            case VITALITY: return vitality;
            case STRENGTH: return strength;
            case ENDURANCE: return endurance;
            case AGILITY: return agility;
            default: return 10;
        }
    }

    // Scaling values
    public int getMaxHP() {
        return vitality * 12;
    }

    public float getMaxStamina() {
        return endurance * 10.0f;
    }

    public float getPhysicalDamageScaling() {
        return 1.0f + (strength * 0.06f);
    }

    public float getMoveSpeedMultiplier() {
        return Math.min(1.60f, 1.0f + Math.max(0, agility - 10) * 0.03f);
    }

    public float getJumpHeightMultiplier() {
        return Math.min(1.50f, 1.0f + Math.max(0, agility - 10) * 0.025f);
    }

    public float getDashRangeMultiplier() {
        return Math.min(1.60f, 1.0f + Math.max(0, agility - 10) * 0.03f);
    }

    // Getters and Setters
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public int getCurrentXP() { return currentXP; }
    public void setCurrentXP(int currentXP) { this.currentXP = currentXP; }
    public int getAttributePoints() { return attributePoints; }
    public void setAttributePoints(int attributePoints) { this.attributePoints = attributePoints; }

    public int getVitality() { return vitality; }
    public void setVitality(int vitality) { this.vitality = vitality; }
    public int getStrength() { return strength; }
    public void setStrength(int strength) { this.strength = strength; }
    public int getEndurance() { return endurance; }
    public void setEndurance(int endurance) { this.endurance = endurance; }
    public int getAgility() { return agility; }
    public void setAgility(int agility) { this.agility = agility; }

    public int getCurrentHP() { return currentHP; }
    public void setCurrentHP(int currentHP) { this.currentHP = currentHP; }
    public float getCurrentStamina() { return currentStamina; }
    public void setCurrentStamina(float currentStamina) { this.currentStamina = currentStamina; }

    public int getHealCharges() { return healCharges; }
    public void setHealCharges(int healCharges) { this.healCharges = healCharges; }
    public int getMaxHealCharges() { return maxHealCharges; }
    public boolean isDead() { return currentHP <= 0; }
}
