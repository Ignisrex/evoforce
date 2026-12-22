package com.silverignis.skills.visuals;

import com.silverignis.particles.ParticleEngine;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;
import com.silverignis.visuals.VisualScene;

public interface SkillVisual {

    void onEvent(VisualEvent event, VisualState state, ParticleEngine engine);

    void tick(float delta, VisualState state);

    void render(RenderContext rc, VisualState state);

    default RenderLayer layer() { return RenderLayer.BILLBOARD; }

    void transferTo(VisualScene scene);

    void cancel();

    boolean isDone();
}
