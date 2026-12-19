package com.silverignis.systems.combat.status.visuals;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.silverignis.render.RenderContext;
import com.silverignis.entities.Battlefield;
import com.silverignis.particles.Drive;
import com.silverignis.particles.Anchor;
import com.silverignis.particles.Channel;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.particles.Vfx;
import com.silverignis.systems.combat.event.DamageEvent;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.StatusType;

import java.util.EnumMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Supplier;

/** Per-combatant status visuals: polls the owner's StatusContainer, runs one
 *  {@link StatusVisual} per active registered status, and composes the sprite
 *  tint. Render-side sibling of AnimController — it never changes sim state.
 *  Statuses stack: every live visual updates and tints, in StatusType order. */
public final class StatusFx {

    private static final Map<StatusType, Supplier<StatusVisual>> REGISTRY = new EnumMap<>(Map.of(
        StatusType.FREEZE, FreezeVisual::new,
        StatusType.STUN,   StunVisual::new,
        StatusType.COMBUSTION, CombustionVisual::new));

    private final Combatant owner;
    private final EnumMap<StatusType, StatusVisual> live = new EnumMap<>(StatusType.class);

    public StatusFx(Combatant owner) { this.owner = owner; }

    public static void damage(DamageEvent event, ParticleEngine particles) {
        if (event.resolved <= 0 || event.sourceStatus == null) return;
        if (event.sourceStatus == StatusType.COMBUSTION || event.sourceStatus == StatusType.CONDUCTIVE) {
            boolean fire = event.sourceStatus == StatusType.COMBUSTION;
            var burst = fire ? Vfx.combustionExplosion() : Vfx.conductiveZap();
            burst.play(particles, Anchor.at(Battlefield.floorX(event.target.getCol()), fire ? .50f : .40f,
                Battlefield.floorZ(event.target.getRow())), Drive.FULL, Channel.COMBAT);
            return;
        }
        var effect = switch (event.sourceStatus) {
            case BURN -> Vfx.burnTick();
            case POISON -> Vfx.poisonBubbles();
            case FROSTBITE -> Vfx.frostbiteTick();
            case VENOM -> Vfx.venomTick();
            default -> null;
        };
        if (effect != null) effect.play(particles, Anchor.follow(event.target), Channel.COMBAT);
    }

    public void update(float delta, ParticleEngine particles) {
        var statuses = owner.getStatusContainer();
        boolean frozen = statuses.has(StatusType.FROZEN);
        for (Map.Entry<StatusType, Supplier<StatusVisual>> reg : REGISTRY.entrySet()) {
            StatusType type = reg.getKey();
            boolean active = owner.isAlive() && (frozen ? type == StatusType.FREEZE : statuses.has(type))
                && (type != StatusType.COMBUSTION || !statuses.has(StatusType.STUN));
            StatusVisual v = live.get(type);
            if (active && v == null) {
                v = reg.getValue().get();
                v.begin(owner, particles);
                live.put(type, v);
            } else if (!active && v != null) {
                v.end();
            }
        }
        for (Iterator<StatusVisual> it = live.values().iterator(); it.hasNext(); ) {
            StatusVisual v = it.next();
            if (!v.isDone()) v.update(delta, owner);
            if (v.isDone()) it.remove();
        }
    }

    public void drawFrost(RenderContext rc, TextureRegion frame, float x, float y, float size, float unit) {
        if (live.get(StatusType.FREEZE) instanceof FreezeVisual frost) frost.draw(rc, frame, x, y, size, unit);
    }

    /** Sprite color for the owner's billboard draw: white at {@code alpha},
     *  blended by each active status in StatusType order. */
    public Color spriteColor(Color out, float alpha) {
        out.set(1f, 1f, 1f, alpha);
        for (StatusVisual v : live.values()) v.tint(out);
        return out;
    }
}
