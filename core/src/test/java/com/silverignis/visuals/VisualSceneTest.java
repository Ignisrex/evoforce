package com.silverignis.visuals;

import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;
import com.silverignis.render.WorldRenderer;
import com.silverignis.skills.visuals.AbstractSkillVisual;
import com.silverignis.skills.visuals.VisualClock;
import com.silverignis.skills.visuals.VisualEvent;
import com.silverignis.skills.visuals.VisualState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.silverignis.systems.FixedStepClock.DT;
import static org.junit.jupiter.api.Assertions.*;

class VisualSceneTest {
    private final VisualScene scene = new VisualScene();
    private final WorldRenderer renderer = new WorldRenderer();
    private final List<String> log = new ArrayList<>();

    private class Part extends VisualComponent {
        final String id;
        int ticks, ends;
        Part(String id) { this.id = id; }
        @Override protected void update(float delta) {
            ticks++;
            log.add("tick " + id);
        }
        @Override protected void draw(RenderContext rc) { log.add("draw " + id); }
        @Override protected void onEnd() { ends++; }
    }

    @Test void registrationDrawAndSceneOrderAreIndependent() {
        var group = new VisualGroup(RenderLayer.BILLBOARD, 3);
        var stroke = new Part("blade");
        var flames = new Part("fire");
        var manual = new Part("manual");
        group.add(stroke, 2);
        group.add(flames, 1);
        group.addManual(manual, 3);
        scene.adopt(group);
        scene.adopt(new Part("other"));
        assertThrows(IllegalStateException.class, () -> scene.adopt(stroke));
        scene.tick(DT);
        assertEquals(0, manual.ticks);
        manual.tick(DT);
        scene.submit(renderer, null);
        renderer.flush(null);
        assertEquals(List.of("tick blade", "tick fire", "tick other", "tick manual",
            "draw other", "draw fire", "draw blade", "draw manual"), log);
    }

    @Test void attachedLayersFollowTheParentTailAndEndBeforeAnotherUpdate() {
        var group = new VisualGroup(RenderLayer.BILLBOARD, 0);
        var parent = new Part("stroke") {
            @Override protected void onRelease() {}
            @Override protected void update(float delta) {
                super.update(delta);
                if (ticks == 2) finish();
            }
        };
        var child = new Part("eddy");
        assertThrows(IllegalArgumentException.class, () -> group.attach(parent, child, 0));
        group.add(parent, 1);
        group.attach(parent, child, 0);
        group.start();
        group.release();
        group.tick(DT);
        group.submit(renderer, null);
        renderer.flush(null);
        group.tick(DT);
        assertEquals(List.of("tick stroke", "tick eddy", "draw eddy", "draw stroke", "tick stroke"), log);
        assertEquals(1, child.ends);
        assertTrue(group.done());
    }

    @Test void spawningDuringUpdateDefersFirstTickAndCloseIsFinal() {
        var child = new Part("child");
        scene.adopt(new Part("parent") {
            @Override protected void update(float delta) {
                scene.adopt(child);
                finish();
            }
        });
        scene.tick(DT);
        assertEquals(0, child.ticks);
        scene.tick(DT);
        assertEquals(1, child.ticks);
        scene.close();
        scene.close();
        scene.tick(DT);
        assertEquals(1, child.ticks);
        assertEquals(1, child.ends);
        var late = new Part("late");
        scene.adopt(late);
        assertTrue(late.done());
    }

    @Test void cancelBeforeStartCleansChildrenExactlyOnce() {
        var group = new VisualGroup(RenderLayer.BILLBOARD, 2);
        var part = new Part("early");
        group.add(part, 0);
        group.cancel();
        group.release();
        group.start();
        group.tick(DT);
        assertEquals(1, part.ends);
        assertEquals(0, part.ticks);
    }

    @Test void castTransfersTailOnceWithoutHoldingGameplayOrTickingTwice() {
        var state = new VisualState();
        var tail = new Part("tail") {
            @Override protected void onRelease() {}
            @Override protected void update(float delta) {
                super.update(delta);
                if (ticks == 3) finish();
            }
        };
        var burst = new Part("burst");
        var cast = new AbstractSkillVisual() {
            final VisualClock clock = clock(VisualClock.Policy.CONTINUE, 60);
            {
                var group = compose(1);
                group.add(tail, 0);
                group.start();
                spawn(burst);
            }
        };
        cast.tick(DT, state);
        cast.transferTo(scene);
        assertEquals(0, burst.ticks);
        scene.tick(DT);
        cast.onEvent(VisualEvent.Lifecycle.END, state, null);
        cast.tick(DT, state);
        cast.transferTo(scene);
        cast.transferTo(scene);
        assertTrue(cast.isDone());
        assertEquals(2, tail.ticks);
        assertEquals(1, burst.ticks);
        assertEquals(2, cast.clock.frame());
        cast.cancel();
        cast.tick(DT, state);
        scene.tick(DT);
        assertEquals(3, cast.clock.frame());
        assertTrue(tail.done());
        scene.tick(DT);
        assertEquals(3, cast.clock.frame());
        assertEquals(1, tail.ends);
        assertFalse(burst.done());
        scene.close();
        assertTrue(burst.done());
    }
}
