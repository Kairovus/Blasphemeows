package com.Blasphemeows.enemy;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.enemy.ai.EnemyState;
import com.Blasphemeows.enemy.ai.EnemyStateMachine;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.score.EnemyScoreType;
import com.Blasphemeows.systems.AudioManager;

/**
 * Base abstract class for all Enemies.
 * Encapsulates health, position, movement, state flags, and combat interaction.
 */
public abstract class Enemy {
    protected String name;
    protected float x;
    protected float y;
    protected float width;
    protected float height;
    protected float velocityX;
    protected float velocityY;
    protected boolean facingRight = false;

    protected int hp;
    protected int maxHp;
    protected float moveSpeed;
    protected int xpReward = 3; // Regular enemy awards 3 XP by default
    protected EnemyScoreType scoreType = EnemyScoreType.NORMAL_REGIONAL;

    // Defense and stun mechanics
    protected boolean hasFrontShield = false;
    protected boolean isVulnerableWindow = false;
    protected float stunTimer = 0f;
    protected boolean isFrozen = false;

    // Projectile emission
    protected final java.util.List<com.Blasphemeows.combat.Projectile> pendingProjectiles = new java.util.ArrayList<com.Blasphemeows.combat.Projectile>();

    // Active attack hitbox / danger zone
    protected com.Blasphemeows.combat.Hitbox currentAttackHitbox = null;
    protected boolean telegraphingAttack;
    private float attackHitboxOffsetY;
    private boolean attackConnected;

    // Enemy AI (State Pattern): tiap musuh punya state machine sendiri
    protected final EnemyStateMachine stateMachine = new EnemyStateMachine();
    protected float groundY;
    protected boolean facingLocked;
    protected boolean awardsReward = true;
    private final java.util.List<Enemy> pendingSpawns = new java.util.ArrayList<Enemy>();
    // Hitbox serangan tambahan yang aktif bersamaan (mis. beberapa pilar boss); ikut digambar di debug overlay
    protected final java.util.List<Hitbox> extraAttackHitboxes = new java.util.ArrayList<Hitbox>();

    public Enemy(String name, float x, float y, float width, float height, int maxHp, float moveSpeed) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.moveSpeed = moveSpeed;
        this.groundY = y;
    }

    /**
     * Template method: urutan update yang sama untuk semua musuh
     * (status effect -> interupsi stun -> arah hadap -> state machine).
     * Subclass cukup mendaftarkan state/strategy di konstruktornya.
     */
    public void update(float delta, Player player) {
        updateStatusEffects(delta);
        if (!isAlive() || player == null) return;
        if (isStunnedOrFrozen()) {
            onInterrupted(delta);
            return;
        }
        if (!facingLocked) {
            facingRight = player.getX() > x;
        }
        stateMachine.update(this, player, delta);
    }

    /** Dipanggil tiap frame saat musuh sedang stun/freeze: batalkan aksi yang sedang berjalan. */
    protected void onInterrupted(float delta) {
        telegraphingAttack = false;
        facingLocked = false;
        stateMachine.interrupt(this);
        clearAttackHitbox();
    }

    // ---- API untuk EnemyState / EnemyActionStrategy ----
    public void changeState(EnemyState next) {
        stateMachine.changeState(this, next);
    }

    public String getStateName() {
        return stateMachine.getCurrentStateName();
    }

    public void moveX(float dx) { this.x += dx; }
    public void lockFacing(boolean locked) { this.facingLocked = locked; }
    public void setFacingRight(boolean facingRight) { this.facingRight = facingRight; }
    public void setTelegraphing(boolean telegraphing) { this.telegraphingAttack = telegraphing; }
    public void setVulnerableWindow(boolean vulnerable) { this.isVulnerableWindow = vulnerable; }
    public void setFrontShield(boolean shield) { this.hasFrontShield = shield; }
    public float getMoveSpeed() { return moveSpeed; }
    public float getGroundY() { return groundY; }
    public void setGroundY(float groundY) { this.groundY = groundY; }
    public float getVelocityY() { return velocityY; }
    public void setVelocityY(float velocityY) { this.velocityY = velocityY; }
    public boolean awardsReward() { return awardsReward; }
    public java.util.List<Hitbox> getExtraAttackHitboxes() { return extraAttackHitboxes; }

    /** Mati tanpa memberi XP/skor (mis. minion yang meledak sendiri). */
    public void defeatWithoutReward() {
        this.awardsReward = false;
        this.hp = 0;
    }

    /** Musuh baru yang dimunculkan musuh ini (mis. minion); GameScreen memindahkannya ke daftar musuh aktif. */
    public void queueSpawn(Enemy enemy) {
        if (enemy != null) pendingSpawns.add(enemy);
    }

    public void drainPendingSpawns(java.util.List<Enemy> out) {
        if (!pendingSpawns.isEmpty()) {
            out.addAll(pendingSpawns);
            pendingSpawns.clear();
        }
    }

    /** Mulai serangan berbasis hitbox; hitbox diposisikan di depan musuh dengan offset Y tertentu. */
    public void startAttackHitbox(Hitbox hitbox, float offsetY) {
        this.currentAttackHitbox = hitbox;
        this.attackHitboxOffsetY = offsetY;
        this.attackConnected = false;
        placeAttackHitbox();
    }

    private void placeAttackHitbox() {
        if (currentAttackHitbox == null) return;
        float hbX = facingRight ? (x + width) : (x - currentAttackHitbox.getWidth());
        currentAttackHitbox.setPosition(hbX, y + attackHitboxOffsetY);
    }

    /** Ikuti musuh, majukan fase hitbox, lalu beri damage ke pemain bila fase ACTIVE mengenai pemain. */
    public void updateAttackHitbox(float delta, Player player) {
        if (currentAttackHitbox == null) return;
        placeAttackHitbox();
        currentAttackHitbox.update(delta);
        resolveAttackHit(player);
    }

    /** Satu ayunan hanya bisa mengenai pemain satu kali. Damage tetap melewati i-frame lewat Player.takeDamage. */
    public boolean resolveAttackHit(Player player) {
        Hitbox hb = currentAttackHitbox;
        if (hb == null || attackConnected || player == null || !hb.isDamageActive()) return false;
        if (hb.overlaps(player.getX(), player.getY(), player.getWidth(), player.getHeight())) {
            attackConnected = true;
            player.takeDamage((int) hb.getDamage());
            return true;
        }
        return false;
    }

    public void updateStatusEffects(float delta) {
        if (stunTimer > 0f) {
            stunTimer -= delta;
            if (stunTimer <= 0f) {
                stunTimer = 0f;
                isFrozen = false;
                System.out.println("[Enemy] " + name + " recovered from stun/freeze!");
            }
        }
    }

    public boolean isStunnedOrFrozen() {
        return stunTimer > 0f;
    }

    public void stun(float duration) {
        this.stunTimer = Math.max(this.stunTimer, duration);
        this.velocityX = 0f;
        this.velocityY = 0f;
        this.telegraphingAttack = false;
        System.out.println("[Enemy] " + name + " STUNNED for " + duration + "s!");
    }

    public void freeze(float duration) {
        this.isFrozen = true;
        stun(duration);
        System.out.println("[Enemy] " + name + " FROZEN in ice for " + duration + "s!");
    }

    /**
     * Hit resolution with shield logic.
     * @param damage Raw damage amount
     * @param canBreakShield Whether this attack carries shield-breaking capability (e.g. Greatsword Heavy)
     * @param attackerX X position of attacker to determine front or back hit
     */
    public boolean takeHit(float damage, boolean canBreakShield, float attackerX) {
        if (!isAlive()) return false;

        boolean hitFromFront = (facingRight && attackerX > x) || (!facingRight && attackerX < x);

        // Shield Bulwark Frontal Defense Logic
        if (hasFrontShield && hitFromFront && !isStunnedOrFrozen()) {
            if (isVulnerableWindow && canBreakShield) {
                // Break shield window: Stun enemy for 1 second!
                stun(1.0f);
                int actualDmg = (int) damage;
                hp = Math.max(0, hp - actualDmg);
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.SHIELD_BREAK);
                System.out.println("⚡ [COUNTER] " + name + "'s guard was shattered by Heavy Attack! Stunned for 1.0s! Took " + actualDmg + " dmg.");
                return true;
            } else {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.SHIELD_BLOCK);
                System.out.println("🛡️ [BLOCKED] " + name + "'s shield deflected the attack from the front!");
                return false;
            }
        }

        // Standard or back hit
        int actualDmg = (int) damage;
        hp = Math.max(0, hp - actualDmg);
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.HIT_ENEMY);
        System.out.println("💥 [HIT] " + name + " took " + actualDmg + " damage! (" + hp + "/" + maxHp + " HP remaining)");
        return true;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    public void spawnProjectile(com.Blasphemeows.combat.Projectile projectile) {
        if (projectile != null) {
            pendingProjectiles.add(projectile);
        }
    }

    public void drainPendingProjectiles(java.util.List<com.Blasphemeows.combat.Projectile> out) {
        if (!pendingProjectiles.isEmpty()) {
            out.addAll(pendingProjectiles);
            pendingProjectiles.clear();
        }
    }

    // Getters and Setters
    public String getName() { return name; }
    public float getX() { return x; }
    public void setX(float x) { this.x = x; }
    public float getY() { return y; }
    public void setY(float y) { this.y = y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public int getHp() { return hp; }
    public int getMaxHp() { return maxHp; }
    public boolean isFacingRight() { return facingRight; }
    public boolean hasFrontShield() { return hasFrontShield; }
    public boolean isVulnerableWindow() { return isVulnerableWindow; }
    public boolean isFrozen() { return isFrozen; }
    public boolean isTelegraphingAttack() { return telegraphingAttack; }
    public int getXpReward() { return xpReward; }
    public EnemyScoreType getScoreType() { return scoreType; }

    public com.Blasphemeows.combat.Hitbox getCurrentAttackHitbox() {
        return currentAttackHitbox;
    }

    public void clearAttackHitbox() {
        if (currentAttackHitbox != null) {
            currentAttackHitbox.deactivate();
            currentAttackHitbox = null;
        }
        attackConnected = false;
    }
}
