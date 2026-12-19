package com.silverignis.ui.cards;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.ui.theme.UiTheme;

/** A single program shared by the battle's active card frames. Borrows the white pixel. */
public final class CardEffectRenderer implements Disposable {
    private final Texture pixel;
    private final ShaderProgram program;

    public CardEffectRenderer(Texture pixel) {
        this.pixel = pixel;
        program = new ShaderProgram(Gdx.files.internal("ui/shaders/rounded_rect.vert"),
            Gdx.files.internal("ui/shaders/card_effect.frag"));
        if (!program.isCompiled()) {
            String log = program.getLog();
            program.dispose();
            throw new IllegalStateException("Card effect shader failed: " + log);
        }
    }

    void draw(Batch batch, CardEffect effect, float width, float height, float age, float alpha) {
        float color = batch.getPackedColor();
        ShaderProgram previous = batch.getShader();
        batch.setShader(program);
        batch.setColor(1f, 1f, 1f, alpha);
        program.setUniformf("u_size", width, height);
        program.setUniformf("u_radius", UiTheme.CORNER_RADIUS);
        program.setUniformf("u_age", age);
        program.setUniformi("u_effect", switch (effect) {
            case OVERHEAT -> 1;
            case OVERCHARGE -> 2;
            case CULTIVATE -> 3;
            case SURGE -> 0;
            case NONE -> throw new IllegalArgumentException("No active card effect");
        });
        batch.draw(pixel, 0f, 0f, width, height);
        batch.setShader(previous);
        batch.setPackedColor(color);
    }

    @Override
    public void dispose() {
        program.dispose();
    }
}
