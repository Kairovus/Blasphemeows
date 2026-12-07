package com.Blasphemeows;

import com.Blasphemeows.core.GameManager;
import com.Blasphemeows.core.SaveManager;
import com.Blasphemeows.net.ApiClient;
import com.Blasphemeows.net.AuthSession;
import com.Blasphemeows.score.ScoreTracker;
import com.Blasphemeows.screen.GameScreen;
import com.Blasphemeows.screen.LeaderboardScreen;
import com.Blasphemeows.screen.LoginScreen;
import com.Blasphemeows.screen.MainMenuScreen;
import com.Blasphemeows.screen.RegisterScreen;
import com.Blasphemeows.systems.AssetManager;
import com.Blasphemeows.systems.AudioManager;
import com.Blasphemeows.ui.MenuTheme;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;

/**
 * Root libGDX Game coordinator managing shared rendering resources,
 * startup session restoration/validation, and screen transitions.
 */
public class Main extends Game {
    private SpriteBatch batch;
    private ShapeRenderer shapeRenderer;
    private BitmapFont font;
    private Skin skin;
    private MenuTheme menuTheme;

    @Override
    public void create() {
        batch = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
        font = new BitmapFont();
        skin = new Skin(Gdx.files.internal("ui/uiskin.json"));
        menuTheme = new MenuTheme(skin);
        AssetManager.getInstance().init();
        AudioManager.getInstance().init();

        boolean hasSavedSession = AuthSession.getInstance().restore();
        if (hasSavedSession) {
            // Restore sync status and per-account score/save state so PENDING survives app restarts.
            SaveManager.getInstance().restoreSyncStatusFromPrefs();
            SaveManager.getInstance().refreshActiveLocalSave();
            ScoreTracker.getInstance().onAccountChanged();
            final MainMenuScreen menu = new MainMenuScreen(this, "Validating saved session...");
            switchScreen(menu);
            ApiClient.getInstance().validateSession(new ApiClient.SessionValidationCallback() {
                @Override
                public void onValidated(boolean valid, boolean networkError, String message) {
                    if (getScreen() != menu) {
                        return;
                    }
                    if (valid) {
                        menu.setConnectionState(true, null);
                        menu.setStatusMessage("Session verified for " + AuthSession.getInstance().getUsername() + ". Syncing cloud save...", Color.SKY);
                        SaveManager.getInstance().synchronizeAfterAuth(new SaveManager.SyncCallback() {
                            @Override
                            public void onComplete(boolean synced, String statusMessage) {
                                if (getScreen() != menu) {
                                    return;
                                }
                                menu.setConnectionState(synced, synced ? null : statusMessage);
                                menu.setStatusMessage("Signed in as " + AuthSession.getInstance().getUsername() + ". " + statusMessage,
                                        synced ? Color.LIME : Color.GOLD);
                            }
                        });
                    } else if (!networkError) {
                        showLoginScreen(message != null ? message : "Session expired. Please sign in again.");
                    } else {
                        menu.setConnectionState(false, message);
                        menu.setStatusMessage("Server unreachable; offline mode active (" + message + ").", Color.GOLD);
                    }
                }
            });
        } else {
            showLoginScreen(null);
        }
    }

    private void switchScreen(Screen nextScreen) {
        Screen previous = getScreen();
        setScreen(nextScreen);
        if (previous != null && previous != nextScreen) {
            previous.dispose();
        }
    }

    public void showLoginScreen(String statusMessage) {
        switchScreen(new LoginScreen(this, statusMessage));
    }

    public void showRegisterScreen() {
        switchScreen(new RegisterScreen(this));
    }

    public void showMainMenuScreen(String statusMessage) {
        switchScreen(new MainMenuScreen(this, statusMessage));
    }

    public void showLeaderboardScreen() {
        switchScreen(new LeaderboardScreen(this));
    }

    /** Opens the gameplay screen; on failure reports the error on the menu instead of silently freezing. */
    private void openGameScreen(boolean continueSave) {
        try {
            switchScreen(new GameScreen(this, continueSave));
        } catch (Throwable t) {
            Gdx.app.error("Main", "Failed to open GameScreen", t);
            t.printStackTrace();
            if (getScreen() instanceof MainMenuScreen) {
                ((MainMenuScreen) getScreen()).setStatusMessage(
                        "Failed to start game: " + t.getClass().getName() + ": " + t.getMessage(), Color.CORAL);
            }
        }
    }

    public void continueGame() {
        if (!AuthSession.getInstance().isLoggedIn()) {
            openGameScreen(true);
            return;
        }

        final MainMenuScreen menu = getScreen() instanceof MainMenuScreen
                ? (MainMenuScreen) getScreen()
                : null;
        if (menu == null) {
            return;
        }

        final SaveManager saveManager = SaveManager.getInstance();
        if (saveManager.hasUnsyncedAccountSave()) {
            saveManager.syncLocalAccountSave();
            if (saveManager.hasSaveFile()) {
                openGameScreen(true);
            } else {
                menu.setStatusMessage("Your pending save deletion will sync when the server is available.", Color.GOLD);
            }
            return;
        }

        menu.setStatusMessage("Loading account save...", Color.GOLD);
        saveManager.markSyncing();
        ApiClient.getInstance().loadGameSave(new ApiClient.ApiCallback() {
            @Override
            public void onComplete(boolean success, String responseBody, String errorMessage) {
                if (getScreen() != menu) {
                    return;
                }

                if (success && responseBody != null && !responseBody.trim().isEmpty()) {
                    if (saveManager.importCloudSave(responseBody)) {
                        openGameScreen(true);
                    } else if (saveManager.hasSaveFile()) {
                        saveManager.markSyncFailed();
                        openGameScreen(true);
                    } else {
                        saveManager.markSyncFailed();
                        menu.setStatusMessage("The account save could not be read.", Color.CORAL);
                    }
                } else if (success) {
                    saveManager.markSynced();
                    menu.setStatusMessage("No account save found. Start a new game to begin.", Color.GOLD);
                } else if (saveManager.hasSaveFile()) {
                    saveManager.markSyncFailed();
                    openGameScreen(true);
                } else {
                    saveManager.markSyncFailed();
                    menu.setStatusMessage("Could not load account save: " + errorMessage, Color.CORAL);
                }
            }
        });
    }

    public void startNewGame() {
        GameManager.getInstance().resetProgress();
        SaveManager.getInstance().clearSave();
        ScoreTracker.getInstance().reset();
        openGameScreen(false);
    }

    public SpriteBatch getBatch() {
        return batch;
    }

    public ShapeRenderer getShapeRenderer() {
        return shapeRenderer;
    }

    public BitmapFont getFont() {
        return font;
    }

    public Skin getSkin() {
        return skin;
    }

    public MenuTheme getMenuTheme() {
        return menuTheme;
    }

    @Override
    public void dispose() {
        Screen current = getScreen();
        setScreen(null);
        if (current != null) {
            current.dispose();
        }
        if (menuTheme != null) {
            menuTheme.dispose();
            menuTheme = null;
        }
        if (skin != null) {
            skin.dispose();
            skin = null;
        }
        if (font != null) {
            font.dispose();
            font = null;
        }
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
        if (batch != null) {
            batch.dispose();
            batch = null;
        }
        AudioManager.getInstance().dispose();
        AssetManager.getInstance().dispose();
    }
}
