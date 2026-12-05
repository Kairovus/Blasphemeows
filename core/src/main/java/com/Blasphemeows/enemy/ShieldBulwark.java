package com.Blasphemeows.enemy;

import com.Blasphemeows.player.Player;
import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.ChaseMovement;
import com.Blasphemeows.enemy.ai.MeleeHitboxAction;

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
    private boolean staggered;

    public ShieldBulwark(float x, float y) {
        super("Shield Bulwark", x, y, 44f, 56f, 180, 50f);
        this.hasFrontShield = true;
        this.xpReward = 5;
        this.scoreType = com.Blasphemeows.score.EnemyScoreType.SPECIAL_REGIONAL;

        ApproachState guard = new ApproachState("Bulwark Guard", new ChaseMovement(50f));
        guard.addOption(new MeleeHitboxAction(50f, 40f, 26f, 60f, 50f, 0f, 0.80f, 0.35f, 0.50f, 3.5f, true),
                "Bulwark Shield Bash");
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
}
