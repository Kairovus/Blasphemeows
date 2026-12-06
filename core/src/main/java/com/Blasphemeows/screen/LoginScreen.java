package com.Blasphemeows.screen;

import com.Blasphemeows.Main;
import com.Blasphemeows.core.SaveManager;
import com.Blasphemeows.net.ApiClient;
import com.Blasphemeows.net.AuthSession;
import com.Blasphemeows.score.ScoreTracker;
import com.Blasphemeows.systems.AudioManager;
import com.Blasphemeows.ui.MenuTheme;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;

/**
 * Login screen supporting username/password authentication, registration navigation,
 * and offline guest play. Styled to match the pure-black gothic Main Menu.
 *
 * <p>After a successful login the screen:
 * <ol>
 *   <li>Fetches the account's cloud save (GET /api/game-save).</li>
 *   <li>If a cloud save exists, imports it into the account-specific local slot.</li>
 *   <li>If no cloud save exists but the player has a local guest save, migrates it
 *       (uploads it as the new cloud save for the account).</li>
 *   <li>Navigates to the main menu only after the synchronization decision is made.</li>
 * </ol>
 */
public class LoginScreen extends BaseMenuScreen {
    private enum ConnectionState {
        CHECKING,
        CONNECTED,
        FAILED
    }

    private final MenuTheme theme;
    private final TextField usernameField;
    private final TextField passwordField;
    private final TextButton loginButton;
    private final TextButton registerButton;
    private final TextButton guestButton;
    private final Image connectivityBar;
    private final Label connectivityLabel;
    private final Label statusLabel;

    private ConnectionState connectionState = ConnectionState.CHECKING;
    private boolean disposed = false;

    public LoginScreen(Main game, String initialStatus) {
        super(game);
        this.theme = game.getMenuTheme();
        backgroundColor.set(MenuTheme.BG_BLACK);
        rootTable.pad(24f, 40f, 24f, 28f);

        TextField.TextFieldStyle fieldStyle = theme.createMinimalTextFieldStyle();
        TextButton.TextButtonStyle menuStyle = theme.createFloatingMenuButtonStyle();

        Label usernameLabel = new Label("Username", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.MUTED_TEXT));
        usernameField = new TextField("", fieldStyle);
        usernameField.setMessageText("Username (3-50 chars)");

        Label passwordLabel = new Label("Password", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.MUTED_TEXT));
        passwordField = new TextField("", fieldStyle);
        passwordField.setPasswordMode(true);
        passwordField.setPasswordCharacter('*');
        passwordField.setMessageText("Password (min 6 chars)");

        loginButton = createFloatingMenuButton("Sign In", menuStyle);
        registerButton = createFloatingMenuButton("Create Account", menuStyle);
        guestButton = createFloatingMenuButton("Continue as Guest", menuStyle);

        Table leftFormTable = new Table();
        leftFormTable.left().center();

        leftFormTable.add(usernameLabel).colspan(2).left().padBottom(2f).row();
        leftFormTable.add(usernameField).colspan(2).width(280f).height(34f).left().padBottom(12f).row();

        leftFormTable.add(passwordLabel).colspan(2).left().padBottom(2f).row();
        leftFormTable.add(passwordField).colspan(2).width(280f).height(34f).left().padBottom(22f).row();

        addActionRow(leftFormTable, loginButton, 12f);
        addActionRow(leftFormTable, registerButton, 12f);
        addActionRow(leftFormTable, guestButton, 0f);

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
                probeConnectivity();
            }
        });
        rightBrandTable.add(connectivityContainer).padBottom(8f).row();

        Label serverLabel = new Label("Server: " + ApiClient.getInstance().getBaseUrl(),
                theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        serverLabel.setAlignment(Align.center);

        statusLabel = new Label("", theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        statusLabel.setWrap(true);
        statusLabel.setAlignment(Align.center);
        if (initialStatus != null && !initialStatus.isEmpty()) {
            setStatus(statusLabel, initialStatus, MenuTheme.CONN_CHECKING);
        }

        rightBrandTable.add(serverLabel).padBottom(4f).row();
        rightBrandTable.add(statusLabel).width(340f).minHeight(16f).row();

        rootTable.add(leftFormTable).left().center().padRight(20f);
        rootTable.add(rightBrandTable).expand().center();

        wireListeners();
        updateConnectivityDisplay();
    }

    private TextButton createFloatingMenuButton(String text, TextButton.TextButtonStyle style) {
        TextButton button = new TextButton(text, style);
        button.align(Align.left);
        button.getLabel().setAlignment(Align.left);
        return button;
    }

    private void addActionRow(Table parent, final TextButton button, float bottomPad) {
        final Label marker = new Label("-", theme.createLabelStyle(theme.getMenuItemFont(), MenuTheme.BONE_HOVER));
        marker.setAlignment(Align.left);
        marker.setVisible(false);

        button.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (!button.isDisabled()) {
                    marker.setVisible(true);
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_HOVER);
                }
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                marker.setVisible(false);
            }
        });

        parent.add(marker).width(18f).left().padBottom(bottomPad);
        parent.add(button).left().padBottom(bottomPad).row();
    }

    private void wireListeners() {
        loginButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                attemptLogin();
            }
        });

        registerButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                game.showRegisterScreen();
            }
        });

        guestButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                AuthSession.getInstance().enterGuestMode();
                SaveManager.getInstance().refreshActiveLocalSave();
                ScoreTracker.getInstance().onAccountChanged();
                String lastAccount = AuthSession.getInstance().getLastConnectedUsername();
                String msg = (lastAccount != null && SaveManager.getInstance().hasSaveFile())
                        ? "Playing in Guest Mode (local save loaded from " + lastAccount + "; online scores disabled)."
                        : "Playing in Guest Mode (local progression saved; online scores disabled).";
                game.showMainMenuScreen(msg);
            }
        });

        usernameField.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.ENTER) {
                    stage.setKeyboardFocus(passwordField);
                    return true;
                }
                return false;
            }
        });

        passwordField.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.ENTER) {
                    attemptLogin();
                    return true;
                }
                return false;
            }
        });
    }

    private void updateConnectivityDisplay() {
        switch (connectionState) {
            case CONNECTED:
                connectivityBar.setColor(MenuTheme.CONN_GREEN_BAR);
                connectivityLabel.setColor(MenuTheme.CONN_GREEN);
                connectivityLabel.setText("Connected");
                break;
            case FAILED:
                connectivityBar.setColor(MenuTheme.CONN_RED_BAR);
                connectivityLabel.setColor(MenuTheme.CONN_RED);
                connectivityLabel.setText("Disconnected - Offline");
                break;
            case CHECKING:
            default:
                connectivityBar.setColor(MenuTheme.CONN_CHECKING);
                connectivityLabel.setColor(MenuTheme.CONN_CHECKING);
                connectivityLabel.setText("Checking Connection...");
                break;
        }
    }

    private void probeConnectivity() {
        connectionState = ConnectionState.CHECKING;
        updateConnectivityDisplay();
        ApiClient.getInstance().checkConnectivity(new ApiClient.ConnectivityCallback() {
            @Override
            public void onResult(boolean connected, String detail) {
                if (disposed || game.getScreen() != LoginScreen.this) {
                    return;
                }
                connectionState = connected ? ConnectionState.CONNECTED : ConnectionState.FAILED;
                updateConnectivityDisplay();
            }
        });
    }

    private void attemptLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.length() < 3 || username.length() > 50) {
            setStatus(statusLabel, "Username must be between 3 and 50 characters.", MenuTheme.CONN_RED);
            return;
        }
        if (password.length() < 6 || password.length() > 100) {
            setStatus(statusLabel, "Password must be at least 6 characters.", MenuTheme.CONN_RED);
            return;
        }

        setBusy(true);
        setStatus(statusLabel, "Signing in...", MenuTheme.CONN_CHECKING);

        ApiClient.getInstance().login(username, password, new ApiClient.ApiCallback() {
            @Override
            public void onComplete(boolean success, String responseBody, String errorMessage) {
                if (disposed || game.getScreen() != LoginScreen.this) {
                    return;
                }
                if (!success) {
                    setBusy(false);
                    setStatus(statusLabel, errorMessage != null ? errorMessage : "Sign in failed.", MenuTheme.CONN_RED);
                    probeConnectivity();
                    return;
                }
                connectionState = ConnectionState.CONNECTED;
                updateConnectivityDisplay();
                passwordField.setText("");
                // Auth is set; now synchronise cloud save before navigating away.
                synchroniseAfterLogin();
            }
        });
    }

    /**
     * Fetches the cloud save immediately after successful login and decides:
     * <ul>
     *   <li>Cloud save found -> import it, go to main menu.</li>
     *   <li>No cloud save + guest save exists -> migrate guest save, go to main menu.</li>
     *   <li>No cloud save, no guest save -> go to main menu (new account).</li>
     *   <li>Network error -> go to main menu in offline mode (existing local save intact).</li>
     * </ul>
     */
    private void synchroniseAfterLogin() {
        setStatus(statusLabel, "Syncing cloud save...", MenuTheme.CONN_CHECKING);
        SaveManager.getInstance().synchronizeAfterAuth(new SaveManager.SyncCallback() {
            @Override
            public void onComplete(boolean synced, String statusMessage) {
                if (disposed || game.getScreen() != LoginScreen.this) {
                    return;
                }
                setBusy(false);
                String accountName = AuthSession.getInstance().getUsername();
                game.showMainMenuScreen("Signed in as " + accountName + ". " + statusMessage);
            }
        });
    }

    private void setBusy(boolean busy) {
        loginButton.setDisabled(busy);
        registerButton.setDisabled(busy);
        guestButton.setDisabled(busy);
        usernameField.setDisabled(busy);
        passwordField.setDisabled(busy);
    }

    @Override
    public void show() {
        super.show();
        stage.setKeyboardFocus(usernameField);
        probeConnectivity();
    }

    @Override
    public void dispose() {
        disposed = true;
        super.dispose();
    }
}
