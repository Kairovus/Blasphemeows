package com.Blasphemeows.enemy;

import com.Blasphemeows.combat.Hitbox;
import com.Blasphemeows.enemy.ai.ApproachState;
import com.Blasphemeows.enemy.ai.EnemyActionStrategy;
import com.Blasphemeows.enemy.ai.HoverTrackMovement;
import com.Blasphemeows.player.Player;
import com.Blasphemeows.systems.AudioManager;

/**
 * The Forgotten Temple - Special / Air Enemy.
 * Melayang di atas tanah mengikuti pemain, mengunci posisi pemain, lalu menukik dengan dash cepat.
 * Ketinggian dihitung relatif terhadap tanah tempat spawn, bukan nilai absolut.
 *
 * State : Hover -> Dive (Lock-on -> Plunge -> Climb) -> Hover
 * Strategy: HoverTrackMovement + DiveAction
 */
public class DivingHarpy extends Enemy {
    private static final float HOVER_ALTITUDE = 120f;
    private final DiveAction diveAction;

    public DivingHarpy(float x, float y) {
        super("Diving Harpy", x, y, 36f, 36f, 65, 85f);
        this.y = groundY + HOVER_ALTITUDE;
        this.xpReward = 5;
        this.scoreType = com.Blasphemeows.score.EnemyScoreType.SPECIAL_REGIONAL;

        ApproachState hover = new ApproachState("Harpy Hover",
                new HoverTrackMovement(HOVER_ALTITUDE, 40f, 15f, 160f));
        this.diveAction = new DiveAction();
        hover.addOption(diveAction, "Harpy Dive");
        stateMachine.start(this, hover);
    }

    /** Saat di-stun/freeze, harpy jatuh ke tanah. */
    @Override
    protected void onInterrupted(float delta) {
        super.onInterrupted(delta);
        if (y > groundY) {
            y = Math.max(groundY, y - 200f * delta);
        }
    }

    /** True saat Harpy sedang menukik (renderer pakai animasi harpy_dive). */
    public boolean isDiving() {
        return "Harpy Dive".equals(getStateName());
    }

    /** Dipanggil saat Harpy menabrak platform/dinding solid agar segera naik kembali, bukan nyangkut. */
    public void onSolidCollision() {
        if (isDiving() && diveAction.isPlunging()) {
            diveAction.abortPlungeToClimb(this);
        }
    }

    private static class DiveAction implements EnemyActionStrategy {
        private enum Phase { LOCK_ON, PLUNGE, CLIMB }

        private static final float LOCK_TIME = 0.55f;
        private static final float PLUNGE_MAX = 0.6f;
        private static final float PLUNGE_SPEED = 360f;
        private static final float CLIMB_SPEED = 140f;
        private static final float CLIMB_MAX = 1.2f;

        private Phase phase;
        private float timer;
        private float targetX;
        private float targetY;

        boolean isPlunging() {
            return phase == Phase.PLUNGE;
        }

        void abortPlungeToClimb(Enemy self) {
            phase = Phase.CLIMB;
            timer = 0f;
            self.clearAttackHitbox();
        }

        @Override
        public boolean isInRange(Enemy self, Player target) {
            return Math.abs(target.getX() - self.getX()) < 700f;
        }

        @Override
        public float getCooldown() {
            return 2.5f;
        }

        @Override
        public void begin(Enemy self, Player target) {
            phase = Phase.LOCK_ON;
            timer = 0f;
            targetX = target.getX();
            targetY = target.getY();
            self.lockFacing(true);
            self.setTelegraphing(true);
        }

        @Override
        public boolean update(Enemy self, Player target, float delta) {
            timer += delta;
            switch (phase) {
                case LOCK_ON:
                    if (timer >= LOCK_TIME) {
                        phase = Phase.PLUNGE;
                        timer = 0f;
                        self.setTelegraphing(false);
                        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.ENEMY_DASH);
                        self.startAttackHitbox(new Hitbox(self.getX(), self.getY(), self.getWidth(), self.getHeight(),
                                18f, 0.01f, 2f, 0.01f, false), 0f);
                    }
                    return false;

                case PLUNGE: {
                    float dx = targetX - self.getX();
                    float dy = targetY - self.getY();
                    float dist = (float) Math.sqrt(dx * dx + dy * dy);
                    if (dist > 10f && timer < PLUNGE_MAX) {
                        self.moveX(dx / dist * PLUNGE_SPEED * delta);
                        self.setY(self.getY() + dy / dist * PLUNGE_SPEED * delta);
                        Hitbox hb = self.getCurrentAttackHitbox();
                        if (hb != null) {
                            hb.setPosition(self.getX(), self.getY());
                            hb.update(delta);
                            self.resolveAttackHit(target);
                        }
                    } else {
                        phase = Phase.CLIMB;
                        timer = 0f;
                        self.clearAttackHitbox();
                    }
                    return false;
                }

                case CLIMB:
                default: {
                    float baseFloor = self.getGroundY();
                    if (target != null && target.isGrounded()) {
                        baseFloor = Math.max(baseFloor, target.getY());
                    }
                    float hoverY = baseFloor + HOVER_ALTITUDE;
                    if (self.getY() < hoverY) {
                        self.setY(Math.min(hoverY, self.getY() + CLIMB_SPEED * delta));
                        return self.getY() >= hoverY || timer >= CLIMB_MAX;
                    }
                    return true;
                }
            }
        }

        @Override
        public void end(Enemy self) {
            self.lockFacing(false);
            self.setTelegraphing(false);
            self.clearAttackHitbox();
        }
    }
}
