package com.silverignis.ui.settings;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;

public final class SettingsStyle implements Disposable {
    static final Color INK = Color.valueOf("09121f");
    static final Color PANEL = Color.valueOf("132338");
    static final Color EDGE = Color.valueOf("987e52");
    static final Color GOLD = Color.valueOf("ffda92");
    static final Color TEXT = Color.valueOf("edf5ff");
    static final Color MUTED = Color.valueOf("adc1d3");
    static final Color LINE = Color.valueOf("354960");
    static final Color SELECT = Color.valueOf("194456");
    static final Color TEAL = Color.valueOf("56ead8");
    static final int ROW_HEIGHT = 96;

    private final TextureRegion pixel;
    final BitmapFont title = font("ChangaOne-Italic", 56);
    final BitmapFont body = font("SpaceGrotesk-Variable", 31);
    final BitmapFont small = font("JetBrainsMono-Bold", 23);

    public SettingsStyle(Texture pixel) {
        this.pixel = new TextureRegion(pixel);
    }

    private static BitmapFont font(String name, int size) {
        var generator = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/" + name + ".ttf"));
        var params = new FreeTypeFontGenerator.FreeTypeFontParameter();
        params.size = size;
        params.minFilter = params.magFilter = Texture.TextureFilter.Linear;
        BitmapFont font = generator.generateFont(params);
        generator.dispose();
        return font;
    }

    void box(Batch batch, Color color, float x, float y, float w, float h) {
        batch.setColor(color);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    void diamond(Batch batch, Color color, float x, float y, float r) {
        batch.setColor(color);
        batch.draw(pixel, x - r, y - r, r, r, 2*r, 2*r, 1, 1, 45);
        batch.setColor(Color.WHITE);
    }

    void text(Batch batch, BitmapFont font, Color color, String label, float x, float y, float width) {
        font.setColor(color);
        font.draw(batch, label, x, y + font.getCapHeight()/2, width,
            width == 0 ? Align.left : Align.center, false);
    }

    @Override public void dispose() {
        title.dispose();
        body.dispose();
        small.dispose();
    }
}
