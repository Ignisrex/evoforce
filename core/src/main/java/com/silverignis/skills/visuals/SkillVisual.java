package com.silverignis.skills.visuals;

import com.silverignis.particles.ParticleEngine;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;
import com.silverignis.render.SceneRenderable;
import com.silverignis.render.WorldRenderer;
import com.silverignis.visuals.VisualScene;

public interface SkillVisual {

    void onEvent(VisualEvent event, VisualState state, ParticleEngine engine);

    void tick(float delta, VisualState state);

    /** Default to the legacy interpolated sprite adapter. Mesh visuals enqueue their own instances. */
    default void submit(WorldRenderer renderer, RenderContext rc, VisualState state, SceneRenderable sprite) {
        renderer.submit(sprite);
    }

    void render(RenderContext rc, VisualState state);

    default RenderLayer layer() { return RenderLayer.BILLBOARD; }

    void transferTo(VisualScene scene);

    void cancel();

    boolean isDone();
}
