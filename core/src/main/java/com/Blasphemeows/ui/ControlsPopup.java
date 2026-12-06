package com.Blasphemeows.ui;

import com.Blasphemeows.command.KeyBindings;
import com.Blasphemeows.systems.AudioManager;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import java.util.EnumMap;
import java.util.Map;

/**
 * Reusable gothic keybinding overlay matching MenuTheme styling.
 * Displays all 11 bindable actions in a compact two-column layout so everything
 * fits comfortably at 960x540 without scrolling.
 */
public class ControlsPopup {
    private final MenuTheme theme;
    private final Runnable onClose;
    private final Table overlayRoot;
    private final Map<KeyBindings.Action, TextButton> keyButtons =
            new EnumMap<KeyBindings.Action, TextButton>(KeyBindings.Action.class);
    private KeyBindings.Action capturingAction = null;

    public ControlsPopup(MenuTheme theme, Stage stage, final Runnable onClose) {
        this.theme = theme;
        this.onClose = onClose;

        overlayRoot = new Table();
        overlayRoot.setFillParent(true);
        overlayRoot.setBackground(theme.getWhitePixelDrawable().tint(new Color(0f, 0f, 0f, 0.78f)));

        Table panel = new Table();
        panel.setBackground(theme.createPopupPanelDrawable());
        panel.pad(24f, 34f, 22f, 34f);
        panel.left();

        Label title = new Label("CONTROLS", theme.createLabelStyle(theme.getMenuItemFont(), MenuTheme.BONE_HOVER));
        title.setAlignment(Align.left);

        Label subtitle = new Label("Click an action, then press a key to rebind",
                theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        subtitle.setAlignment(Align.left);

        Image divider = new Image(theme.getWhitePixelDrawable());
        divider.setColor(MenuTheme.CONN_CHECKING);

        Table leftCol = new Table();
        leftCol.top().left();
        Table rightCol = new Table();
        rightCol.top().left();

        KeyBindings.Action[] actions = KeyBindings.Action.values();
        int split = (actions.length + 1) / 2; // 6 on left, 5 on right
        for (int i = 0; i < actions.length; i++) {
            Table targetCol = (i < split) ? leftCol : rightCol;
            addBindingRow(targetCol, actions[i]);
        }

        Table columnsTable = new Table();
        columnsTable.add(leftCol).top().left().padRight(34f);
        columnsTable.add(rightCol).top().left();

        TextButton.TextButtonStyle footerBtnStyle = theme.createFloatingPopupButtonStyle();
        TextButton resetBtn = createLeftButton("Reset Defaults", footerBtnStyle);
        TextButton backBtn = createLeftButton("Back", footerBtnStyle);

        resetBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                capturingAction = null;
                KeyBindings.getInstance().resetDefaults();
                refreshLabels();
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
            }
        });

        backBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                capturingAction = null;
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
                if (onClose != null) {
                    onClose.run();
                }
            }
        });

        Table footerTable = new Table();
        footerTable.left();
        addMarkerButton(footerTable, resetBtn, 28f);
        addMarkerButton(footerTable, backBtn, 0f);

        panel.add(title).left().padBottom(2f).row();
        panel.add(subtitle).left().padBottom(8f).row();
        panel.add(divider).width(600f).height(2f).left().padBottom(14f).row();
        panel.add(columnsTable).left().padBottom(16f).row();
        panel.add(footerTable).left().row();

        overlayRoot.add(panel).center();

        if (stage != null) {
            stage.addListener(new InputListener() {
                @Override
                public boolean keyDown(InputEvent event, int keycode) {
                    if (!overlayRoot.isVisible() || capturingAction == null) {
                        return false;
                    }
                    if (keycode == Input.Keys.ESCAPE) {
                        return false;
                    }
                    if (KeyBindings.getInstance().setKey(capturingAction, keycode)) {
                        capturingAction = null;
                        refreshLabels();
                    }
                    return true;
                }
            });
        }

        refreshLabels();
    }

    private void addBindingRow(Table column, final KeyBindings.Action action) {
        Label actionLabel = new Label(action.getDisplayName(),
                theme.createLabelStyle(theme.getInfoFont(), MenuTheme.BONE_TEXT));
        actionLabel.setAlignment(Align.left);

        TextButton.TextButtonStyle keyStyle = new TextButton.TextButtonStyle();
        keyStyle.font = theme.getInfoFont();
        keyStyle.fontColor = MenuTheme.CONN_CHECKING;
        keyStyle.overFontColor = MenuTheme.BONE_HOVER;
        keyStyle.focusedFontColor = MenuTheme.BONE_HOVER;
        keyStyle.downFontColor = MenuTheme.BONE_PRESSED;

        final TextButton keyBtn = new TextButton(KeyBindings.getInstance().getKeyLabel(action), keyStyle);
        keyBtn.align(Align.right);
        keyBtn.getLabel().setAlignment(Align.right);
        keyBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                capturingAction = action;
                refreshLabels();
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
            }
        });

        keyButtons.put(action, keyBtn);
        column.add(actionLabel).width(175f).left().padRight(14f).padBottom(9f);
        column.add(keyBtn).width(105f).right().padBottom(9f).row();
    }

    private static TextButton createLeftButton(String text, TextButton.TextButtonStyle style) {
        TextButton button = new TextButton(text, style);
        button.align(Align.left);
        button.getLabel().setAlignment(Align.left);
        return button;
    }

    private void addMarkerButton(Table parent, final TextButton button, float rightPad) {
        final Label marker = new Label("-", theme.createLabelStyle(theme.getPopupItemFont(), MenuTheme.BONE_HOVER));
        marker.setAlignment(Align.left);
        marker.setVisible(false);

        button.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                marker.setVisible(true);
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_HOVER);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                marker.setVisible(false);
            }
        });

        parent.add(marker).width(16f).left();
        parent.add(button).left().padRight(rightPad);
    }

    public void refreshLabels() {
        KeyBindings kb = KeyBindings.getInstance();
        for (Map.Entry<KeyBindings.Action, TextButton> entry : keyButtons.entrySet()) {
            KeyBindings.Action action = entry.getKey();
            TextButton btn = entry.getValue();
            if (action == capturingAction) {
                btn.setText("Press key...");
                btn.getStyle().fontColor = MenuTheme.CONN_GREEN;
            } else {
                btn.setText(kb.getKeyLabel(action));
                btn.getStyle().fontColor = MenuTheme.CONN_CHECKING;
            }
        }
    }

    public Table getRoot() {
        return overlayRoot;
    }

    public void setVisible(boolean visible) {
        if (visible) {
            capturingAction = null;
            refreshLabels();
        }
        overlayRoot.setVisible(visible);
    }

    public boolean isVisible() {
        return overlayRoot.isVisible();
    }

    public boolean handleEscape() {
        if (!overlayRoot.isVisible()) {
            return false;
        }
        if (capturingAction != null) {
            capturingAction = null;
            refreshLabels();
            AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
            return true;
        }
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
        if (onClose != null) {
            onClose.run();
        }
        return true;
    }
}
