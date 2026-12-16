package com.silverignis.ui.staging;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.skills.Skill;
import com.silverignis.systems.staging.StagingRules.Preview;

/** Owns only the frame shader. The overlay lends the pixel and the skill library owns icons. */
public final class CardArtwork implements Disposable {
    private final Texture pixel;
    private final ShaderProgram shader;
    private float time;

    public CardArtwork(Texture pixel) {
        this.pixel = pixel;
        shader = new ShaderProgram(Gdx.files.internal("ui/shaders/rounded_rect.vert"),
            Gdx.files.internal("ui/shaders/staging_card.frag"));
        if (!shader.isCompiled()) throw new IllegalStateException(shader.getLog());
    }

    public void advance(float delta) { time += delta; }

    void addTo(Group face, Skill skill, Preview price, float radius) {
        Color tint = StagingCard.elementColor(skill.getElement());
        boolean frost = price != null && price.chillUsed() > 0;
        boolean debt = price != null && StagingCost.of(price) == StagingCost.BORROW;
        Actor art = new Actor() {
            @Override
            public void draw(Batch batch, float alpha) {
                ShaderProgram previous = batch.getShader();
                batch.setShader(shader);
                shader.setUniformf("u_tint", tint.r, tint.g, tint.b);
                shader.setUniformf("u_corner", radius / getWidth(), frost ? 1f : 0f, debt ? 1f : 0f);
                shader.setUniformf("u_time", time);
                batch.setColor(1, 1, 1, alpha);
                batch.draw(pixel, 0, 0, getWidth(), getHeight());
                batch.setShader(previous);
            }
        };
        art.setSize(HandLayout.WIDTH, HandLayout.HEIGHT);
        face.addActor(art);
        if (skill.getIcon() != null) {
            Image icon = new Image(skill.getIcon());
            icon.setScaling(Scaling.fit);
            float size = HandLayout.WIDTH * 0.64f;
            icon.setBounds((HandLayout.WIDTH - size) / 2, HandLayout.HEIGHT * 0.65f - size / 2, size, size);
            face.addActor(icon);
        }
    }

    @Override
    public void dispose() {
        shader.dispose();
    }
}
