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
    static final Color PANEL = Color.valueOf("0a2142");
    static final Color EDGE = Color.valueOf("508bbb");
    static final Color ACCENT = Color.valueOf("94efff");
    static final Color TEXT = Color.valueOf("edf5ff");
    static final Color MUTED = Color.valueOf("adc1d3");
    static final Color LINE = Color.valueOf("234674");
    static final Color TEAL = Color.valueOf("66efff");
    static final int ROW_HEIGHT = 96;

    enum Icon { SOUND, PULSE, SWORDS, POINTER, MONITOR, AA, LEFT, RIGHT, FOCUS, LEVELS }

    private final Texture background = texture("blue");
    private final Texture controls = texture("controls");
    private final TextureRegion pixel;
    private final TextureRegion ribbon = new TextureRegion(controls, 0, 0, 1320, 96);
    private final TextureRegion activeTab = new TextureRegion(controls, 260, 100, 260, 72);
    private final TextureRegion idleTab = new TextureRegion(controls, 0, 100, 260, 72);
    private final TextureRegion key = new TextureRegion(controls, 0, 240, 80, 42);
    final TextureRegion glow = new TextureRegion(controls, 120, 240, 32, 32);
    final TextureRegion handle = new TextureRegion(controls, 90, 240, 16, 32);
    private final TextureRegion[] icons = new TextureRegion[Icon.values().length];
    final BitmapFont caption = font("SpaceGrotesk-Variable", 25);
    final BitmapFont title = font("SpaceGrotesk-Variable", 56);
    final BitmapFont body = font("SpaceGrotesk-Variable", 31);
    final BitmapFont small = font("JetBrainsMono-Medium", 21);

    public SettingsStyle(Texture pixel) {
        this.pixel = new TextureRegion(pixel);
        for (int i = 0; i < icons.length; i++) icons[i] = new TextureRegion(controls, i * 48, 180, 48, 48);
    }

    private static Texture texture(String name) {
        Texture texture = new Texture(Gdx.files.internal("ui/settings/" + name + ".png"));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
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

    void backdrop(Batch batch) {
        batch.draw(background, 0, 0, 1600, 900);
        box(batch, EDGE, 0, 144, 1600, 1);
        box(batch, EDGE, 45, 755, 1510, 2);
    }

    void icon(Batch batch, Icon icon, Color tint, float x, float y, float size) {
        batch.setColor(tint);
        batch.draw(icons[icon.ordinal()], x - size/2, y - size/2, size, size);
        batch.setColor(Color.WHITE);
    }

    void highlight(Batch batch, float x, float y, float width, float height, float opacity) {
        batch.setColor(1, 1, 1, opacity);
        batch.draw(ribbon, x, y - height/2, width, height);
        batch.setColor(Color.WHITE);
    }

    void tab(Batch batch, int x, SettingsTab tab, boolean active) {
        batch.draw(active ? activeTab : idleTab, x, 755);
        Color color = active ? TEXT : MUTED;
        icon(batch, tab.icon(), color, x + 66, 783, 37);
        text(batch, body, color, tab.title(), x + 95, 783, 0);
    }

    void key(Batch batch, String label, int x, int y, int width, Color color) {
        batch.setColor(color);
        batch.draw(key, x, y - 18, width, 36);
        batch.setColor(Color.WHITE);
        text(batch, small, color, label, x, y, width);
    }

    void text(Batch batch, BitmapFont font, Color color, String label, float x, float y, float width) {
        font.setColor(color);
        font.draw(batch, label, x, y + font.getCapHeight()/2, width,
            width == 0 ? Align.left : Align.center, false);
    }

    @Override public void dispose() {
        background.dispose();
        controls.dispose();
        caption.dispose();
        title.dispose();
        body.dispose();
        small.dispose();
    }
}
