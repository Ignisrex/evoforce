package com.silverignis.ui.battle;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.silverignis.systems.ai.EnemyIntent;

/** A Sekuya exclamation mark. Positive rotation tips the top toward the player. */
final class StrikeWarningVisual {
    private final Texture ink;

    StrikeWarningVisual(Texture ink) { this.ink = ink; }

    void draw(Batch batch, Vector2 feet, float size, float statusBottom, float progress, float alpha) {
        // Keep the entry and exit snappy as anticipation changes. Only the hold stretches.
        float age = progress * EnemyIntent.STRIKE_CAST_TICK;
        float pop = Interpolation.pow2Out.apply(Math.min(1f, age / 1.54f));
        float settle = Interpolation.smooth.apply(MathUtils.clamp((age - 1.54f) / 1.96f, 0f, 1f));
        float fade = Interpolation.smooth.apply(Math.max(0f, 1f - (EnemyIntent.STRIKE_CAST_TICK - age) / 1.54f));
        float scale = .60f + .65f * pop - .25f * settle - .15f * fade;
        float lean = 18f + 20f * pop - 6f * settle;
        float height = size * .32f * scale;
        float width = height * ink.getWidth() / ink.getHeight();
        float x = feet.x - size * (.44f + .06f * pop - .02f * settle);
        // Keep even the rotated overshoot below the status row, regardless of icon count.
        float top = .5f * (height * MathUtils.cosDeg(lean) + width * MathUtils.sinDeg(lean));
        float y = Math.min(feet.y + size * (.75f + .10f * pop - .02f * settle),
            statusBottom - .05f - top);
        batch.setColor(1f, 1f, 1f, alpha * (1f - fade));
        batch.draw(ink, x - width / 2, y - height / 2, width / 2, height / 2,
            width, height, 1f, 1f, lean, 0, 0, ink.getWidth(), ink.getHeight(), false, false);
    }
}
