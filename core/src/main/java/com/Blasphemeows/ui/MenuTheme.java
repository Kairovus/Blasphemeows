package com.Blasphemeows.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Disposable;

/**
 * Shared visual theme for the Blasphemeows Main Menu and Login Screen.
 * Owns generated Saltblack Combat FreeType fonts, the logo texture,
 * and floating borderless text styles matching the dark gothic aesthetic.
 */
public final class MenuTheme implements Disposable {
    public static final Color BG_BLACK = new Color(0f, 0f, 0f, 1f);
    public static final Color BONE_TEXT = new Color(0.87f, 0.84f, 0.77f, 1f);
    public static final Color BONE_HOVER = new Color(1f, 0.98f, 0.92f, 1f);
    public static final Color BONE_PRESSED = new Color(0.75f, 0.22f, 0.20f, 1f);
    public static final Color BONE_DISABLED = new Color(0.32f, 0.30f, 0.28f, 1f);
    public static final Color MUTED_TEXT = new Color(0.60f, 0.57f, 0.52f, 1f);
    public static final Color CONN_GREEN = new Color(0.24f, 0.82f, 0.36f, 1f);
    public static final Color CONN_GREEN_BAR = new Color(0.20f, 0.68f, 0.30f, 0.95f);
    public static final Color CONN_RED = new Color(0.88f, 0.22f, 0.22f, 1f);
    public static final Color CONN_RED_BAR = new Color(0.76f, 0.16f, 0.16f, 0.95f);
    public static final Color CONN_CHECKING = new Color(0.78f, 0.66f, 0.36f, 1f);

    public static final float LOGO_WIDTH = 520f;
    public static final float LOGO_HEIGHT = 260f;
    public static final float CONNECTIVITY_BAR_WIDTH = 240f;
    public static final float CONNECTIVITY_BAR_HEIGHT = 3f;

    private static final String FONT_PATH = "ui/Saltblackcombat-Regular.ttf";
    private static final String LOGO_PATH = "ui/blasphemeows_logo.jpg";
    private static final String HUD_HEALTHBAR_PATH = "ui/hud_healthbar.png";
    private static final String HUD_VIAL_PATH = "ui/hud_vial.png";
    private static final String HUD_BOSSBAR_PATH = "ui/hud_bossbar.png";
    private static final String HUD_SCORE_PANEL_PATH = "ui/hud_score_panel.png";

    private final BitmapFont menuItemFont;
    private final BitmapFont popupItemFont;
    private final BitmapFont fieldFont;
    private final BitmapFont connectivityFont;
    private final BitmapFont infoFont;
    private final BitmapFont smallFont;
    private final BitmapFont hudNumberFont;
    private final BitmapFont scoreFont;
    private final boolean ownsFonts;

    private final Texture logoTexture;
    private final Texture hudHealthBarTexture;
    private final Texture hudVialTexture;
    private final Texture hudBossBarTexture;
    private final Texture hudScorePanelTexture;
    private final Texture pixelTexture;
    private final TextureRegionDrawable whitePixelDrawable;
    private final Texture popupPanelTexture;
    private final Texture fieldLineTexture;
    private final Texture fieldFocusedLineTexture;
    private final Texture fieldDisabledLineTexture;

    public MenuTheme(Skin fallbackSkin) {
        BitmapFont fallback = fallbackSkin != null ? fallbackSkin.getFont("default") : new BitmapFont();

        FileHandle fontFile = Gdx.files != null ? Gdx.files.internal(FONT_PATH) : null;
        if (fontFile != null && fontFile.exists()) {
            FreeTypeFontGenerator generator = new FreeTypeFontGenerator(fontFile);
            try {
                menuItemFont = generateFont(generator, 33, 0.85f);
                popupItemFont = generateFont(generator, 24, 0.7f);
                fieldFont = generateFont(generator, 20, 0.6f);
                connectivityFont = generateFont(generator, 18, 0.6f);
                infoFont = generateFont(generator, 17, 0.6f);
                smallFont = generateFont(generator, 15, 0.6f);
                hudNumberFont = generateFont(generator, 15, 0.55f);
                scoreFont = generateFont(generator, 28, 0.8f);
            } finally {
                generator.dispose();
            }
            ownsFonts = true;
        } else {
            menuItemFont = fallback;
            popupItemFont = fallback;
            fieldFont = fallback;
            connectivityFont = fallback;
            infoFont = fallback;
            smallFont = fallback;
            hudNumberFont = fallback;
            scoreFont = fallback;
            ownsFonts = false;
        }

        logoTexture = loadLinearTexture(LOGO_PATH);
        hudHealthBarTexture = loadLinearTexture(HUD_HEALTHBAR_PATH);
        hudVialTexture = loadLinearTexture(HUD_VIAL_PATH);
        hudBossBarTexture = loadLinearTexture(HUD_BOSSBAR_PATH);
        hudScorePanelTexture = loadLinearTexture(HUD_SCORE_PANEL_PATH);

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        pixelTexture = new Texture(pixmap);
        pixmap.dispose();
        whitePixelDrawable = new TextureRegionDrawable(new TextureRegion(pixelTexture));

        popupPanelTexture = createPopupPanelTexture();
        fieldLineTexture = createUnderlineTexture(new Color(0.29f, 0.275f, 0.25f, 1f));
        fieldFocusedLineTexture = createUnderlineTexture(BONE_TEXT);
        fieldDisabledLineTexture = createUnderlineTexture(new Color(0.15f, 0.14f, 0.13f, 1f));
    }

    private static Texture loadLinearTexture(String path) {
        FileHandle file = Gdx.files != null ? Gdx.files.internal(path) : null;
        if (file != null && file.exists()) {
            Texture texture = new Texture(file);
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            return texture;
        }
        return null;
    }

    private static BitmapFont generateFont(FreeTypeFontGenerator generator, int size, float borderWidth) {
        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = size;
        parameter.color = Color.WHITE;
        parameter.borderWidth = borderWidth;
        parameter.borderColor = Color.WHITE;
        parameter.borderStraight = false;
        parameter.minFilter = Texture.TextureFilter.Linear;
        parameter.magFilter = Texture.TextureFilter.Linear;
        parameter.spaceX = 2;
        return generator.generateFont(parameter);
    }

    private static Texture createUnderlineTexture(Color lineColor) {
        Pixmap pixmap = new Pixmap(3, 3, Pixmap.Format.RGBA8888);
        pixmap.setColor(0f, 0f, 0f, 0f);
        pixmap.fill();
        pixmap.setColor(lineColor);
        pixmap.drawLine(0, 2, 2, 2);
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    private static Texture createPopupPanelTexture() {
        Pixmap pixmap = new Pixmap(3, 3, Pixmap.Format.RGBA8888);
        Color border = new Color(0.24f, 0.22f, 0.20f, 0.95f);
        Color fill = new Color(0f, 0f, 0f, 0.94f);
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                boolean isEdge = x == 0 || x == 2 || y == 0 || y == 2;
                pixmap.setColor(isEdge ? border : fill);
                pixmap.drawPixel(x, y);
            }
        }
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    public NinePatchDrawable createPopupPanelDrawable() {
        return new NinePatchDrawable(new NinePatch(popupPanelTexture, 1, 1, 1, 1));
    }

    private static NinePatchDrawable createUnderlineDrawable(Texture texture) {
        NinePatchDrawable drawable = new NinePatchDrawable(new NinePatch(texture, 1, 1, 1, 1));
        drawable.setLeftWidth(4f);
        drawable.setRightWidth(4f);
        drawable.setTopHeight(4f);
        drawable.setBottomHeight(6f);
        return drawable;
    }

    public TextButton.TextButtonStyle createFloatingMenuButtonStyle() {
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.font = menuItemFont;
        style.fontColor = BONE_TEXT;
        style.overFontColor = BONE_HOVER;
        style.focusedFontColor = BONE_HOVER;
        style.downFontColor = BONE_PRESSED;
        style.disabledFontColor = BONE_DISABLED;
        style.pressedOffsetX = 2f;
        style.pressedOffsetY = -1f;
        return style;
    }

    public TextButton.TextButtonStyle createFloatingPopupButtonStyle() {
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.font = popupItemFont;
        style.fontColor = BONE_TEXT;
        style.overFontColor = BONE_HOVER;
        style.focusedFontColor = BONE_HOVER;
        style.downFontColor = BONE_PRESSED;
        style.disabledFontColor = BONE_DISABLED;
        style.pressedOffsetX = 2f;
        style.pressedOffsetY = -1f;
        return style;
    }

    public TextButton.TextButtonStyle createFloatingSmallButtonStyle(Color normal, Color over) {
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.font = smallFont;
        style.fontColor = normal;
        style.overFontColor = over;
        style.focusedFontColor = over;
        style.downFontColor = BONE_PRESSED;
        style.disabledFontColor = BONE_DISABLED;
        return style;
    }

    public TextField.TextFieldStyle createMinimalTextFieldStyle() {
        TextField.TextFieldStyle style = new TextField.TextFieldStyle();
        style.font = fieldFont;
        style.fontColor = BONE_TEXT;
        style.focusedFontColor = BONE_HOVER;
        style.disabledFontColor = BONE_DISABLED;
        style.messageFont = smallFont;
        style.messageFontColor = new Color(0.42f, 0.40f, 0.36f, 1f);
        style.background = createUnderlineDrawable(fieldLineTexture);
        style.focusedBackground = createUnderlineDrawable(fieldFocusedLineTexture);
        style.disabledBackground = createUnderlineDrawable(fieldDisabledLineTexture);
        Drawable cursor = whitePixelDrawable.tint(BONE_HOVER);
        cursor.setMinWidth(2f);
        style.cursor = cursor;
        style.selection = whitePixelDrawable.tint(new Color(0.55f, 0.16f, 0.16f, 0.65f));
        return style;
    }

    public Label.LabelStyle createLabelStyle(BitmapFont font, Color color) {
        return new Label.LabelStyle(font, color);
    }

    public BitmapFont getMenuItemFont() {
        return menuItemFont;
    }

    public BitmapFont getPopupItemFont() {
        return popupItemFont;
    }

    public BitmapFont getFieldFont() {
        return fieldFont;
    }

    public BitmapFont getConnectivityFont() {
        return connectivityFont;
    }

    public BitmapFont getInfoFont() {
        return infoFont;
    }

    public BitmapFont getSmallFont() {
        return smallFont;
    }

    public BitmapFont getHudNumberFont() {
        return hudNumberFont;
    }

    public BitmapFont getScoreFont() {
        return scoreFont;
    }

    public Texture getLogoTexture() {
        return logoTexture;
    }

    public Texture getHudHealthBarTexture() {
        return hudHealthBarTexture;
    }

    public Texture getHudVialTexture() {
        return hudVialTexture;
    }

    public Texture getHudBossBarTexture() {
        return hudBossBarTexture;
    }

    public Texture getHudScorePanelTexture() {
        return hudScorePanelTexture;
    }

    public TextureRegionDrawable getWhitePixelDrawable() {
        return whitePixelDrawable;
    }

    @Override
    public void dispose() {
        if (ownsFonts) {
            menuItemFont.dispose();
            popupItemFont.dispose();
            fieldFont.dispose();
            connectivityFont.dispose();
            infoFont.dispose();
            smallFont.dispose();
            hudNumberFont.dispose();
            scoreFont.dispose();
        }
        if (logoTexture != null) {
            logoTexture.dispose();
        }
        if (hudHealthBarTexture != null) {
            hudHealthBarTexture.dispose();
        }
        if (hudVialTexture != null) {
            hudVialTexture.dispose();
        }
        if (hudBossBarTexture != null) {
            hudBossBarTexture.dispose();
        }
        if (hudScorePanelTexture != null) {
            hudScorePanelTexture.dispose();
        }
        pixelTexture.dispose();
        popupPanelTexture.dispose();
        fieldLineTexture.dispose();
        fieldFocusedLineTexture.dispose();
        fieldDisabledLineTexture.dispose();
    }
}
