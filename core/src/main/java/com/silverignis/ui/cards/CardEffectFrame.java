package com.silverignis.ui.cards;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;

/** Render-time state only. Replacing the underlying skill clears any lingering edge. */
final class CardEffectFrame extends Actor {
    private final CardEffectRenderer renderer;
    private CardEffect effect = CardEffect.NONE;
    private boolean ready;
    private float age;
    private float intensity;

    CardEffectFrame(CardEffectRenderer renderer) {
        this.renderer = renderer;
    }

    void resetFrame() {
        ready = false;
        effect = CardEffect.NONE;
        intensity = 0f;
    }

    void show(CardEffect next) {
        if (next == CardEffect.NONE) {
            ready = false;
        } else if (!ready || effect != next) {
            ready = true;
            effect = next;
            age = 0f;
            intensity = 0.55f;
        }
    }

    @Override
    public void act(float delta) {
        if (effect == CardEffect.NONE) return;
        age += delta;
        if (ready) intensity = Math.min(1f, intensity + delta * 5f);
        else if ((intensity -= delta * 14f) <= 0f) resetFrame();
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (effect != CardEffect.NONE) {
            renderer.draw(batch, effect, getWidth(), getHeight(), age, intensity * parentAlpha);
        }
    }
}
