package com.silverignis.ui.staging;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.silverignis.skills.Skill;

import java.util.IdentityHashMap;
import java.util.Map;

import static com.silverignis.ui.staging.HandLayout.*;

/** Rendering only. Compare the visible drafts once per edit, never replay input commands. */
public final class StagingTransfers extends Group {
    @FunctionalInterface
    public interface Arrival {
        void play(Skill skill, float x, float y, float width, float height);
    }

    private static final float DURATION = 0.20f;
    private final Arrival arrival;
    private final Map<Skill, Place> before = new IdentityHashMap<>();
    private final Map<Skill, Flight> flying = new IdentityHashMap<>();
    private final Vector2 point = new Vector2();
    private boolean collectingBefore;

    public StagingTransfers(Arrival arrival) {
        this.arrival = arrival;
    }

    private final class Place {
        final StagingCard card;
        final Group strip;
        float x, y, scale;
        boolean outside;

        Place(StagingCard card, Group strip) {
            this.card = card;
            this.strip = strip;
            locate();
        }

        boolean hand() { return strip == null; }
        boolean compressed() { return !hand() && strip.isVisible(); }

        void locate() {
            Group actor = compressed() ? strip : card;
            point.set(actor.getWidth() / 2f, actor.getHeight() / 2f);
            actor.localToAscendantCoordinates(StagingTransfers.this.getParent(), point);
            outside = hand() && (point.x < MARGIN || point.x > 2 * CENTER - MARGIN);
            x = outside ? (point.x < CENTER ? INDICATOR : 2 * CENTER - INDICATOR) : point.x;
            y = point.y;
            scale = outside ? 0.28f : compressed() ? 0.50f : card.getScaleX();
        }

        void alpha(float value) {
            card.getColor().a = value;
            if (strip != null) strip.getColor().a = value;
        }
    }

    public void capture(StagingHand hand, StagingStacks stacks) {
        collectingBefore = true;
        hand.collect(this);
        stacks.collect(this);
    }

    public void reconcile(StagingHand hand, StagingStacks stacks) {
        collectingBefore = false;
        hand.collect(this);
        stacks.collect(this);
        before.clear();
    }

    void hand(StagingCard card) { visit(new Place(card, null)); }
    void stack(StagingCard card, Group strip) { visit(new Place(card, strip)); }

    private void visit(Place place) {
        Skill skill = place.card.skill();
        if (collectingBefore) {
            before.put(skill, place);
            return;
        }
        Place source = before.get(skill);
        if (source == null) return;
        Flight active = flying.get(skill);
        if (source.hand() == place.hand()) {
            if (active != null) active.destination = place;
            return;
        }
        if (active != null) {
            source.x = active.centerX();
            source.y = active.centerY();
            source.scale = active.card.getScaleX();
            active.card.remove();
        }
        Flight flight = new Flight(source, place);
        flying.put(skill, flight);
        addActor(flight.card);
    }

    public void finish() {
        for (Flight flight : flying.values()) flight.destination.alpha(1);
        flying.clear();
        before.clear();
        clearChildren();
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (flying.isEmpty()) return;
        var it = flying.values().iterator();
        while (it.hasNext()) {
            Flight flight = it.next();
            if (flight.advance(delta)) {
                flight.card.remove();
                it.remove();
            }
        }
    }

    private final class Flight {
        final StagingCard card;
        final float startX, startY, startScale;
        Place destination;
        float age;

        Flight(Place source, Place destination) {
            card = source.card;
            card.detach();
            startX = source.x;
            startY = source.y;
            startScale = source.scale;
            this.destination = destination;
            advance(0);
        }

        float centerX() { return card.getX() + WIDTH / 2f; }
        float centerY() { return card.getY() + HEIGHT / 2f; }

        boolean advance(float delta) {
            age += delta;
            destination.locate();
            float t = Math.min(1, age / DURATION);
            float travel = Interpolation.sine.apply(t);
            float arc = 4 * travel * (1 - travel);
            float x = startX + (destination.x - startX) * travel;
            float y = startY + (destination.y - startY) * travel + 0.52f * arc;
            card.setPosition(x - WIDTH / 2f, y - HEIGHT / 2f);
            card.setScale(startScale + (destination.scale - startScale) * travel - 0.12f * arc);
            float fade = destination.outside ? 0.35f : destination.compressed() ? 0.5f : 0.7f;
            float reveal = Math.clamp((t - fade) / (1 - fade), 0f, 1f);
            card.getColor().a = 1 - reveal;
            destination.alpha(0.24f + 0.76f * reveal);
            if (t < 1) return false;
            destination.alpha(1);
            if (!destination.outside) {
                float w = destination.hand() ? WIDTH : StackLayout.WIDTH;
                float h = destination.compressed() ? destination.strip.getHeight() : HEIGHT * destination.scale;
                if (destination.compressed()) StagingCard.settle(destination.strip);
                else destination.card.settle();
                arrival.play(card.skill(), destination.x, destination.y, w, h);
            }
            return true;
        }
    }
}
