package com.silverignis.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.github.tommyettinger.textra.Font;
import com.silverignis.assets.GeneratedAssets;
import com.silverignis.ui.components.BezelDrawable;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

public final class RewardCardStyle implements Disposable {

    public final Label.LabelStyle title, body, small;
    /** Markup view of the body font for description text; shares its texture. */
    public final Font bodyMarkup;
    public final Drawable cardBg, cardBgSelected, statBox, glossBg;
    public final Texture pixel;

    private final BitmapFont titleFont, bodyFont, smallFont;
    private final RoundedRectShader shader;

    public RewardCardStyle(GeneratedAssets generated, Viewport viewport){
        pixel = generated.pixel();
        shader = new RoundedRectShader(pixel);

        float worldScale = viewport.getWorldHeight() / viewport.getScreenHeight();
        FreeTypeFontGenerator grotesk = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/SpaceGrotesk-Variable.ttf"));
        FreeTypeFontGenerator mono = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/JetBrainsMono-Bold.ttf"));
        titleFont = UiUtil.genFont(grotesk, 30, worldScale);
        bodyFont  = UiUtil.genFont(mono, 17, worldScale);
        smallFont = UiUtil.genFont(mono, 16, worldScale);
        grotesk.dispose(); mono.dispose();
        bodyMarkup = UiUtil.markupFont(bodyFont);

        title = new Label.LabelStyle(titleFont, UiTheme.TEXT);
        body  = new Label.LabelStyle(bodyFont,  UiTheme.TEXT);
        small = new Label.LabelStyle(smallFont, UiTheme.TEXT_DIM);

        // translucent black instead of the shared PANEL/CARD_HI greys — the arcane backdrop
        // shows through; selection reads as a deeper black (plus the cyan bezel + glow)
        cardBg = new BezelDrawable(shader, new Color(0f, 0f, 0f, 0.45f), UiTheme.OUTLINE_V, UiTheme.BORDER, UiTheme.CORNER_RADIUS);
        cardBgSelected = new BezelDrawable(shader, new Color(0f, 0f, 0f, 0.7f), UiTheme.CYAN_HI, UiTheme.BORDER,
            UiTheme.CORNER_RADIUS, UiTheme.CYAN_45, UiTheme.GLOW_WIDTH);
        statBox = new BezelDrawable(shader, UiTheme.STATBOX, UiTheme.OUTLINE_V, UiTheme.BORDER_THIN, UiTheme.CORNER_RADIUS);
        glossBg = new BezelDrawable(shader, UiTheme.GLOSS, UiTheme.OUTLINE_V, UiTheme.BORDER, UiTheme.CORNER_RADIUS);
    }

    @Override
    public void dispose() {
        shader.dispose();
        titleFont.dispose();
        bodyFont.dispose();
        smallFont.dispose();
    }
}
