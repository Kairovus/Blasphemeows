package com.Blasphemeows.score;

import com.Blasphemeows.enemy.Enemy;
import com.Blasphemeows.net.AuthSession;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Accumulates run score from defeated enemies and tracks unsubmitted/pending scores
 * strictly isolated per authenticated Supabase account (and separately for guest mode).
 * Scores never leak or migrate between guest mode and authenticated accounts.
 */
public final class ScoreTracker {
    private static final ScoreTracker INSTANCE = new ScoreTracker();
    private static final String PREFERENCES_NAME = "com.blasphemeows.score.state";
    private static final String KEY_PENDING_GUEST = "pendingScore.guest";
    private static final String KEY_PENDING_ACCOUNT_PREFIX = "pendingScore.account.";

    private long currentScore = 0L;
    private long pendingScore = 0L;
    private boolean submissionInFlight = false;
    private String loadedKey = null;
    private String submissionKey = null;

    private ScoreTracker() {}

    public static ScoreTracker getInstance() {
        return INSTANCE;
    }

    private String getActivePendingScoreKey() {
        AuthSession session = AuthSession.getInstance();
        String username = session.getUsername();
        if (session.isLoggedIn() && username != null && !username.trim().isEmpty()) {
            return KEY_PENDING_ACCOUNT_PREFIX + username.trim();
        }
        return KEY_PENDING_GUEST;
    }

    private void ensureLoaded() {
        String activeKey = getActivePendingScoreKey();
        if (activeKey.equals(loadedKey)) {
            return;
        }
        loadedKey = activeKey;
        currentScore = 0L;
        submissionInFlight = false;
        submissionKey = null;
        if (Gdx.app != null) {
            Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
            pendingScore = Math.max(0L, prefs.getLong(activeKey, 0L));
        } else {
            pendingScore = 0L;
        }
    }

    /** Resets transient run score and reloads pending score for the currently active account/guest scope. */
    public synchronized void onAccountChanged() {
        loadedKey = null;
        currentScore = 0L;
        pendingScore = 0L;
        submissionInFlight = false;
        submissionKey = null;
        ensureLoaded();
    }

    public synchronized void addKill(Enemy enemy) {
        if (enemy == null) return;
        ensureLoaded();
        currentScore += enemy.getScoreType().getPoints();
    }

    public synchronized long getCurrentScore() {
        ensureLoaded();
        return currentScore;
    }

    public synchronized long getPendingScore() {
        ensureLoaded();
        return pendingScore;
    }

    /** Total unsubmitted score for the active account/guest scope. */
    public synchronized long getTotalUnsubmittedScore() {
        ensureLoaded();
        return currentScore + pendingScore;
    }

    public synchronized boolean isSubmissionInFlight() {
        ensureLoaded();
        return submissionInFlight;
    }

    /**
     * Moves the active run's score into {@code pendingScore} for the active scope at run end
     * without erasing it, preserving offline scores until submitted or explicitly reset.
     */
    public synchronized long finalizeRunScore() {
        ensureLoaded();
        if (currentScore > 0L) {
            pendingScore += currentScore;
            currentScore = 0L;
            persistPending(loadedKey, pendingScore);
        }
        return pendingScore;
    }

    /**
     * Attempts to begin an async submission for the current/pending score.
     * Returns the positive score snapshot to submit, or 0 if nothing is available
     * or a submission is already in flight.
     */
    public synchronized long beginSubmission() {
        ensureLoaded();
        if (submissionInFlight) {
            return 0L;
        }
        long total = finalizeRunScore();
        if (total <= 0L) {
            return 0L;
        }
        submissionInFlight = true;
        submissionKey = loadedKey;
        return total;
    }

    /**
     * Marks a submission of {@code submittedAmount} as succeeded, deducting only from the
     * account scope that initiated the submission.
     */
    public synchronized void confirmSubmissionSuccess(long submittedAmount) {
        String targetKey = submissionKey;
        submissionInFlight = false;
        submissionKey = null;
        long deducted = Math.max(0L, submittedAmount);

        ensureLoaded();
        if (targetKey == null || targetKey.equals(loadedKey)) {
            pendingScore = Math.max(0L, pendingScore - deducted);
            persistPending(loadedKey, pendingScore);
        } else if (Gdx.app != null) {
            Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
            long stored = Math.max(0L, prefs.getLong(targetKey, 0L));
            persistPending(targetKey, Math.max(0L, stored - deducted));
        }
    }

    /**
     * Marks a failed submission without discarding the pending score so it can be retried later.
     */
    public synchronized void markSubmissionFailed() {
        submissionInFlight = false;
        submissionKey = null;
        ensureLoaded();
        persistPending(loadedKey, pendingScore);
    }

    /**
     * Deprecated compatibility helper: delegates to {@link #finalizeRunScore()}.
     */
    public synchronized long takeScoreForSubmit() {
        return finalizeRunScore();
    }

    /** Clears active and pending local scores for the current account/guest scope only. */
    public synchronized void reset() {
        String activeKey = getActivePendingScoreKey();
        loadedKey = activeKey;
        currentScore = 0L;
        pendingScore = 0L;
        submissionInFlight = false;
        submissionKey = null;
        persistPending(activeKey, 0L);
    }

    private void persistPending(String key, long value) {
        if (Gdx.app == null || key == null) {
            return;
        }
        Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
        if (value > 0L) {
            prefs.putLong(key, value);
        } else {
            prefs.remove(key);
        }
        prefs.flush();
    }
}
