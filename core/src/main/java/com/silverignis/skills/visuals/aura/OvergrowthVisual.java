package com.silverignis.skills.visuals.aura;

import com.silverignis.particles.ParticleEngine;
import com.silverignis.render.RenderContext;
import com.silverignis.skills.visuals.*;

/** Overgrowth draws nothing: the Nature panels' own grow-in is the look. */
public final class OvergrowthVisual extends AbstractSkillVisual {

    @Override
    protected void react(Trigger t, VisualState vs, ParticleEngine engine) {}

    @Override
    public void render(RenderContext rc, VisualState vs) {}
}
