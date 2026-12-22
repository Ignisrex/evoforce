package com.silverignis.skills.visuals.strike;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.silverignis.render.SkillShaders.ClawPoint;

import java.util.List;

/** Optional fire behind the cutting edges. Roots follow the mesh, tips bend in the apparent wind. */
final class ClawFlames {
    private ClawFlames() {}

    static void draw(SpriteBatch batch, List<ClawPoint> path, TextureRegion[][] clips,
                     float x, float y, float span, float scale, float sweep, float elapsed) {
        float saved = batch.getPackedColor();
        float dir = Math.signum(span);
        for (ClawPoint point : path) {
            // Stagger the roots across blades so they don't form rows.
            float position = point.u() * 16f + point.lane() * .4f;
            int sample = MathUtils.ceil(position);
            if (sample >= position + point.du() * 16f || point.u() < .06f || point.u() > .94f) continue;
            float age = sweep - point.u();
            if (age <= 0f || age >= 1.22f) continue;

            float seed = sample * 2.39f + point.lane() * 4.7f;
            float gust = MathUtils.sin(seed + elapsed * 21f);
            float envelope = Math.min(1f, age * 12f) * MathUtils.clamp((1.22f - age) * 2.4f, 0f, 1f);
            float strength = .52f + .48f * MathUtils.sin(point.u() * MathUtils.PI);
            float height = scale * (.54f + .17f * MathUtils.sin(seed) + .07f * gust) * strength;
            float width = height * .61f;
            float dx = point.dx() * span;
            float dy = point.dy() * scale;
            // Resist travel along the local tangent, then rise as the stroke slows.
            float drag = 1.6f * Math.max(0, 1f - age) / (float) Math.hypot(dx, dy);
            float wind = -dx * drag - dir * (.64f + .22f * gust);
            float lift = .85f - dy * drag;
            float angle = MathUtils.atan2(-wind, lift) * MathUtils.radiansToDegrees;

            TextureRegion[] clip = clips[(sample + point.lane()) % clips.length];
            float cycle = elapsed * 3.6f + seed;
            float phase = cycle - (int) cycle;
            TextureRegion frame = clip[(int) (phase * clip.length)];
            // The atlas frames lift off as they burn out. Keep the base
            // embedded in the blade until the last wisp breaks free.
            float root = height * (.33f - .13f * MathUtils.sin(MathUtils.PI * phase));
            batch.setColor(1f, .87f, .63f, .94f * envelope);
            batch.draw(frame, x + span * point.x() - width * .5f, y + scale * point.y() - root,
                width * .5f, root, width, height, dir, 1f, angle);
        }
        batch.setPackedColor(saved);
    }
}
