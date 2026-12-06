package com.Blasphemeows.ui;

import com.Blasphemeows.systems.AudioManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;

/**
 * Reusable gothic audio settings overlay matching MenuTheme and ControlsPopup styling.
 * Allows adjusting Master, Music, and SFX volumes plus Music/SFX mute toggles.
 */
public class AudioSettingsPopup {
    private static final float VOLUME_STEP = 0.10f;

    private final MenuTheme theme;
    private final Runnable onClose;
    private final Table overlayRoot;

    private final Label masterValueLabel;
    private final Label musicValueLabel;
    private final Label sfxValueLabel;
    private final TextButton musicMuteBtn;
    private final TextButton sfxMuteBtn;

    public AudioSettingsPopup(MenuTheme theme, final Runnable onClose) {
        this.theme = theme;
        this.onClose = onClose;

        overlayRoot = new Table();
        overlayRoot.setFillParent(true);
        overlayRoot.setBackground(theme.getWhitePixelDrawable().tint(new Color(0f, 0f, 0f, 0.78f)));

        Table panel = new Table();
        panel.setBackground(theme.createPopupPanelDrawable());
        panel.pad(24f, 34f, 22f, 34f);
        panel.left();

        Label title = new Label("AUDIO", theme.createLabelStyle(theme.getMenuItemFont(), MenuTheme.BONE_HOVER));
        title.setAlignment(Align.left);

        Label subtitle = new Label("Adjust volume levels and mute toggles",
                theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        subtitle.setAlignment(Align.left);

        Image divider = new Image(theme.getWhitePixelDrawable());
        divider.setColor(MenuTheme.CONN_CHECKING);

        Table controlsTable = new Table();
        controlsTable.left();

        masterValueLabel = new Label("100%", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.BONE_HOVER));
        musicValueLabel = new Label("70%", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.BONE_HOVER));
        sfxValueLabel = new Label("85%", theme.createLabelStyle(theme.getInfoFont(), MenuTheme.BONE_HOVER));

        musicMuteBtn = new TextButton("[Mute]", createInlineButtonStyle(MenuTheme.CONN_CHECKING));
        sfxMuteBtn = new TextButton("[Mute]", createInlineButtonStyle(MenuTheme.CONN_CHECKING));

        addVolumeRow(controlsTable, "Master Volume", masterValueLabel, null,
                new Runnable() {
                    @Override
                    public void run() {
                        AudioManager am = AudioManager.getInstance();
                        am.setMasterVolume(roundStep(am.getMasterVolume() - VOLUME_STEP));
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        AudioManager am = AudioManager.getInstance();
                        am.setMasterVolume(roundStep(am.getMasterVolume() + VOLUME_STEP));
                    }
                }, null);

        addVolumeRow(controlsTable, "Music Volume", musicValueLabel, musicMuteBtn,
                new Runnable() {
                    @Override
                    public void run() {
                        AudioManager am = AudioManager.getInstance();
                        am.setMusicVolume(roundStep(am.getMusicVolume() - VOLUME_STEP));
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        AudioManager am = AudioManager.getInstance();
                        am.setMusicVolume(roundStep(am.getMusicVolume() + VOLUME_STEP));
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        AudioManager.getInstance().toggleMusicMute();
                    }
                });

        addVolumeRow(controlsTable, "SFX Volume", sfxValueLabel, sfxMuteBtn,
                new Runnable() {
                    @Override
                    public void run() {
                        AudioManager am = AudioManager.getInstance();
                        am.setSfxVolume(roundStep(am.getSfxVolume() - VOLUME_STEP));
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        AudioManager am = AudioManager.getInstance();
                        am.setSfxVolume(roundStep(am.getSfxVolume() + VOLUME_STEP));
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        AudioManager.getInstance().toggleSfxMute();
                    }
                });

        TextButton.TextButtonStyle footerBtnStyle = theme.createFloatingPopupButtonStyle();
        TextButton resetBtn = createLeftButton("Reset Defaults", footerBtnStyle);
        TextButton backBtn = createLeftButton("Back", footerBtnStyle);

        resetBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                AudioManager.getInstance().resetDefaults();
                refreshLabels();
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
            }
        });

        backBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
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

        Label hint = new Label("ESC - Close", theme.createLabelStyle(theme.getSmallFont(), MenuTheme.MUTED_TEXT));
        hint.setAlignment(Align.left);

        panel.add(title).left().padBottom(2f).row();
        panel.add(subtitle).left().padBottom(8f).row();
        panel.add(divider).width(470f).height(2f).left().padBottom(16f).row();
        panel.add(controlsTable).left().padBottom(18f).row();
        panel.add(footerTable).left().padBottom(10f).row();
        panel.add(hint).left().row();

        overlayRoot.add(panel).center();
        refreshLabels();
    }

    private TextButton.TextButtonStyle createInlineButtonStyle(Color normalColor) {
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.font = theme.getInfoFont();
        style.fontColor = normalColor;
        style.overFontColor = MenuTheme.BONE_HOVER;
        style.focusedFontColor = MenuTheme.BONE_HOVER;
        style.downFontColor = MenuTheme.BONE_PRESSED;
        return style;
    }

    private void addVolumeRow(Table parent, String labelText, Label valueLabel, TextButton muteBtn,
                              final Runnable onDecrease, final Runnable onIncrease, final Runnable onToggleMute) {
        Label nameLabel = new Label(labelText, theme.createLabelStyle(theme.getInfoFont(), MenuTheme.BONE_TEXT));
        nameLabel.setAlignment(Align.left);

        TextButton minusBtn = new TextButton("[-]", createInlineButtonStyle(MenuTheme.CONN_CHECKING));
        TextButton plusBtn = new TextButton("[+]", createInlineButtonStyle(MenuTheme.CONN_CHECKING));

        minusBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onDecrease.run();
                refreshLabels();
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
            }
        });

        plusBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onIncrease.run();
                refreshLabels();
                AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
            }
        });

        valueLabel.setAlignment(Align.center);

        parent.add(nameLabel).width(165f).left().padRight(14f).padBottom(12f);
        parent.add(minusBtn).width(40f).center().padBottom(12f);
        parent.add(valueLabel).width(64f).center().padBottom(12f);
        parent.add(plusBtn).width(40f).center().padRight(16f).padBottom(12f);

        if (muteBtn != null && onToggleMute != null) {
            muteBtn.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    onToggleMute.run();
                    refreshLabels();
                    AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_CLICK);
                }
            });
            parent.add(muteBtn).width(95f).right().padBottom(12f).row();
        } else {
            parent.add().width(95f).padBottom(12f).row();
        }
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
        AudioManager am = AudioManager.getInstance();
        masterValueLabel.setText(Math.round(am.getMasterVolume() * 100f) + "%");
        musicValueLabel.setText(Math.round(am.getMusicVolume() * 100f) + "%");
        sfxValueLabel.setText(Math.round(am.getSfxVolume() * 100f) + "%");

        boolean musicMuted = am.isMusicMuted();
        musicMuteBtn.setText(musicMuted ? "[Muted]" : "[Mute]");
        musicMuteBtn.getStyle().fontColor = musicMuted ? MenuTheme.CONN_RED : MenuTheme.CONN_GREEN;

        boolean sfxMuted = am.isSfxMuted();
        sfxMuteBtn.setText(sfxMuted ? "[Muted]" : "[Mute]");
        sfxMuteBtn.getStyle().fontColor = sfxMuted ? MenuTheme.CONN_RED : MenuTheme.CONN_GREEN;
    }

    private static float roundStep(float value) {
        float clamped = Math.max(0f, Math.min(1f, value));
        return Math.round(clamped * 10f) / 10f;
    }

    public Table getRoot() {
        return overlayRoot;
    }

    public void setVisible(boolean visible) {
        if (visible) {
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
        AudioManager.getInstance().playSfx(AudioManager.SoundEffect.UI_BACK);
        if (onClose != null) {
            onClose.run();
        }
        return true;
    }
}
