package com.Blasphemeows.enemy;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.ChaseMovement;
import com.Blasphemeows.enemy.ai.MeleeHitboxAction;
import com.Blasphemeows.player.Player;

/**
 * Ashen Foundry - Special Enemy.
 * Perisai menahan semua serangan dari depan. Saat Bulwark bersiap menghantam (shield bash) terbuka
 * vulnerability window; Heavy Attack yang mengenainya di jendela itu menghancurkan guard dan membuatnya
 * stagger selama 1 detik, di mana serangan dari depan kembali bisa melukainya.
 *
 * State : Guard (Approach) -> Bash (Opening -> Strike -> Recovery) -> Guard; Staggered saat guard pecah
 * Strategy: ChaseMovement + MeleeHitboxAction (membuka vulnerability window pada fase startup)
 */
public class ShieldBulwark extends Enemy {
    public static final String STATE_BASH = "Bulwark Shield Bash";

    private boolean staggered;

    public ShieldBulwark(float x, float y) {
        super("Shield Bulwark", x, y, 44f, 56f, 180, 50f);
        this.hasFrontShield = true;
        this.xpReward = 5;
        this.scoreType = com.Blasphemeows.score.EnemyScoreType.SPECIAL_REGIONAL;

        ApproachState guard = new ApproachState("Bulwark Guard",
                new ChaseMovement(50f, ChaseMovement.SAME_PLATFORM_TOLERANCE));
        guard.addOption(new MeleeHitboxAction(50f, 40f, 26f, 60f, 50f, 0f, 0.80f, 0.35f, 0.50f, 3.5f, true),
                STATE_BASH);
        stateMachine.start(this, guard);
    }

    @Override
    public void update(float delta, Player player) {
        super.update(delta, player);
        if (staggered && !isStunnedOrFrozen()) {
            staggered = false;
            isVulnerableWindow = false;
        }
    }

    /** Guard pecah/membeku: perisai tidak lagi menahan, jendela serangan terbuka selama stun. */
    @Override
    protected void onInterrupted(float delta) {
        super.onInterrupted(delta);
        staggered = true;
        isVulnerableWindow = true;
    }

    public boolean isInVulnerableWindow() {
        return isVulnerableWindow;
    }

    public boolean isStaggered() {
        return staggered;
    }

    private boolean hasActiveBashHitbox() {
        return STATE_BASH.equals(getStateName()) && currentAttackHitbox != null && !currentAttackHitbox.isFinished();
    }

    /** True saat perisai diturunkan & pedang diangkat (jendela vulnerable 0.8 dtk). */
    public boolean isWindingUp() {
        return hasActiveBashHitbox() && currentAttackHitbox.getCurrentPhase() == Hitbox.Phase.STARTUP;
    }

    /** True saat tebasan/bash sedang berlangsung (0.35 dtk). */
    public boolean isBashing() {
        return hasActiveBashHitbox() && currentAttackHitbox.getCurrentPhase() == Hitbox.Phase.ACTIVE;
    }

    /** True saat pemulihan setelah bash (0.5 dtk). */
    public boolean isRecovering() {
        return hasActiveBashHitbox() && currentAttackHitbox.getCurrentPhase() == Hitbox.Phase.RECOVERY;
    }

    /** 0..1 progres fase WINDUP. */
    public float getWindupProgress() {
        return isWindingUp() ? currentAttackHitbox.getPhaseProgress() : 0f;
    }

    /** 0..1 progres fase BASH. */
    public float getBashProgress() {
        return isBashing() ? currentAttackHitbox.getPhaseProgress() : 0f;
    }

    /** 0..1 progres fase RECOVERY. */
    public float getRecoverProgress() {
        return isRecovering() ? currentAttackHitbox.getPhaseProgress() : 0f;
    }
}
