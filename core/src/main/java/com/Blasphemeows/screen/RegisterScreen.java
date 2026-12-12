package com.Blasphemeows.screen;

import com.Blasphemeows.Main;
import com.Blasphemeows.core.SaveManager;
import com.Blasphemeows.net.ApiClient;
import com.Blasphemeows.net.AuthSession;
import com.Blasphemeows.systems.AudioManager;
import com.Blasphemeows.ui.MenuTheme;
import com.badlogic.gdx.Input;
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
 * Account registration screen validating inputs against backend constraints
 * (username 3-50 chars, password 6-100 chars, matching confirmation).
 * Styled to match the pure-black gothic Main Menu and Login Screen.
 */
public class RegisterScreen extends BaseMenuScreen {
    private enum ConnectionState {
        CHECKING,
        CONNECTED,
        FAILED
    }

    private final MenuTheme theme;
    private final TextField usernameField;
    private final TextField passwordField;
    private final TextField confirmPasswordField;
    private final TextButton registerButton;
    private final TextButton backButton;
    private final Image connectivityBar;
    private final Label connectivityLabel;
    private final Label statusLabel;

    private ConnectionState connectionState = ConnectionState.CHECKING;
    private boolean disposed = false;

    public RegisterScreen(Main game) {
        super(game);
        this.theme = game.getMenuTheme();
        backgroundColor.set(MenuTheme.BG_BLACK);
        rootTable.pad(24f, 40f, 24f, 28f);

        TextField.TextFieldStyle fieldStyle = theme.createMinimalTextFieldStyle();
        TextButton.TextButtonStyle menuStyle = theme.createFloatingMenuButtonStyle();

        Label headingLabel = new Label("Create Sanctuary Account",
                theme.createLabelStyle(theme.getInfoFont(), MenuTheme.BONE_TEXT));

        Label usernameLabel = new Label("Username", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.MUTED_TEXT));
        usernameField = new TextField("", fieldStyle);
        usernameField.setMessageText("Username (3-50 chars)");

        Label passwordLabel = new Label("Password", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.MUTED_TEXT));
        passwordField = new TextField("", fieldStyle);
        passwordField.setPasswordMode(true);
        passwordField.setPasswordCharacter('*');
        passwordField.setMessageText("Password (6-100 chars)");

        Label confirmPasswordLabel = new Label("Confirm Password",
                theme.createLabelStyle(theme.getInfoFont(), MenuTheme.MUTED_TEXT));
        confirmPasswordField = new TextField("", fieldStyle);
        confirmPasswordField.setPasswordMode(true);
        confirmPasswordField.setPasswordCharacter('*');
        confirmPasswordField.setMessageText("Confirm Password");

        registerButton = createFloatingMenuButton("Register", menuStyle);
        backButton = createFloatingMenuButton("Back to Sign In", menuStyle);

        Table leftFormTable = new Table();
        leftFormTable.left().center();

        leftFormTable.add(headingLabel).colspan(2).left().padBottom(14f).row();

        leftFormTable.add(usernameLabel).colspan(2).left().padBottom(2f).row();
        leftFormTable.add(usernameField).colspan(2).width(280f).height(34f).left().padBottom(10f).row();

        leftFormTable.add(passwordLabel).colspan(2).left().padBottom(2f).row();
        leftFormTable.add(passwordField).colspan(2).width(280f).height(34f).left().padBottom(10f).row();

        leftFormTable.add(confirmPasswordLabel).colspan(2).left().padBottom(2f).row();
        leftFormTable.add(confirmPasswordField).colspan(2).width(280f).height(34f).left().padBottom(20f).row();

        addActionRow(leftFormTable, registerButton, 12f);
        addActionRow(leftFormTable, backButton, 0f);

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
        registerButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                attemptRegister();
            }
        });

        backButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
                game.showLoginScreen(null);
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
                    stage.setKeyboardFocus(confirmPasswordField);
                    return true;
                }
                return false;
            }
        });

        confirmPasswordField.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.ENTER) {
                    attemptRegister();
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
                if (disposed || game.getScreen() != RegisterScreen.this) {
                    return;
                }
                connectionState = connected ? ConnectionState.CONNECTED : ConnectionState.FAILED;
                updateConnectivityDisplay();
            }
        });
    }

    private void attemptRegister() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        String confirm = confirmPasswordField.getText();

        if (username.isEmpty() || username.length() < 3 || username.length() > 50) {
            setStatus(statusLabel, "Username must be 3 to 50 non-blank characters.", MenuTheme.CONN_RED);
            return;
        }
        if (password.trim().isEmpty() || password.length() < 6 || password.length() > 100) {
            setStatus(statusLabel, "Password must be 6 to 100 characters.", MenuTheme.CONN_RED);
            return;
        }
        if (!password.equals(confirm)) {
            setStatus(statusLabel, "Passwords do not match.", MenuTheme.CONN_RED);
            return;
        }

        setBusy(true);
        setStatus(statusLabel, "Creating account...", MenuTheme.CONN_CHECKING);

        ApiClient.getInstance().register(username, password, new ApiClient.ApiCallback() {
            @Override
            public void onComplete(boolean success, String responseBody, String errorMessage) {
                if (disposed || game.getScreen() != RegisterScreen.this) {
                    return;
                }
                if (!success) {
                    setBusy(false);
                    setStatus(statusLabel, errorMessage != null ? errorMessage : "Registration failed.", MenuTheme.CONN_RED);
                    probeConnectivity();
                    return;
                }
                connectionState = ConnectionState.CONNECTED;
                updateConnectivityDisplay();
                passwordField.setText("");
                confirmPasswordField.setText("");
                setStatus(statusLabel, "Syncing cloud save...", MenuTheme.CONN_CHECKING);
                SaveManager.getInstance().synchronizeAfterAuth(new SaveManager.SyncCallback() {
                    @Override
                    public void onComplete(boolean synced, String statusMessage) {
                        if (disposed || game.getScreen() != RegisterScreen.this) {
                            return;
                        }
                        setBusy(false);
                        game.showMainMenuScreen("Account created! Signed in as "
                                + AuthSession.getInstance().getUsername() + ". " + statusMessage);
                    }
                });
            }
        });
    }

    private void setBusy(boolean busy) {
        registerButton.setDisabled(busy);
        backButton.setDisabled(busy);
        usernameField.setDisabled(busy);
        passwordField.setDisabled(busy);
        confirmPasswordField.setDisabled(busy);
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
