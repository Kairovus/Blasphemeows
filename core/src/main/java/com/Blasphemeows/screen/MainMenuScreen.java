package com.Blasphemeows.screen;

import com.Blasphemeows.Main;
import com.Blasphemeows.core.SaveData;
import com.Blasphemeows.core.SaveManager;
import com.Blasphemeows.net.ApiClient;
import com.Blasphemeows.net.AuthSession;
import com.Blasphemeows.score.ScoreTracker;
import com.Blasphemeows.systems.AudioManager;
import com.Blasphemeows.ui.AudioSettingsPopup;
import com.Blasphemeows.ui.ControlsPopup;
import com.Blasphemeows.ui.MenuSaveSummary;
import com.Blasphemeows.ui.MenuTheme;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Pools;
import com.badlogic.gdx.utils.Scaling;
import java.util.ArrayList;
import java.util.List;

/**
 * Main Menu featuring a pure black gothic layout:
 * left-justified borderless floating menu items on the left,
 * the Blasphemeows emblem on the right, a green/red connectivity indicator
 * and saved checkpoint/level/progression summary beneath the logo.
 */
public class MainMenuScreen extends BaseMenuScreen {
    private enum ConnectionState {
        CHECKING,
        CONNECTED,
        FAILED
    }

    private final MenuTheme theme;
    private final List<TextButton> menuButtons = new ArrayList<TextButton>();
    private final List<Label> menuMarkers = new ArrayList<Label>();

    private final TextButton continueButton;
    private final TextButton newGameButton;
    private final TextButton leaderboardButton;
    private final TextButton profileButton;
    private final TextButton controlsButton;
    private final TextButton audioButton;
    private final TextButton authActionButton;
    private final TextButton quitButton;
    private final ControlsPopup controlsPopup;
    private final AudioSettingsPopup audioSettingsPopup;

    private final Image connectivityBar;
    private final Label connectivityLabel;
    private final Label checkpointLabel;
    private final Label levelLabel;
    private final Label progressionLabel;

    private final TextButton retrySyncButton;
    private final TextButton submitPendingButton;
    private final Label statusLabel;

    private ConnectionState connectionState = ConnectionState.CHECKING;
    private int selectedIndex = 0;
    private boolean menuReady = false;
    private boolean disposed = false;

    public MainMenuScreen(Main game, String initialStatus) {
        super(game);
        this.theme = game.getMenuTheme();
        backgroundColor.set(MenuTheme.BG_BLACK);
        rootTable.pad(24f, 40f, 24f, 28f);

        TextButton.TextButtonStyle menuStyle = theme.createFloatingMenuButtonStyle();

        continueButton = createFloatingMenuButton("Continue", menuStyle);
        newGameButton = createFloatingMenuButton("New Game", menuStyle);
        leaderboardButton = createFloatingMenuButton("Leaderboard", menuStyle);
        profileButton = createFloatingMenuButton("Account / Profile", menuStyle);
        controlsButton = createFloatingMenuButton("Controls", menuStyle);
        audioButton = createFloatingMenuButton("Audio", menuStyle);
        authActionButton = createFloatingMenuButton("Logout", menuStyle);
        quitButton = createFloatingMenuButton("Quit", menuStyle);

        Table leftMenuTable = new Table();
        leftMenuTable.left().center();
        addMenuRow(leftMenuTable, continueButton, 10f);
        addMenuRow(leftMenuTable, newGameButton, 10f);
        addMenuRow(leftMenuTable, leaderboardButton, 10f);
        addMenuRow(leftMenuTable, profileButton, 10f);
        addMenuRow(leftMenuTable, controlsButton, 10f);
        addMenuRow(leftMenuTable, audioButton, 10f);
        addMenuRow(leftMenuTable, authActionButton, 10f);
        addMenuRow(leftMenuTable, quitButton, 0f);

        Table rightBrandTable = new Table();
        rightBrandTable.center();

        Texture logoTexture = theme.getLogoTexture();
        if (logoTexture != null) {
            Image logoImage = new Image(logoTexture);
            logoImage.setScaling(Scaling.fit);
            rightBrandTable.add(logoImage).width(MenuTheme.LOGO_WIDTH).height(MenuTheme.LOGO_HEIGHT).padBottom(6f).row();
        } else {
            Label fallbackTitle = new Label("BLASPHEMEOWS",
                    theme.createLabelStyle(theme.getMenuItemFont(), MenuTheme.BONE_TEXT));
            fallbackTitle.setAlignment(Align.center);
            rightBrandTable.add(fallbackTitle).padBottom(12f).row();
        }

        Table connectivityContainer = new Table();
        connectivityContainer.setTouchable(Touchable.enabled);
        connectivityBar = new Image(theme.getWhitePixelDrawable());
        connectivityBar.setColor(MenuTheme.CONN_CHECKING);
        connectivityLabel = new Label("Checking Connection...",
                theme.createLabelStyle(theme.getConnectivityFont(), MenuTheme.CONN_CHECKING));
        connectivityLabel.setAlignment(Align.center);

        connectivityContainer.add(connectivityBar)
                .width(MenuTheme.CONNECTIVITY_BAR_WIDTH)
                .height(MenuTheme.CONNECTIVITY_BAR_HEIGHT)
                .padBottom(4f)
                .row();
        connectivityContainer.add(connectivityLabel).center().row();
        connectivityContainer.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                retryConnectivityOrSync();
            }
        });
        rightBrandTable.add(connectivityContainer).padBottom(8f).row();

        checkpointLabel = new Label("Checkpoint: None",
                theme.createLabelStyle(theme.getInfoFont(), MenuTheme.BONE_TEXT));
        checkpointLabel.setAlignment(Align.center);

        levelLabel = new Label("Level: --",
                theme.createLabelStyle(theme.getInfoFont(), MenuTheme.BONE_TEXT));
        levelLabel.setAlignment(Align.center);

        progressionLabel = new Label("Progression: 0% (0/4 Regions)",
                theme.createLabelStyle(theme.getInfoFont(), MenuTheme.BONE_TEXT));
        progressionLabel.setAlignment(Align.center);

        rightBrandTable.add(checkpointLabel).padBottom(2f).row();
        rightBrandTable.add(levelLabel).padBottom(2f).row();
        rightBrandTable.add(progressionLabel).padBottom(6f).row();

        retrySyncButton = new TextButton("Retry Connection / Sync",
                theme.createFloatingSmallButtonStyle(MenuTheme.CONN_RED, MenuTheme.BONE_HOVER));
        retrySyncButton.getLabel().setAlignment(Align.center);

        submitPendingButton = new TextButton("Submit Pending Score",
                theme.createFloatingSmallButtonStyle(MenuTheme.CONN_CHECKING, MenuTheme.BONE_HOVER));
        submitPendingButton.getLabel().setAlignment(Align.center);

        statusLabel = new Label("", theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        statusLabel.setWrap(true);
        statusLabel.setAlignment(Align.center);
        if (initialStatus != null && !initialStatus.isEmpty()) {
            setStatus(statusLabel, initialStatus, MenuTheme.MUTED_TEXT);
        }

        rightBrandTable.add(retrySyncButton).padBottom(2f).row();
        rightBrandTable.add(submitPendingButton).padBottom(3f).row();
        rightBrandTable.add(statusLabel).width(340f).minHeight(16f).row();

        rootTable.add(leftMenuTable).left().center().padRight(20f);
        rootTable.add(rightBrandTable).expand().center();

        wireListeners();

        controlsPopup = new ControlsPopup(theme, stage, new Runnable() {
            @Override
            public void run() {
                controlsPopup.setVisible(false);
                selectFirstEnabledItem();
            }
        });
        controlsPopup.setVisible(false);
        stage.addActor(controlsPopup.getRoot());

        audioSettingsPopup = new AudioSettingsPopup(theme, new Runnable() {
            @Override
            public void run() {
                audioSettingsPopup.setVisible(false);
                selectFirstEnabledItem();
            }
        });
        audioSettingsPopup.setVisible(false);
        stage.addActor(audioSettingsPopup.getRoot());

        SaveManager.getInstance().setSyncStatusListener(new SaveManager.SyncStatusListener() {
            @Override
            public void onSyncStatusChanged(SaveManager.SyncStatus status) {
                if (disposed) {
                    return;
                }
                updateSyncStatusBadge(status);
            }
        });

        refreshMenuState();
        selectFirstEnabledItem();
        menuReady = true;
    }

    private TextButton createFloatingMenuButton(String text, TextButton.TextButtonStyle style) {
        TextButton button = new TextButton(text, style);
        button.align(Align.left);
        button.getLabel().setAlignment(Align.left);
        return button;
    }

    private void addMenuRow(Table parent, final TextButton button, float bottomPad) {
        final int index = menuButtons.size();
        Label marker = new Label("-", theme.createLabelStyle(theme.getMenuItemFont(), MenuTheme.BONE_HOVER));
        marker.setAlignment(Align.left);
        marker.setVisible(false);

        menuButtons.add(button);
        menuMarkers.add(marker);

        button.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (!button.isDisabled()) {
                    setSelectedIndex(index);
                }
            }
        });

        parent.add(marker).width(18f).left().padBottom(bottomPad);
        parent.add(button).left().padBottom(bottomPad).row();
    }

    private void wireListeners() {
        continueButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!continueButton.isDisabled()) {
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                    game.continueGame();
                }
            }
        });

        newGameButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                handleNewGameClicked();
            }
        });

        leaderboardButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                game.showLeaderboardScreen();
            }
        });

        profileButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                showProfileDialog();
            }
        });

        controlsButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                controlsPopup.setVisible(true);
            }
        });

        audioButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                audioSettingsPopup.setVisible(true);
            }
        });

        authActionButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                if (AuthSession.getInstance().isLoggedIn()) {
                    SaveManager.getInstance().setSyncStatusListener(null);
                    AuthSession.getInstance().clear();
                    SaveManager.getInstance().onLogout();
                    game.showLoginScreen("Logged out. Local save progression remains intact.");
                } else {
                    game.showLoginScreen(null);
                }
            }
        });

        quitButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
                Gdx.app.exit();
            }
        });

        submitPendingButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                submitPendingScore();
            }
        });

        retrySyncButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                retryConnectivityOrSync();
            }
        });

        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (controlsPopup != null && controlsPopup.isVisible()) {
                    if (keycode == Input.Keys.ESCAPE) {
                        return controlsPopup.handleEscape();
                    }
                    return false;
                }
                if (audioSettingsPopup != null && audioSettingsPopup.isVisible()) {
                    if (keycode == Input.Keys.ESCAPE) {
                        return audioSettingsPopup.handleEscape();
                    }
                    return true;
                }
                if (hasOpenDialog()) {
                    return false;
                }
                if (keycode == Input.Keys.UP || keycode == Input.Keys.W) {
                    moveSelection(-1);
                    return true;
                }
                if (keycode == Input.Keys.DOWN || keycode == Input.Keys.S) {
                    moveSelection(1);
                    return true;
                }
                if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                    activateSelectedButton();
                    return true;
                }
                return false;
            }
        });
    }

    private boolean hasOpenDialog() {
        for (Actor child : stage.getRoot().getChildren()) {
            if (child instanceof Dialog) {
                return true;
            }
        }
        return false;
    }

    private void selectFirstEnabledItem() {
        for (int i = 0; i < menuButtons.size(); i++) {
            if (!menuButtons.get(i).isDisabled()) {
                setSelectedIndex(i);
                return;
            }
        }
        setSelectedIndex(0);
    }

    private void moveSelection(int delta) {
        if (menuButtons.isEmpty()) {
            return;
        }
        int count = menuButtons.size();
        for (int step = 1; step <= count; step++) {
            int candidate = (selectedIndex + delta * step + count) % count;
            if (!menuButtons.get(candidate).isDisabled()) {
                setSelectedIndex(candidate);
                return;
            }
        }
    }

    private void setSelectedIndex(int index) {
        if (index < 0 || index >= menuButtons.size()) {
            return;
        }
        if (menuReady && index != selectedIndex) {
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_HOVER);
        }
        selectedIndex = index;
        for (int i = 0; i < menuMarkers.size(); i++) {
            boolean active = (i == index) && !menuButtons.get(i).isDisabled();
            menuMarkers.get(i).setVisible(active);
        }
        TextButton target = menuButtons.get(index);
        if (!target.isDisabled() && !hasOpenDialog()
                && (controlsPopup == null || !controlsPopup.isVisible())
                && (audioSettingsPopup == null || !audioSettingsPopup.isVisible())) {
            stage.setKeyboardFocus(target);
        }
    }

    private void activateSelectedButton() {
        if (selectedIndex < 0 || selectedIndex >= menuButtons.size()) {
            return;
        }
        TextButton button = menuButtons.get(selectedIndex);
        if (button.isDisabled()) {
            return;
        }
        ChangeListener.ChangeEvent changeEvent = Pools.obtain(ChangeListener.ChangeEvent.class);
        try {
            button.fire(changeEvent);
        } finally {
            Pools.free(changeEvent);
        }
    }

    public void setStatusMessage(String message, Color color) {
        setStatus(statusLabel, message, color != null ? color : MenuTheme.MUTED_TEXT);
        refreshMenuState();
    }

    public void setConnectionState(boolean connected, String detail) {
        connectionState = connected ? ConnectionState.CONNECTED : ConnectionState.FAILED;
        updateConnectivityDisplay();
        if (!connected && detail != null && !detail.isEmpty() && statusLabel.getText().length() == 0) {
            setStatus(statusLabel, detail, MenuTheme.CONN_RED);
        }
    }

    public void refreshMenuState() {
        AuthSession session = AuthSession.getInstance();
        SaveManager saveManager = SaveManager.getInstance();
        saveManager.refreshActiveLocalSave();

        if (session.isLoggedIn()) {
            authActionButton.setText("Logout");
        } else {
            authActionButton.setText("Sign In");
        }

        boolean hasSave = saveManager.hasSaveFile();
        SaveData save = saveManager.getCurrentSaveData();

        boolean canContinue = hasSave
                || (session.isLoggedIn() && saveManager.getSyncStatus() != SaveManager.SyncStatus.SYNCED);
        continueButton.setDisabled(!canContinue);
        if (continueButton.isDisabled() && selectedIndex == 0) {
            selectFirstEnabledItem();
        }

        checkpointLabel.setText(MenuSaveSummary.formatCheckpoint(hasSave, save));
        levelLabel.setText(MenuSaveSummary.formatLevel(hasSave, save));
        progressionLabel.setText(MenuSaveSummary.formatProgression(hasSave, save));

        long unsubmitted = ScoreTracker.getInstance().getTotalUnsubmittedScore();
        if (unsubmitted > 0L) {
            submitPendingButton.setText("Submit Pending Score (" + unsubmitted + ")");
            submitPendingButton.setVisible(session.isLoggedIn());
            submitPendingButton.setDisabled(ScoreTracker.getInstance().isSubmissionInFlight());
        } else {
            submitPendingButton.setVisible(false);
        }

        updateSyncStatusBadge(saveManager.getSyncStatus());
    }

    private void updateSyncStatusBadge(SaveManager.SyncStatus status) {
        if (AuthSession.getInstance().isLoggedIn()) {
            if (status == SaveManager.SyncStatus.FAILED) {
                connectionState = ConnectionState.FAILED;
            } else if (status == SaveManager.SyncStatus.SYNCED && connectionState == ConnectionState.CHECKING) {
                connectionState = ConnectionState.CONNECTED;
            }
        }
        updateConnectivityDisplay();
    }

    private void updateConnectivityDisplay() {
        AuthSession session = AuthSession.getInstance();
        boolean loggedIn = session.isLoggedIn();
        SaveManager.SyncStatus syncStatus = SaveManager.getInstance().getSyncStatus();

        if (loggedIn && syncStatus == SaveManager.SyncStatus.SYNCING) {
            connectivityBar.setColor(MenuTheme.CONN_CHECKING);
            connectivityLabel.setColor(MenuTheme.CONN_CHECKING);
            connectivityLabel.setText("Syncing - " + session.getUsername());
            retrySyncButton.setVisible(false);
            return;
        }

        switch (connectionState) {
            case CONNECTED:
                connectivityBar.setColor(MenuTheme.CONN_GREEN_BAR);
                connectivityLabel.setColor(MenuTheme.CONN_GREEN);
                connectivityLabel.setText(loggedIn
                        ? "Connected - " + session.getUsername()
                        : "Connected - Guest");
                retrySyncButton.setVisible(loggedIn
                        && (syncStatus == SaveManager.SyncStatus.FAILED
                        || syncStatus == SaveManager.SyncStatus.PENDING));
                retrySyncButton.setDisabled(false);
                break;
            case FAILED:
                connectivityBar.setColor(MenuTheme.CONN_RED_BAR);
                connectivityLabel.setColor(MenuTheme.CONN_RED);
                connectivityLabel.setText(loggedIn
                        ? "Connection Failed"
                        : "Disconnected - Offline");
                retrySyncButton.setVisible(true);
                retrySyncButton.setDisabled(false);
                break;
            case CHECKING:
            default:
                connectivityBar.setColor(MenuTheme.CONN_CHECKING);
                connectivityLabel.setColor(MenuTheme.CONN_CHECKING);
                connectivityLabel.setText("Checking Connection...");
                retrySyncButton.setVisible(false);
                break;
        }
    }

    private void probeConnectivity() {
        if (connectionState != ConnectionState.CONNECTED) {
            connectionState = ConnectionState.CHECKING;
            updateConnectivityDisplay();
        }
        ApiClient.getInstance().checkConnectivity(new ApiClient.ConnectivityCallback() {
            @Override
            public void onResult(boolean connected, String detail) {
                if (disposed) {
                    return;
                }
                connectionState = connected ? ConnectionState.CONNECTED : ConnectionState.FAILED;
                updateConnectivityDisplay();
            }
        });
    }

    private void retryConnectivityOrSync() {
        if (AuthSession.getInstance().isLoggedIn()) {
            SaveManager.SyncStatus status = SaveManager.getInstance().getSyncStatus();
            if (status == SaveManager.SyncStatus.FAILED || status == SaveManager.SyncStatus.PENDING) {
                retryCloudSync();
                return;
            }
        }
        connectionState = ConnectionState.CHECKING;
        updateConnectivityDisplay();
        setStatus(statusLabel, "Checking server connection...", MenuTheme.CONN_CHECKING);
        ApiClient.getInstance().checkConnectivity(new ApiClient.ConnectivityCallback() {
            @Override
            public void onResult(boolean connected, String detail) {
                if (disposed) {
                    return;
                }
                connectionState = connected ? ConnectionState.CONNECTED : ConnectionState.FAILED;
                updateConnectivityDisplay();
                if (connected) {
                    setStatus(statusLabel, "Server connected.", MenuTheme.CONN_GREEN);
                } else {
                    setStatus(statusLabel,
                            detail != null && !detail.isEmpty() ? "Connection failed: " + detail : "Server unreachable.",
                            MenuTheme.CONN_RED);
                }
            }
        });
    }

    private void retryCloudSync() {
        if (!AuthSession.getInstance().isLoggedIn()) {
            return;
        }
        retrySyncButton.setDisabled(true);
        setStatus(statusLabel, "Retrying cloud sync...", MenuTheme.CONN_CHECKING);
        SaveManager.getInstance().synchronizeAfterAuth(new SaveManager.SyncCallback() {
            @Override
            public void onComplete(boolean synced, String message) {
                if (disposed) {
                    return;
                }
                connectionState = synced ? ConnectionState.CONNECTED : ConnectionState.FAILED;
                setStatus(statusLabel, message, synced ? MenuTheme.CONN_GREEN : MenuTheme.CONN_RED);
                refreshMenuState();
            }
        });
    }

    private void handleNewGameClicked() {
        boolean hasExistingSave = SaveManager.getInstance().hasSaveFile()
                || (AuthSession.getInstance().isLoggedIn()
                    && SaveManager.getInstance().getSyncStatus() != SaveManager.SyncStatus.SYNCED);
        if (!hasExistingSave) {
            game.startNewGame();
            return;
        }

        Dialog confirmDialog = new Dialog("Overwrite Existing Save?", skin, "dialog") {
            @Override
            protected void result(Object object) {
                if (Boolean.TRUE.equals(object)) {
                    game.startNewGame();
                }
            }
        };
        confirmDialog.getContentTable().pad(16f);
        Label prompt = new Label("Starting a new game will erase your saved checkpoint and progression.\nProceed?", skin, "white");
        prompt.setAlignment(Align.center);
        confirmDialog.text(prompt);
        confirmDialog.button("Start New Game", Boolean.TRUE);
        confirmDialog.button("Cancel", Boolean.FALSE);
        confirmDialog.show(stage);
    }

    private void showProfileDialog() {
        AuthSession session = AuthSession.getInstance();
        SaveManager saveManager = SaveManager.getInstance();
        saveManager.refreshActiveLocalSave();
        boolean hasSave = saveManager.hasSaveFile();
        SaveData save = saveManager.getCurrentSaveData();

        StringBuilder info = new StringBuilder();
        if (session.isLoggedIn()) {
            info.append("Username: ").append(session.getUsername()).append("\n");
            info.append("Status: Authenticated (JWT active)\n");
            info.append("Cloud: ").append(saveManager.getSyncStatus().name()).append("\n");
        } else {
            info.append("Username: Guest\n");
            info.append("Status: Offline Guest Mode\n");
            String lastAccount = session.getLastConnectedUsername();
            if (lastAccount != null) {
                info.append("Local Save Source: Last account (").append(lastAccount).append(")\n");
            }
        }

        info.append("Unsubmitted Score: ").append(ScoreTracker.getInstance().getTotalUnsubmittedScore()).append("\n");
        if (hasSave && save != null) {
            info.append(MenuSaveSummary.formatLevel(true, save)).append(" - ")
                .append(MenuSaveSummary.formatCheckpoint(true, save)).append("\n")
                .append(MenuSaveSummary.formatProgression(true, save));
        } else {
            info.append("Local Save: None");
        }

        Dialog profileDialog = new Dialog("Account & Profile", skin, "dialog") {
            @Override
            protected void result(Object object) {
                if ("leaderboard".equals(object)) {
                    game.showLeaderboardScreen();
                } else if ("login".equals(object)) {
                    game.showLoginScreen(null);
                }
            }
        };
        profileDialog.getContentTable().pad(16f);
        Label body = new Label(info.toString(), skin, "white");
        body.setAlignment(Align.left);
        profileDialog.text(body);
        if (session.isLoggedIn()) {
            profileDialog.button("My Scores", "leaderboard");
        } else {
            profileDialog.button("Sign In", "login");
        }
        profileDialog.button("Close", "close");
        profileDialog.show(stage);
    }

    private void submitPendingScore() {
        final long scoreToSubmit = ScoreTracker.getInstance().beginSubmission();
        if (scoreToSubmit <= 0L) {
            return;
        }
        submitPendingButton.setDisabled(true);
        setStatus(statusLabel, "Submitting score " + scoreToSubmit + "...", MenuTheme.CONN_CHECKING);
        ApiClient.getInstance().submitScore(scoreToSubmit, new ApiClient.ApiCallback() {
            @Override
            public void onComplete(boolean success, String responseBody, String errorMessage) {
                if (disposed) {
                    return;
                }
                if (success) {
                    ScoreTracker.getInstance().confirmSubmissionSuccess(scoreToSubmit);
                    setStatus(statusLabel, "Submitted score " + scoreToSubmit + " to leaderboard!", MenuTheme.CONN_GREEN);
                } else {
                    ScoreTracker.getInstance().markSubmissionFailed();
                    setStatus(statusLabel, "Score preserved locally (upload failed: " + errorMessage + ")", MenuTheme.CONN_RED);
                }
                refreshMenuState();
            }
        });
    }

    @Override
    public void show() {
        super.show();
        refreshMenuState();
        probeConnectivity();
    }

    @Override
    public void dispose() {
        disposed = true;
        SaveManager.getInstance().setSyncStatusListener(null);
        super.dispose();
    }
}
