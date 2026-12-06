package com.Blasphemeows.net;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Manages JWT authentication and guest state in memory and libGDX Preferences.
 * Persists only the JWT token and username (never passwords), kept separate from game saves.
 */
public final class AuthSession {
    private static final AuthSession INSTANCE = new AuthSession();
    private static final String PREFERENCES_NAME = "com.blasphemeows.auth.session";
    private static final String KEY_TOKEN = "jwtToken";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_LAST_CONNECTED_USERNAME = "lastConnectedUsername";

    private String token;
    private String username;
    private String lastConnectedUsername;
    private boolean guestMode = false;

    private AuthSession() {}

    public static AuthSession getInstance() {
        return INSTANCE;
    }

    /** Restores any previously persisted JWT token and username from Preferences on startup. */
    public synchronized boolean restore() {
        if (Gdx.app == null) {
            return false;
        }
        Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
        String savedLastUser = prefs.getString(KEY_LAST_CONNECTED_USERNAME, null);
        this.lastConnectedUsername = (savedLastUser != null && !savedLastUser.trim().isEmpty())
                ? savedLastUser.trim()
                : null;

        String savedToken = prefs.getString(KEY_TOKEN, null);
        String savedUsername = prefs.getString(KEY_USERNAME, null);
        if (savedToken != null && !savedToken.trim().isEmpty()
                && savedUsername != null && !savedUsername.trim().isEmpty()) {
            this.token = savedToken.trim();
            this.username = savedUsername.trim();
            this.lastConnectedUsername = this.username;
            this.guestMode = false;
            return true;
        }
        this.token = null;
        this.username = null;
        return false;
    }

    /** Stores an authenticated JWT session in memory and persists it to Preferences. */
    public synchronized void set(String token, String username) {
        this.token = token;
        this.username = username != null ? username.trim() : null;
        if (this.username != null && !this.username.isEmpty()) {
            this.lastConnectedUsername = this.username;
        }
        this.guestMode = false;
        persist();
    }

    /** Activates offline/guest play without altering local game saves or last-connected account history. */
    public synchronized void enterGuestMode() {
        this.token = null;
        this.username = null;
        this.guestMode = true;
        clearPersisted();
    }

    /** Clears both in-memory and persisted active auth session (retains lastConnectedUsername for local fallback). */
    public synchronized void clear() {
        this.token = null;
        this.username = null;
        this.guestMode = false;
        clearPersisted();
    }

    /** Clears even the last-connected account pointer (primarily for test isolation). */
    public synchronized void clearAllHistory() {
        this.token = null;
        this.username = null;
        this.lastConnectedUsername = null;
        this.guestMode = false;
        if (Gdx.app != null) {
            Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
            prefs.remove(KEY_TOKEN);
            prefs.remove(KEY_USERNAME);
            prefs.remove(KEY_LAST_CONNECTED_USERNAME);
            prefs.flush();
        }
    }

    public synchronized boolean isLoggedIn() {
        return token != null && !token.isEmpty();
    }

    public synchronized boolean isGuest() {
        return !isLoggedIn() && guestMode;
    }

    public synchronized String getToken() {
        return token;
    }

    public synchronized String getUsername() {
        return username;
    }

    /** Returns the username of the most recently authenticated Supabase account on this device, or null if none. */
    public synchronized String getLastConnectedUsername() {
        if ((lastConnectedUsername == null || lastConnectedUsername.isEmpty()) && Gdx.app != null) {
            String saved = Gdx.app.getPreferences(PREFERENCES_NAME).getString(KEY_LAST_CONNECTED_USERNAME, null);
            if (saved != null && !saved.trim().isEmpty()) {
                lastConnectedUsername = saved.trim();
            }
        }
        return lastConnectedUsername;
    }

    public synchronized String getDisplayIdentity() {
        if (isLoggedIn()) {
            return username;
        }
        return "Guest";
    }

    private void persist() {
        if (Gdx.app == null) {
            return;
        }
        Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
        if (token != null && !token.isEmpty()) {
            prefs.putString(KEY_TOKEN, token);
            prefs.putString(KEY_USERNAME, username != null ? username : "");
            if (lastConnectedUsername != null && !lastConnectedUsername.isEmpty()) {
                prefs.putString(KEY_LAST_CONNECTED_USERNAME, lastConnectedUsername);
            }
        } else {
            prefs.remove(KEY_TOKEN);
            prefs.remove(KEY_USERNAME);
        }
        prefs.flush();
    }

    private void clearPersisted() {
        if (Gdx.app == null) {
            return;
        }
        Preferences prefs = Gdx.app.getPreferences(PREFERENCES_NAME);
        prefs.remove(KEY_TOKEN);
        prefs.remove(KEY_USERNAME);
        prefs.flush();
    }
}
