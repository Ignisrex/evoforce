package com.silverignis.systems.combat.status.visuals;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.StatusType;
import com.silverignis.render.RenderContext;

final class FreezeVisual extends AbstractStatusVisual {
    private static final Color ICE = Color.valueOf("9AC9DF");
    private float level;

    @Override public void update(float delta, Combatant owner) {
        var frost = owner.getStatusContainer().get(StatusType.FREEZE);
        level = owner.getStatusContainer().has(StatusType.FROZEN) ? .90f : frost.stacks() == 1 ? .32f : .55f;
    }

    @Override public void tint(Color inOut) { blend(inOut, ICE, level * .18f); }

    void draw(RenderContext rc, TextureRegion frame, float x, float y, float size, float unit) {
        var shader = rc.skillShaders.begin(rc.batch, "freeze_shell");
        shader.setUniformf("u_frame", frame.getU(), frame.getV(), frame.getU2(), frame.getV2());
        shader.setUniformf("u_scale", size / unit);
        shader.setUniformf("u_frost", level);
        rc.batch.draw(frame, x, y, size, size);
        rc.skillShaders.end(rc.batch);
    }
}
