package com.silverignis.particles;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.silverignis.assets.GameAssets;
import com.silverignis.entities.Battlefield;
import com.silverignis.skills.elements.Element;

import static com.silverignis.particles.Val.of;
import static com.silverignis.particles.Val.range;

public final class Vfx {

    private Vfx() {}

    private static GameAssets assets;
    public static void init(GameAssets a) { assets = a; }

    public static EffectDef sapTick() {
        return EffectDef.effect().emitter(e -> e.burst(5, .035f).atBody()
            .jitter(.17f, .08f, .08f).speed(range(.9f, 1.5f)).spread(22f)
            .life(range(.17f, .24f)).size(range(.08f, .12f)).texture(assets.circle(1))
            .sizeOverLife(Interpolation.pow2In, 0f)
            .colorOverLife(Interpolation.linear, Color.GOLD, Color.OLIVE)).build();
    }

    public static EffectDef burnTick() {
        return EffectDef.effect().emitter(e -> e.burst(4, .025f).atBody()
            .jitter(.22f, .18f, .06f).speed(range(.7f, 1.3f)).spread(28f)
            .life(range(.09f, .13f)).size(range(.18f, .29f))
            .textures(assets.flame(1), assets.flame(3), assets.flame(5))
            .sizeOverLife(Interpolation.pow2In, 0f)
            .colorOverLife(Interpolation.linear, Color.ORANGE, Color.SCARLET)).build();
    }

    public static EffectDef venomTick() {
        return EffectDef.effect().emitter(e -> e.burst(7, .035f).atBody()
            .jitter(.19f, .18f, .06f).speed(range(1f, 2.3f)).spread(180f).stretch(.17f)
            .life(range(.15f, .22f)).size(range(.09f, .15f)).texture(assets.star(4)).alphaBlend()
            .sizeOverLife(Interpolation.pow2In, 0f)
            .colorOverLife(Interpolation.linear, Color.valueOf("B0D93E"), Color.valueOf("9D23E4"))).build();
    }

    public static EffectDef frostbiteTick() {
        return EffectDef.effect().emitter(e -> e.burst(7, .035f)
            .jitter(.2f, .03f, .1f).speed(range(.8f, 1.9f)).spread(58f).accel(0f, -8f, 0f)
            .life(range(.13f, .23f)).size(range(.07f, .12f)).texture(assets.star(4))
            .sizeOverLife(Interpolation.pow2In, 0f)
            .colorOverLife(Interpolation.linear, Color.WHITE, Color.SKY)).build();
    }

    public static EffectDef naturePollen() {
        return EffectDef.effect()
            .emitter(e -> e.continuous(.72f)
                .jitter(.47f, .025f, .39f)
                .speed(range(.17f, .31f)).spread(32f).drift(.055f, 0f, 0f)
                .life(range(.9f, 1.45f)).size(range(.055f, .095f)).fadeIn(.26f)
                .texture(assets.star(4)).sizeOverLife(Interpolation.pow2In, .28f)
                .colorOverLife(Interpolation.linear, new Color(1f, .91f, .38f, .84f),
                    new Color(.56f, 1f, .52f, .15f)))
            .build();
    }

    public static EffectDef natureWilt() {
        return EffectDef.effect()
            .emitter(e -> e.burst(5, .065f)
                .jitter(.46f, .04f, .38f)
                .speed(range(.32f, .70f)).spread(65f).accel(0f, -2.6f, 0f)
                .life(range(.19f, .34f)).size(range(.07f, .12f))
                .texture(assets.star(4)).sizeOverLife(Interpolation.linear, 0f)
                .colorOverLife(Interpolation.linear, new Color(.78f, 1f, .26f, .85f),
                    new Color(.83f, .35f, .08f, 0f)))
            .build();
    }

    public static EffectDef ambientEmbers() {
        return EffectDef.effect()
            .emitter(e -> e
                .continuous(60f)
                .speed(range(2f, 3f)).life(of(0.8f)).size(of(0.25f)).spread(25f)
                .color(new Color(1f, 0.6f, 0.2f, 1f)))
            .build();
    }

    /** Motes drawn in to the guard barrier as it forms. */
    public static EffectDef guardGather() {
        Color blue = new Color(0.3f, 0.65f, 1f, 1f);
        float life = 0.1f;
        float[][] from = { {0.7f, 0.3f, 0f}, {-0.3f, 0.5f, 0.6f}, {0.3f, 0.6f, -0.6f},
                           {0.5f, -0.2f, 0.5f}, {0.4f, 0.1f, -0.7f}, {-0.2f, 0.7f, 0f} };
        EffectDef.Builder fx = EffectDef.effect();
        for (float[] o : from) {
            fx.emitter(e -> e
                .burst(3, 0.03f)
                .speed(0f).life(range(life * 0.8f, life * 1.2f)).size(range(0.06f, 0.12f))
                .offset(o[0], o[1], o[2])
                .jitter(0.12f, 0.12f, 0.12f)
                .drift(-o[0] / life, -o[1] / life, -o[2] / life)
                .texture(assets.star(5))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, blue));
        }
        return fx.build();
    }

    public static EffectDef windWake(GameAssets assets) {
        return EffectDef.effect().fixedStep()
            .emitter(e -> e.continuous(135).jitter(.035f, .055f, 0).inherit(.085f)
                .speed(range(.18f, .86f)).spread(66).drag(3).stretch(.42f)
                .life(range(.10f, .28f)).size(range(.085f, .17f)).texture(assets.star(1))
                .colorOverLife(Interpolation.linear, new Color(.85f, 1f, .91f, 1), new Color(.12f, .83f, .7f, 0)))
            .build();
    }

    /** A staggered burst of glints. Each path terminates at the same cast anchor. */
    public static EffectDef beamGather(GameAssets assets, float seconds, int facing) {
        var effect = EffectDef.effect().fixedStep();
        for (int i = 0; i < 10; i++) {
            float a = i * 2.39996f;
            float x = facing * (.48f + .57f * MathUtils.cos(a));
            float y = MathUtils.sin(a) * .81f;
            float z = .29f * MathUtils.sin(i * 3.7f);
            float travel = seconds * (.74f + .11f * MathUtils.cos(a));
            effect.emitter(e -> e.burst(3, seconds * .2f).offset(x, y, z)
                .jitter(.022f, .022f, .022f).speed(0).drift(-x / travel, -y / travel, -z / travel)
                .life(travel).texture(assets.star(4)).size(range(.115f, .225f))
                .color(Color.WHITE).sizeOverLife(Interpolation.pow3In, 0));
        }
        return effect.build();
    }

    /** Surface slipstream. Forward momentum decays while the displaced air moves out. */
    public static EffectDef beamShear(GameAssets assets, int facing, int side, int tiles) {
        return EffectDef.effect().fixedStep()
            .emitter(e -> e.continuous(11f * tiles)
                .direction(facing, .22f * side, -.16f * side).spread(10)
                .speed(range(3.8f, 6.6f)).drag(6f).accel(0, 11f * side, -7f * side)
                .stretch(.93f).texture(assets.star(1)).size(range(.135f, .215f))
                .life(range(.12f, .24f)).sizeOverLife(Interpolation.pow2In, .12f)
                .colorOverLife(Interpolation.pow2In, new Color(1f,.97f,1f,.87f), new Color(.65f,.6f,.85f,0)))
            .build();
    }

    /** Emit across the spent lane, then let each glint slow, sink and drift independently. */
    public static EffectDef beamTrail(GameAssets assets, int facing, int tiles) {
        return EffectDef.effect().fixedStep()
            .emitter(e -> e.burst(tiles * 8).jitter(.048f, .08f, .09f)
                .direction(facing, -.3f, 0).spread(76).speed(range(.24f, 1.35f))
                .drag(3.3f).accel(0, -2.8f, 0).wander(2.4f)
                .texture(assets.star(4)).life(range(.18f, .42f)).size(range(.09f, .19f))
                .sizeOverLife(Interpolation.pow2In, .08f)
                .colorOverLife(Interpolation.linear, Color.WHITE, new Color(.72f, .66f, .86f, 0)))
            .build();
    }

    public static EffectDef iceBeamContact(GameAssets assets, int dir) {
        return EffectDef.effect().fixedStep()
            .emitter(e -> e.burst(10, .035f).jitter(.04f, .14f, .06f)
                .direction(-dir, .2f, .25f).speed(range(2.6f, 6.3f)).spread(78).drag(3f).stretch(.9f)
                .life(range(.13f, .3f)).size(range(.09f, .17f)).texture(assets.star(1))
                .colorOverLife(Interpolation.linear, new Color(1f, .97f, 1f, 1), new Color(.57f, .52f, .76f, 0)))
            .build();
    }

    public static EffectDef windContact(GameAssets assets, int dir) {
        return EffectDef.effect().fixedStep()
            .emitter(e -> e.burst(1).offset(0, .62f, 0).texture(assets.star(8))
                .rotation(dir * 24).speed(0).life(.19f).size(2.05f)
                .color(new Color(.85f, 1f, .96f, 1)).sizeOverLife(Interpolation.linear, .18f))
            .emitter(e -> e.burst(18, .05f).offset(0, .62f, 0).jitter(.06f, .13f, 0)
                .direction(dir, .46f, 0).speed(range(3.6f, 8.5f)).spread(62).drag(3.5f).stretch(.85f)
                .life(range(.13f, .32f)).size(range(.105f, .19f)).texture(assets.star(1))
                .colorOverLife(Interpolation.linear, new Color(.92f, 1f, .94f, 1), new Color(.13f, .85f, .66f, 0)))
            .build();
    }

    public static EffectDef clawContact(GameAssets assets) {
        return EffectDef.effect().fixedStep()
            // Brief ignition at the torso, then flames rise through hitstop.
            .emitter(e -> e.burst(2).atBody().speed(0).life(.2f).size(1.35f)
                .texture(assets.light(1)).color(new Color(1, .28f, .025f, .85f)))
            .emitter(e -> e.burst(1).atBody().speed(0).life(.27f).size(1.85f)
                .animations(assets.fireParticles().impact()).alphaBlend()
                .alphaOverLife(Interpolation.pow2Out))
            .emitter(e -> e.burst(7, .14f).atBody().jitter(.35f, .12f, 0)
                .direction(0, 1, 0).spread(32).speed(range(1.15f, 2.55f))
                .life(range(.29f, .48f)).size(range(.46f, .76f)).rotation(range(-22f, 22f))
                .alphaOverLife(Interpolation.pow2Out).alphaBlend()
                .animations(assets.fireParticles().tongues()))
            .emitter(e -> e.burst(1).atBody().speed(0).life(.12f).size(1.1f)
                .texture(assets.flare(1)).color(new Color(1, .76f, .33f, 1)))
            .emitter(e -> e.burst(21, .05f).atBody().speed(range(2f, 5f)).spread(145)
                .life(range(.21f, .42f)).size(range(.09f, .2f)).stretch(.21f).drag(3)
                .animations(assets.fireParticles().fragments()).alphaBlend()
                .sizeOverLife(Interpolation.pow2In, 0))
            .build();
    }

    public static EffectDef clawWake(GameAssets assets, int dir) {
        return EffectDef.effect().fixedStep()
            .emitter(e -> e.continuous(180f).inherit(.055f).teleportDistance(2f).jitter(.06f, .18f, 0)
                .direction(dir, .6f, 0).spread(95).speed(range(.6f, 3.6f)).drag(3f)
                .life(range(.16f, .48f)).size(range(.066f, .155f)).stretch(.16f)
                .animations(assets.fireParticles().fragments()).sizeOverLife(Interpolation.pow2In, 0))
            .emitter(e -> e.continuous(38f).alphaBlend().jitter(.04f, .13f, 0)
                .speed(.08f).drift(-dir * .21f, .32f, 0).life(range(.28f, .53f))
                .size(range(.22f, .45f)).sizeOverLife(Interpolation.linear, 1.7f)
                .animations(assets.fireParticles().smoke())
                .color(new Color(1, 1, 1, .49f)).fadeIn(.26f))
            .build();
    }

    public static EffectDef spark(Element element) {
        Color tint = tint(element);
        return EffectDef.effect()
            .emitter(e -> e
                .burst(24, 0.1f)
                .speed(range(2f, 5f)).life(range(0.4f,0.8f)).size(range(0.2f, 0.35f)).spread(180f)
                .stretch(0.25f).drag(2.5f)   // streak out fast, then hang and die
                .sizeOverLife(Interpolation.pow2In, 0f)
                .texture(assets.star(4))
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            .build();
    }

    /** Crackling electric discharge — each shard is a random spark_* sprite so the
     *  lightning coming off isn't uniform. Continuous while driven (beam FIRE→FADE). */
    public static EffectDef crackle(Element element) {
        Color tint = tint(element);
        return EffectDef.effect()
            .emitter(e -> e
                .continuous(120f)
                .speed(range(1.5f, 4f)).life(range(0.1f, 0.35f)).size(range(0.15f, 0.45f)).spread(180f)
                .textures(
                    assets.spark(1), assets.spark(2), assets.spark(3), assets.spark(4),
                    assets.spark(5), assets.spark(6), assets.spark(7))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            .build();
    }

    /** Layered projectile-impact burst — all emitters fire simultaneously on one anchor
     *  (the point where the projectiles meet). Read: flash → ring/debris →
     *  tumbling sparkles/smoke. */
    public static EffectDef impact(Element element) {
        Color tint  = tint(element);
        Color smoke = new Color(0.55f, 0.55f, 0.6f, 0.35f);   // cool grey, translucent
        return EffectDef.effect()
            // 1. Shockwave ring
            /*.emitter(e -> e
                .burst(1).speed(0f).life(0.2f).size(0.4f)
                .texture(assets.circle(1))
                .sizeOverLife(Interpolation.pow2Out, 1.25f)
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            // 2. Flare streak — lens-glint over the core, a touch longer.
            /*.emitter(e -> e
                .burst(1).speed(0f).life(0.18f).size(0.8f)
                .texture(assets.flare(1))
                .sizeOverLife(Interpolation.pow2Out, 1.5f)
                .color(Color.WHITE))*/
            // 3. Main Flash
            /*.emitter(e -> e
                .burst(1).speed(0f).life(0.3f).size(0.7f)
                .textures(assets.star(8), assets.starA(8))
                .sizeOverLife(Interpolation.pow2Out, 2.4f)
                .color(tint))*/
            // 4. Mana dust — the explosion displaces it radially out of the clash point:
            // every mote flies outward from the center (full-sphere spread, near-zero
            // jitter), drag bleeding the blast off while wander keeps each one fluttering.
            .emitter(e -> e
                .burst(10, 0.08f)
                .speed(range(0.6f, 1.5f)).life(range(0.5f, 0.9f)).size(range(0.1f, 0.22f)).spread(180f)
                .jitter(0.03f, 0.03f, 0.03f)
                .wander(35f).drag(1.2f)
                .stretch(0.5f)
                .alphaOverLife(Interpolation.pow2In)
                .textures(
                    assets.spotlightA(1), assets.spotlightA(2), assets.spotlightA(3), assets.spotlightA(4),
                    assets.spotlightA(5), assets.spotlightA(6), assets.spotlightA(7), assets.spotlightA(8))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            // 6. Smoke — soft lingering body, the slow tail of the read.
            .emitter(e -> e
                .burst(3, 0.1f)
                .speed(range(0.15f, 0.4f)).life(range(0.7f, 1.2f)).size(range(0.35f, 0.55f)).spread(180f)
                .drift(0f, 0.2f, 0f)
                .spin(range(-40f, 40f)).fadeIn(0.2f)
                .alphaBlend()
                .texturesOverLife(
                    assets.smoke(1), assets.smoke(3), assets.smoke(5), assets.smoke(7), assets.smoke(9))
                .sizeOverLife(Interpolation.pow2Out, 1.6f)
                .colorOverLife(Interpolation.linear, smoke, new Color(smoke.r, smoke.g, smoke.b, 0f)))
            .build();
    }

    /** Fire trail riding a projectile's travel anchor — the sprite stays the core; this is
     *  everything coming off it. Read: glow + flare glint on the ball → flames licking
     *  behind → embers → soft smoke tail. */
    public static EffectDef fireTrail(int dir) {
        Color orange = new Color(1f, 0.6f, 0.25f, 1f);
        Color red    = new Color(1f, 0.3f, 0.15f, 1f);
        Color smoke  = new Color(0.5f, 0.48f, 0.5f, 0.3f);
        return EffectDef.effect()
            // 1. Core glow — hugs the ball; short life so it doesn't smear (regen-halo trick).
            .emitter(e -> e
                .continuous(12f)
                .speed(0f).life(range(0.15f, 0.25f)).size(range(0.45f, 0.6f))
                .jitter(0.05f, 0.05f, 0f)
                .texture(assets.light(1))
                .color(new Color(1f, 0.65f, 0.3f, 0.7f)))
            // 2. Flare glint — a bigger streak pulsing over the core.
            .emitter(e -> e
                .continuous(5f)
                .speed(0f).life(range(0.15f, 0.25f)).size(range(0.75f, 0.95f))
                .texture(assets.flare(1))
                .color(new Color(1f, 0.7f, 0.35f, 0.8f)))
            // 3. Flame tongues — lick backward off the ball.
            .emitter(e -> e
                .continuous(18f)
                .speed(range(0.05f, 0.2f)).life(range(0.25f, 0.45f)).size(range(0.2f, 0.35f)).spread(30f)
                .jitter(0.12f, 0.12f, 0f)
                .drift(-dir * 1.2f, 0.2f, 0f)
                .textures(
                    assets.flame(1), assets.flame(2), assets.flame(3),
                    assets.flame(4), assets.flame(5), assets.flame(6))
                .sizeOverLife(Interpolation.linear, 1.25f)
                .colorOverLife(Interpolation.linear, orange, red))
            // 4. Ember sparks — falling back and up, snuffing out.
            .emitter(e -> e
                .continuous(12f)
                .speed(range(0.1f, 0.3f)).life(range(0.3f, 0.5f)).size(range(0.06f, 0.14f)).spread(60f)
                .jitter(0.1f, 0.1f, 0f)
                .drift(-dir * 1.0f, 0.35f, 0f)
                .texture(assets.star(8))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, orange))
            // 5. Smoke wisps — the soft tail end.
            .emitter(e -> e
                .continuous(6f)
                .speed(range(0.05f, 0.15f)).life(range(0.5f, 0.9f)).size(range(0.25f, 0.4f)).spread(40f)
                .jitter(0.1f, 0.1f, 0f)
                .drift(-dir * 0.8f, 0.3f, 0f)
                .alphaBlend()
                .texturesOverLife(
                    assets.smoke(2), assets.smoke(4), assets.smoke(6), assets.smoke(8))
                .sizeOverLife(Interpolation.pow2Out, 1.6f)
                .colorOverLife(Interpolation.linear, smoke, new Color(smoke.r, smoke.g, smoke.b, 0f)))
            .build();
    }

    /** Void trail riding a projectile's travel anchor — fireTrail's dark twin. The drama
     *  lives ON the ball (flickering violet arcs + a tight halo, both followAnchor so they
     *  ride it) and in chaotic motes leaking in every direction. */
    public static EffectDef darkTrail(int dir) {
        Color violet = new Color(0.75f, 0.45f, 1f, 1f);
        Color deep   = new Color(0.35f, 0.1f, 0.6f, 1f);
        Color smoke  = new Color(0.28f, 0.16f, 0.4f, 0.35f);
        return EffectDef.effect()
            // 1. Core halo — rides the ball; short life so nothing lingers at impact.
            .emitter(e -> e
                .continuous(20f)
                .followAnchor()
                .speed(0f).life(of(0.1f)).size(range(0.4f, 0.55f))
                .jitter(0.04f, 0.04f, 0f)
                .texture(assets.light(1))
                .color(new Color(0.6f, 0.3f, 1f, 0.75f)))
            // 2. Dark lightning — violet arcs flickering over the ball, each shard morphing
            // through spark frames. Brief by design: lightning flickers.
            .emitter(e -> e
                .continuous(10f)
                .followAnchor()
                .speed(0f).life(range(0.12f, 0.2f)).size(range(0.3f, 0.5f))
                .jitter(0.15f, 0.15f, 0f)
                .texturesOverLife(assets.spark(1), assets.spark(3), assets.spark(5), assets.spark(7))
                .colorOverLife(Interpolation.linear, violet, deep))
            // 3. Unstable motes — energy leaking off in ALL directions, not a neat tail.
            .emitter(e -> e
                .continuous(28f)
                .speed(range(0.15f, 0.45f)).life(range(0.3f, 0.55f)).size(range(0.1f, 0.2f)).spread(180f)
                .jitter(0.15f, 0.15f, 0f)
                .drift(-dir * 1.6f, 0.05f, 0f)
                .textures(assets.magic(3), assets.magic(4), assets.star(9))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, violet, deep))
            // 4. Void smoke wisps — the soft tail end.
            .emitter(e -> e
                .continuous(12f)
                .speed(range(0.05f, 0.15f)).life(range(0.5f, 0.9f)).size(range(0.25f, 0.4f)).spread(40f)
                .jitter(0.1f, 0.1f, 0f)
                .drift(-dir * 1.6f, 0.15f, 0f)
                .alphaBlend()
                .texturesOverLife(
                    assets.smoke(2), assets.smoke(4), assets.smoke(6), assets.smoke(8))
                .sizeOverLife(Interpolation.pow2Out, 1.5f)
                .colorOverLife(Interpolation.linear, smoke, new Color(smoke.r, smoke.g, smoke.b, 0f)))
            .build();
    }

    /** Electric field: lightning striking outward FROM the anchor — bolts are pinned in
     *  place (no velocity) and point out in every direction, each one morphing through
     *  the spark frames over its life; a separate layer of free-moving radical motes
     *  supplies the motion so the bolts themselves never fly off. Works on the tile
     *  (electro zone) and on the ball in flight. */
    public static EffectDef electricArcs(Element element) {
        Color tint = tint(element);
        return EffectDef.effect()
            // 1. Striking bolts — anchored around the tile, flickering through spark frames.
            .emitter(e -> e
                .continuous(10f)
                .speed(0f).life(range(0.15f, 0.25f)).size(range(0.35f, 0.6f))
                .jitter(0.35f, 0.15f, 0.25f)
                .texturesOverLife(
                    assets.spark(1), assets.spark(2), assets.spark(3), assets.spark(4),
                    assets.spark(5), assets.spark(6), assets.spark(7))
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            // 2. Free radicals — small charged motes zipping off chaotically.
            .emitter(e -> e
                .continuous(12f)
                .speed(range(0.3f, 0.8f)).life(range(0.3f, 0.6f)).size(range(0.08f, 0.16f)).spread(180f)
                .jitter(0.2f, 0.1f, 0.15f)
                .textures(assets.star(4), assets.star(8))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            // 3. Center glow — brief pulse so the field has a bright heart; short life, no smear.
            .emitter(e -> e
                .continuous(8f)
                .speed(0f).life(of(0.15f)).size(range(0.45f, 0.6f))
                .texture(assets.light(1))
                .color(new Color(tint.r, tint.g, tint.b, 0.5f)))
            .build();
    }

    /** Toxic vapor rolling off a poisoned tile — soft sickly-green puffs that
     *  bloom as they rise and thin out, with a few bubbles popping up from the
     *  ooze underneath. Continuous while the zone is active. */
    public static EffectDef toxicClouds() {
        Color thick = new Color(0.45f, 0.85f, 0.25f, 0.45f);   // dense near the ground
        Color thin  = new Color(0.55f, 0.90f, 0.35f, 0f);      // faded out as it rises
        return EffectDef.effect()
            // 1. Vapor puffs — slow, rolling, translucent.
            .emitter(e -> e
                .continuous(9f)
                .speed(range(0.05f, 0.15f)).life(range(1.0f, 1.8f)).size(range(0.35f, 0.6f)).spread(50f)
                .jitter(0.4f, 0.02f, 0.25f)
                .drift(0f, 0.35f, 0f)
                .spin(range(-20f, 20f)).fadeIn(0.3f)
                .alphaBlend()
                .texturesOverLife(assets.smoke(1), assets.smoke(3), assets.smoke(5), assets.smoke(7), assets.smoke(9))
                .sizeOverLife(Interpolation.pow2Out, 1.8f)
                .colorOverLife(Interpolation.linear, thick, thin))
            // 2. Bubbles — small bright dots popping up and vanishing fast.
            .emitter(e -> e
                .continuous(5f)
                .speed(range(0.2f, 0.4f)).life(range(0.25f, 0.45f)).size(range(0.06f, 0.12f)).spread(20f)
                .jitter(0.35f, 0f, 0.2f)
                .drift(0f, 0.5f, 0f)
                .texture(assets.circle(1))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .color(new Color(0.7f, 1f, 0.5f, 0.9f)))
            .build();
    }

    /** Small glowing motes rising off an energized surface. */
    public static EffectDef energyMotes(Element element) {
        Color tint = tint(element);
        return EffectDef.effect()
            .emitter(e -> e
                .continuous(14f)
                .speed(range(0.1f, 0.3f)).life(range(0.4f, 0.8f)).size(range(0.06f, 0.14f)).spread(180f)
                .jitter(0.3f, 0.05f, 0.2f)
                .drift(0f, 0.8f, 0f)
                .textures(assets.star(4), assets.star(8))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            .build();
    }

    public static EffectDef beamEmbers(Color tint, int dir) {
        return EffectDef.effect()
            .emitter(e -> e
                .continuous(300f)
                .speed(range(1f, 2.5f)).life(range(0.5f, 0.1f)).size(range(0.1f, 0.4f)).spread(180f)
                .drift(-dir * 1.5f, 0f, 0f)   // slight lean back toward the beam's origin (caster side)
                .texture(assets.star(8))   // ember glow
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            .build();
    }

    /** Red flames licking off a beam + sooty smoke — fire's answer to beamEmbers */
    public static EffectDef beamFlames(int dir) {
        Color red   = new Color(1f, 0.35f, 0.15f, 1f);
        Color deep  = new Color(0.7f, 0.1f, 0.05f, 1f);
        Color smoke = new Color(0.35f, 0.3f, 0.3f, 0.35f);
        return EffectDef.effect()
            // 1. Flame tongues — licking up and back off the beam
            .emitter(e -> e
                .continuous(150f)
                .speed(range(0.7f, 1.3f)).life(range(0.25f, 0.5f)).size(range(0.2f, 0.45f)).spread(60f)
                .direction(-dir * 0.8f, 0.6f, 0f)
                .textures(
                    assets.flame(1), assets.flame(2), assets.flame(3),
                    assets.flame(4), assets.flame(5), assets.flame(6))
                .sizeOverLife(Interpolation.linear, 1.3f)
                .colorOverLife(Interpolation.linear, red, deep))
            // 2. Smoke wisps
            .emitter(e -> e
                .continuous(30f)
                .speed(range(0.1f, 0.3f)).life(range(0.6f, 1.1f)).size(range(0.3f, 0.55f)).spread(50f)
                .drift(-dir * 0.5f, 0.5f, 0f)
                .spin(range(-30f, 30f)).fadeIn(0.25f)
                .alphaBlend()
                .texturesOverLife(
                    assets.smoke(2), assets.smoke(4), assets.smoke(6), assets.smoke(8))
                .sizeOverLife(Interpolation.pow2Out, 1.8f)
                .colorOverLife(Interpolation.linear, smoke, new Color(smoke.r, smoke.g, smoke.b, 0f)))
            .build();
    }

    /** Cold fog creeping off a frozen tile — low, slow, translucent, with the odd glint of frost. */
    public static EffectDef frostFog() {
        Color thick = new Color(0.80f, 0.90f, 1.00f, 0.40f);   // dense near the ice
        Color thin  = new Color(0.60f, 0.80f, 1.00f, 0f);      // gone as it rises
        return EffectDef.effect()
            // 1. Fog — cold air is heavy: it pools over the slab, spreads out and sinks,
            //    never rises. Spawned across the panel (1.25 x 1.0) just above the floor,
            //    near-zero speed so it stays on the tile and only blooms in place.
            .emitter(e -> e
                .continuous(8f)
                .speed(range(0f, 0.04f)).life(range(1.0f, 1.6f)).size(range(0.35f, 0.55f)).spread(180f)
                .jitter(0.45f, 0.02f, 0.3f)
                .offset(0f, 0.12f, 0f)
                .drift(0f, -0.06f, 0f)
                .spin(range(-12f, 12f)).fadeIn(0.4f)
                .alphaBlend()
                .texturesOverLife(assets.smoke(2), assets.smoke(4), assets.smoke(6), assets.smoke(8), assets.smoke(10))
                .sizeOverLife(Interpolation.pow2Out, 1.5f)
                .colorOverLife(Interpolation.linear, thick, thin))
            // 2. Glints — tiny frost sparkles winking on the surface.
            .emitter(e -> e
                .continuous(3f)
                .speed(range(0f, 0.05f)).life(range(0.2f, 0.4f)).size(range(0.05f, 0.09f)).spread(10f)
                .jitter(0.45f, 0f, 0.25f)
                .texture(assets.star(4))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .color(new Color(0.95f, 1f, 1f, 1f)))
            .build();
    }

    /** Gentle green restoration — glow bloom + ground ring, then hearts and motes rising off the body. */
    public static EffectDef heal() {
Color green = new Color(0.5f, 1f, 0.6f, 1f);
        Color heart = new Color(0.6f, 1f, 0.7f, 0.85f);
        return EffectDef.effect()
            // 1. Body glow bloom — centered on the caster's torso, not the feet
            .emitter(e -> e
                .burst(1).speed(0f).life(0.5f).size(1.2f)
                .atBody()
                .texture(assets.light(1))
                .sizeOverLife(Interpolation.pow2Out, 1.3f)
                .color(new Color(0.7f, 1f, 0.8f, 1f)))
            // 2. Ground ring — stays at the feet
            .emitter(e -> e
                .burst(1).speed(0f).life(0.4f).size(0.7f)
                .texture(assets.circle(5))
                .sizeOverLife(Interpolation.pow2Out, 2.0f)
                .color(green))
            // 3. Hearts drifting up across the body
            .emitter(e -> e
                .burst(6, 0.9f)
                .speed(range(0.1f, 0.3f)).life(range(0.8f, 1.2f)).size(range(0.15f, 0.25f)).spread(40f)
                .atBody()
                .jitter(0.35f, 0.3f, 0.1f)
                .drift(0f, 0.5f, 0f)
                .alphaBlend()
                .texture(assets.symbol(1))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .color(heart))
            // 4. Sparkle motes
            .emitter(e -> e
                .burst(14, 1.0f)
                .speed(range(0.1f, 0.4f)).life(range(0.6f, 1.0f)).size(range(0.1f, 0.2f)).spread(60f)
                .atBody()
                .jitter(0.4f, 0.35f, 0.1f)
                .drift(0f, 0.6f, 0f)
                .textures(assets.star(2), assets.star(4), assets.star(6))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, green))
            .build();
    }

    /** Aggressive red-orange surge — flash + shockring intro, then flames/embers that burn
     *  for the whole buff (continuous; the aura's handle stops them when it fades). */
    public static EffectDef powerUp() {
        Color red    = new Color(1f, 0.35f, 0.2f, 1f);
        Color orange = new Color(1f, 0.6f, 0.25f, 1f);
        return EffectDef.effect()
            // 1. Power flash
            .emitter(e -> e
                .burst(1).speed(0f).life(0.15f).size(1.3f)
                .texture(assets.circle(1))
                .sizeOverLife(Interpolation.pow2Out, 1.3f)
                .colorOverLife(Interpolation.linear, Color.WHITE, red))
            // 2. Ground shockring
            .emitter(e -> e
                .burst(1).speed(0f).life(0.35f).size(0.7f)
                .texture(assets.circle(5))
                .sizeOverLife(Interpolation.pow2Out, 2.5f)
                .color(orange))
            // 3. Rising flames — burn while buffed
            .emitter(e -> e
                .continuous(14f)
                .speed(range(0.2f, 0.5f)).life(range(0.4f, 0.7f)).size(range(0.25f, 0.45f)).spread(30f)
                .jitter(0.35f, 0.25f, 0.1f)
                .drift(0f, 1.0f, 0f)
                .textures(
                    assets.flame(1), assets.flame(2), assets.flame(3),
                    assets.flame(4), assets.flame(5), assets.flame(6))
                .sizeOverLife(Interpolation.linear, 1.4f)
                .colorOverLife(Interpolation.linear, orange, red))
            // 4. Ember sparks — burn while buffed
            .emitter(e -> e
                .continuous(8f)
                .speed(range(0.4f, 0.9f)).life(range(0.3f, 0.6f)).size(range(0.08f, 0.16f)).spread(40f)
                .jitter(0.3f, 0.2f, 0.1f)
                .drift(0f, 1.2f, 0f)
                .texture(assets.star(8))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, orange, red))
            .build();
    }

    /** Arcane purple attunement — one big sigil stamp + swirl veil, then glints while buffed. */
    public static EffectDef magicUp() {
        Color purple = new Color(0.7f, 0.4f, 1f, 1f);
        return EffectDef.effect()
            // 1. Sigil stamp — ONE big pentagram, slowly turning like a live magic circle
            .emitter(e -> e
                .burst(1).speed(0f).life(0.9f).size(1.1f)
                .spin(40f)
                .texture(assets.magic(1))
                .sizeOverLife(Interpolation.pow2Out, 1.4f)
                .color(purple))
            // 2. Swirl veil — turning with the sigil
            .emitter(e -> e
                .burst(2, 0.3f)
                .speed(0f).life(range(0.5f, 0.8f)).size(range(0.8f, 1.1f))
                .jitter(0.15f, 0.2f, 0.05f)
                .spin(range(30f, 60f))
                .alphaBlend()
                .textures(assets.twirl(1), assets.twirl(2), assets.twirl(3))
                .sizeOverLife(Interpolation.pow2Out, 1.5f)
                .color(new Color(0.7f, 0.4f, 1f, 0.4f)))
            // 3. Arcane glints — shimmer while buffed
            .emitter(e -> e
                .continuous(6f)
                .speed(range(0.1f, 0.3f)).life(range(0.5f, 0.9f)).size(range(0.12f, 0.22f)).spread(50f)
                .jitter(0.4f, 0.35f, 0.1f)
                .drift(0f, 0.4f, 0f)
                .textures(assets.magic(3), assets.magic(4), assets.star(9))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, purple))
            // 4. Glow bloom
            .emitter(e -> e
                .burst(1).speed(0f).life(0.5f).size(1.2f)
                .texture(assets.light(1))
                .sizeOverLife(Interpolation.pow2Out, 1.3f)
                .color(purple))
            .build();
    }

    /** Void suction on the zone tile — a contracting swirl, motes streaming in from the four
     *  adjacent tiles (the pull directions) that get swallowed at the center, and a dark heart.
     *  Deliberately restrained: ~27 live particles at steady state. */
    public static EffectDef voidPull() {
        Color purple = new Color(0.55f, 0.3f, 0.85f, 1f);
        float tileW = Battlefield.panelFloorWidth();
        float tileD = Battlefield.panelFloorDepth();
        float avgLife = 1.1f;   // stream life midpoint; drift covers one tile in this time
        EffectDef.Builder fx = EffectDef.effect()
            // 1. Tile swirl — contracts inward, reads as the vortex. Additive so it glows
            // over the dark void sprite instead of disappearing into it.
            .emitter(e -> e
                .continuous(3f)
                .speed(0f).life(range(1.0f, 1.5f)).size(range(1.0f, 1.3f))
                .spin(range(50f, 80f))   // one direction — the vortex actually turns
                .textures(assets.twirl(1), assets.twirl(2), assets.twirl(3))
                .sizeOverLife(Interpolation.pow2In, 0.35f)
                .color(new Color(0.75f, 0.5f, 1f, 0.6f)))
            // 3. Singularity glow — steady bright heart at the center.
            .emitter(e -> e
                .continuous(3f)
                .speed(0f).life(0.9f).size(0.7f)
                .texture(assets.light(1))
                .color(new Color(0.6f, 0.35f, 1f, 0.7f)));
        // 2. Inward streams — one emitter per pull direction; spawn a tile out, drift to center,
        //    shrink to nothing on arrival (swallowed).
        float[][] from = { {tileW, 0f}, {-tileW, 0f}, {0f, tileD}, {0f, -tileD} };
        for (float[] o : from) {
            fx.emitter(e -> e
                .continuous(8f)
                .speed(0f).life(range(0.9f, 1.3f)).size(range(0.12f, 0.22f))
                .offset(o[0], 0f, o[1])
                .jitter(0.15f, 0.1f, 0.1f)
                .drift(-o[0] / avgLife, 0f, -o[1] / avgLife)
                .texture(assets.star(5))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, purple));   // bright at spawn → corrupted as it's drawn in
        }
        return fx.build();
    }

    /** Slight persistent glow while REGEN ticks — a dim breathing halo + a few rising motes.
     *  Deliberately quieter than heal's cast bloom. */
    public static EffectDef regen() {
        Color green = new Color(0.5f, 1f, 0.6f, 1f);
        return EffectDef.effect()
            // 1. Body glow — overlapping soft copies read as a steady halo, riding the caster.
            .emitter(e -> e
                .continuous(3f)
                .followAnchor()
                .speed(0f).life(0.8f).size(0.85f)
                .atBody()
                .texture(assets.light(1))
                .sizeOverLife(Interpolation.pow2Out, 1.15f)
                .color(new Color(0.6f, 1f, 0.7f, 0.5f)))
            // 2. Rising motes
            .emitter(e -> e
                .continuous(3f)
                .speed(range(0.05f, 0.2f)).life(range(0.7f, 1.1f)).size(range(0.08f, 0.15f)).spread(40f)
                .atBody()
                .jitter(0.3f, 0.25f, 0.1f)
                .drift(0f, 0.4f, 0f)
                .textures(assets.star(2), assets.star(6))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, green))
            .build();
    }

    // ── staging-menu effects (screen-space engine; x/z are stage coords, y is rise) ──

    /** Element-tinted spark puff when a card lands in a slot — spark()'s
     *  little sibling, sized for a 0.66-unit card. Pair with an
     *  {@code Anchor.rim} so the sparks release from the card's frame. */
    public static EffectDef menuAssignBurst(Element element) {
        Color tint = tint(element);
        return EffectDef.effect()
            .emitter(e -> e
                .burst(20, 0.05f)
                .speed(range(0.8f, 1.8f)).life(range(0.3f, 0.6f)).size(range(0.15f, 0.3f)).spread(180f)
                .textures(
                    assets.spotlightA(1), assets.spotlightA(2), assets.spotlightA(3), assets.spotlightA(4),
                    assets.spotlightA(5), assets.spotlightA(6), assets.spotlightA(7), assets.spotlightA(8))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            .build();
    }

    /** Sparse cyan motes drifting up while the staging menu is open — atmosphere,
     *  not a fountain; pair with a wide region anchor. */
    public static EffectDef menuMotes() {
        return EffectDef.effect()
            .emitter(e -> e
                .continuous(8f)
                .speed(range(0.02f, 0.1f)).life(range(2f, 4f)).size(range(0.08f, 0.16f)).spread(180f)
                .drift(0f, 0.3f, 0f)
                .fadeIn(0.3f)
                .textures(assets.star(4), assets.star(5))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .color(new Color(0.5f, 0.85f, 0.95f, 0.8f)))
            .build();
    }

    /** Chill confirm send-off — a few teal wisps rising off a locked-in slot,
     *  corrupting toward soft purple as they fade. Deliberately no flash/ring. */
    public static EffectDef menuConfirmWisp() {
        Color teal   = new Color(0.3f, 0.85f, 0.9f, 0.85f);
        Color purple = new Color(0.7f, 0.45f, 1f, 0f);
        return EffectDef.effect()
            .emitter(e -> e
                .burst(8, 0.12f)
                .speed(range(0.15f, 0.4f)).life(range(0.6f, 1.0f)).size(range(0.15f, 0.28f)).spread(50f)
                .drift(0f, 0.35f, 0f)
                .textures(assets.star(2), assets.star(6), assets.magic(4))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, teal, purple))
            .build();
    }

    /** energyMotes' lazier cousin for the staging menu's detail portrait —
     *  same element-tinted motes, drifting at a fraction of the pace. Wears the
     *  element color for its whole life (just a touch of white at spawn). */
    public static EffectDef menuElementWisps(Element element) {
        Color tint = tint(element);
        Color bright = tint.cpy().lerp(Color.WHITE, 0.25f);
        return EffectDef.effect()
            .emitter(e -> e
                .continuous(16f)
                .speed(range(0.03f, 0.12f)).life(range(0.8f, 1.4f)).size(range(0.09f, 0.2f)).spread(180f)
                .jitter(0.3f, 0.05f, 0.2f)
                .drift(0f, 0.25f, 0f)
                .textures(assets.star(4), assets.star(8))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, bright, tint))
            .build();
    }

    // ── reward-screen effects (screen-space; sized for the 3.8x4.8 reward cards) ──

    /** Card-landing burst — ring + flare glint + a spray of tinted sparks off the
     *  card frame, with a few sparkles hanging after. impact()'s celebratory cousin:
     *  all the layers, none of the smoke. */
    public static EffectDef rewardRevealBurst(Color tint) {
        return EffectDef.effect()
            .emitter(e -> e
                .burst(8, 0.15f)
                .speed(range(0.2f, 0.6f)).life(range(0.6f, 1.0f)).size(range(0.1f, 0.18f)).spread(180f)
                .drift(0f, 0.4f, 0f)
                .textures(assets.star(1), assets.star(4), assets.star(9))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            .build();
    }

    /** Livelier selected-card aura — tinted motes shimmering up the card face plus
     *  occasional arcane glints. menuElementWisps with the volume turned up. */
    public static EffectDef rewardSelectWisps(Color tint) {
        Color bright = tint.cpy().lerp(Color.WHITE, 0.35f);
        return EffectDef.effect()
            // 1. Rising motes
            .emitter(e -> e
                .continuous(26f)
                .speed(range(0.05f, 0.2f)).life(range(0.7f, 1.2f)).size(range(0.1f, 0.22f)).spread(180f)
                .jitter(0.4f, 0.1f, 0.25f)
                .drift(0f, 0.45f, 0f)
                .textures(assets.star(4), assets.star(8))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, bright, tint))
           .build();
    }

    /** Claim burst — the loudest beat on the screen, all of it on the chosen card:
     *  double ring + star flash, a fountain of sparks, a soft twirl veil, and
     *  slow-rising motes as the tail. No screen-wide flash. */
    public static EffectDef rewardConfirmBurst(Color tint) {
        Color bright = tint.cpy().lerp(Color.WHITE, 0.5f);
        return EffectDef.effect()
            // 3. Spark fountain — firework streaks up and out, gravity arcing them back.
            // Jitter spreads the launch points across the card face (the burst anchor is
            // the exact card center so the rings/flash stay put).
            .emitter(e -> e
                .burst(34, 0.08f)
                .speed(range(1.2f, 3.0f)).life(range(0.45f, 0.9f)).size(range(0.14f, 0.24f)).spread(70f)
                .jitter(1.8f, 0f, 2.2f)
                .accel(0f, -3.5f, 0f)
                .stretch(0.25f)
                .textures(
                    assets.spotlightA(1), assets.spotlightA(2), assets.spotlightA(3), assets.spotlightA(4),
                    assets.spotlightA(5), assets.spotlightA(6), assets.spotlightA(7), assets.spotlightA(8))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, tint))
            // 5. Rising tail motes
            .emitter(e -> e
                .burst(10, 0.5f)
                .speed(range(0.1f, 0.3f)).life(range(0.8f, 1.3f)).size(range(0.1f, 0.2f)).spread(60f)
                .jitter(1.1f, 0f, 1.4f)
                .drift(0f, 0.6f, 0f)
                .textures(assets.star(2), assets.star(6))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, bright, tint))
            .build();
    }

    // Reveal-ceremony timings/counts — burst windows here must match the choreography
    // delays in RewardScreen.
    public static final float REWARD_GATHER_TIME = 0.6f;
    public static final int   REWARD_GATHER_SPAWNS = 170;
    public static final int   REWARD_GATHER_GLYPHS = 10;
    /** Streaks hold until the magic circle hits peak brightness, then launch off its rim. */
    public static final float REWARD_GATHER_DELAY = 0.35f;
    public static final float REWARD_CIRCLE_RADIUS = 0.6f;

    /** Reward-screen backdrop — a magic-system void: drifting blue-white dust plus
     *  faint arcane runes rising slowly. Play over the full-screen region; builds up
     *  over the first seconds (no prewarm — the gather ceremony covers the cold start). */
    public static EffectDef rewardAmbience() {
        return EffectDef.effect()
            // 1. Dust field
            .emitter(e -> e
                .continuous(14f)
                .speed(range(0.02f, 0.12f)).life(range(2.5f, 5f)).size(range(0.05f, 0.14f)).spread(180f)
                .drift(0f, 0.12f, 0f)
                .fadeIn(0.3f)
                .textures(assets.light(1), assets.light(2), assets.light(3))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .color(new Color(0.55f, 0.7f, 1f, 0.5f)))
            // 2. Faint runes drifting up, turning almost imperceptibly
            .emitter(e -> e
                .continuous(1.2f)
                .speed(range(0.02f, 0.06f)).life(range(3f, 6f)).size(range(0.35f, 0.6f))
                .drift(0f, 0.15f, 0f)
                .spin(range(-12f, 12f)).fadeIn(0.25f)
                .textures(assets.magic(3), assets.magic(4))
                .color(new Color(0.45f, 0.65f, 1f, 0.28f)))
            .build();
    }

    /** One arm of the reveal vortex — pair with {@link Anchor#spiralIn} running outward;
     *  the spawn point does the swirling, and each star inherits its motion so it flies
     *  along the spiral path (drag reins it in) as the energy unwinds from the magic circle
     *  out to the card borders. The burst samples the entire spiral. */
    public static EffectDef rewardGatherArm(Color tint) {
        Color bright = tint.cpy().lerp(Color.WHITE, 0.4f);
        return EffectDef.effect()
            .emitter(e -> e
                .burst(REWARD_GATHER_SPAWNS, REWARD_GATHER_TIME).delay(REWARD_GATHER_DELAY)
                .speed(range(0.02f, 0.08f)).life(range(0.35f, 0.6f)).size(of(0.13f))
                .inherit(4f * REWARD_GATHER_TIME / (REWARD_GATHER_SPAWNS - 1))
                .textures(assets.star(8))
                .colorOverLife(Interpolation.linear, bright, tint))
            .build();
    }

    /** Magic circle the reveal casts from — fades in and swells to peak brightness right
     *  as the streaks launch off its rim (REWARD_GATHER_DELAY), then fades away, gone as
     *  the last few streaks leave. Pair with {@link Anchor#at} on the card center. */
    public static EffectDef rewardGatherCircle(Color tint) {
        return EffectDef.effect()
            // Pops in a beat before the streaks launch: full alpha at spawn, oversized and
            // slamming down to rest size almost instantly (exp10Out over the whole life =
            // stamp in the first ~0.1s). pow2In then drops the alpha fast — dark before the
            // last streaks finish spawning, never outliving them.
            // Two identical copies: additive stacking doubles the peak brightness.
            .emitter(e -> e
                .burst(1).delay(0.25f).speed(0f).life(0.7f).size(REWARD_CIRCLE_RADIUS * 3f)
                .alphaOverLife(Interpolation.pow2In)
                .sizeOverLife(Interpolation.exp10Out, 0.67f)
                .texture(assets.magicA(2))
                .color(tint))
            .emitter(e -> e
                .burst(1).delay(0.25f).speed(0f).life(0.7f).size(REWARD_CIRCLE_RADIUS * 3f)
                .alphaOverLife(Interpolation.pow2In)
                .sizeOverLife(Interpolation.exp10Out, 0.67f)
                .texture(assets.magicA(2))
                .color(tint))
            .build();
    }

    /** Arcane radicals riding the gather spiral — sparse rune glyphs swept toward the
     *  center among the mote arms. Single emitter by design: pair with its own
     *  {@link Anchor#spiralIn} instance. */
    public static EffectDef rewardGatherGlyphs(Color tint) {
        Color bright = tint.cpy().lerp(Color.WHITE, 0.5f);
        return EffectDef.effect()
            .emitter(e -> e
                .burst(REWARD_GATHER_GLYPHS, REWARD_GATHER_TIME).delay(REWARD_GATHER_DELAY)
                .speed(range(0.02f, 0.06f)).life(range(0.3f, 0.5f)).size(range(0.25f, 0.4f))
                .textures(assets.flare(1))
                .sizeOverLife(Interpolation.pow2In, 0.5f)
                .colorOverLife(Interpolation.linear, bright, new Color(tint.r, tint.g, tint.b, 0.6f)))
            .build();
    }

    public static EffectDef ambientDust() {
        return EffectDef.effect()
            .emitter(e -> e
                .continuous(3f)
                .speed(range(0.02f, 0.20f)).life(range(4f, 8f)).size(range(0.08f, 0.2f)).spread(180f)
                .drift(0f, 0.15f, 0f)   // gentle upward float
                .fadeIn(0.25f)          // materialize, don't pop — these live for seconds
                .texture(assets.star(5))   // dust mote
                .color(new Color(0.6f, 0.7f, 0.95f, 1f)))
            .build();
    }

    public static Color tint(Element element) {
        return switch (element) {
            case FIRE      -> new Color(1f, 0.5f, 0.15f, 1f);
            case ICE       -> new Color(0.5f, 0.85f, 1f, 1f);
            case POISON    -> new Color(0.55f, 0.9f, 0.3f, 1f);
            case LIGHTNING -> new Color(1f, 0.95f, 0.4f, 1f);
            case DARK      -> new Color(0.6f, 0.4f, 0.9f, 1f);
            case NATURE -> new Color(Color.GREEN);
            case NONE      -> new Color(Color.WHITE);
        };
    }

    /** A single primer ember, extinguished by expiry or detonation. */
    public static EffectDef combustionEmber() {
        return EffectDef.effect().emitter(e -> e.continuous(5f).followAnchor().atBody()
            .speed(.28f).spread(20f).life(.27f).size(.14f).texture(assets.star(8))
            .sizeOverLife(Interpolation.pow2In, 0f)
            .colorOverLife(Interpolation.linear, Color.GOLD, Color.SCARLET)).build();
    }

    /** Intermittent electrical sparks while stunned. */
    public static EffectDef stunStatic() {
        Color bolt = new Color(1f, 0.95f, 0.45f, 1f);
        return EffectDef.effect()
            .emitter(e -> e
                .continuous(14f)
                .followAnchor()
                .atBody()
                .jitter(0.28f, 0.35f, 0.12f)
                .speed(range(0.1f, 0.4f)).life(range(0.06f, 0.18f)).size(range(0.13f, 0.26f)).spread(180f)
                .textures(
                    assets.spark(1), assets.spark(2), assets.spark(3), assets.spark(4),
                    assets.spark(5), assets.spark(6), assets.spark(7))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, bolt))
            .build();
    }

    /** Brief downward pull when Gravity consumes a movement attempt. */
    public static EffectDef gravityStreaks() {
        Color violet = new Color(0.6f, 0.35f, 0.95f, 0.9f);
        Color deep   = new Color(0.4f, 0.2f, 0.7f, 0.9f);
        return EffectDef.effect()
            .emitter(e -> e
                .burst(7, .045f)
                .followAnchor()
                .offset(0f, 0.22f, 0f)
                .jitter(0.28f, 0.08f, 0.1f)
                .direction(0f, -1f, 0f)
                .speed(range(0.5f, 0.9f)).life(range(0.25f, 0.4f)).size(range(0.03f, 0.06f)).spread(6f)
                .stretch(0.8f)
                .textures(assets.spotlightA(2), assets.spotlightA(5), assets.spotlightA(8))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, violet, deep))
            .build();
    }

    /** Conductive discharge, one-shot on the victim's tile — the stored charge
     *  arcing out when a thunder hit detonates it. Lean read: flash -> sparks. */
    public static EffectDef conductiveZap() {
        Color bolt = new Color(1f, 0.95f, 0.45f, 1f);
        return EffectDef.effect()
            .emitter(e -> e
                .burst(1).speed(0f).life(0.1f).size(0.7f)
                .texture(assets.flare(1))
                .sizeOverLife(Interpolation.pow2Out, 1.8f)
                .color(Color.WHITE))
            .emitter(e -> e
                .burst(10)
                .speed(range(1.5f, 3f)).life(range(0.2f, 0.45f)).size(range(0.08f, 0.2f)).spread(180f)
                .drag(2f).stretch(0.7f)
                .textures(
                    assets.spark(1), assets.spark(2), assets.spark(4),
                    assets.spark(5), assets.spark(7))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, bolt))
            .build();
    }

    /** Combustion detonation, one-shot on the victim's tile. Classic explosion
     *  anatomy, hot-and-fast layers dying before cold-and-slow ones:
     *  flash -> shockwave ring -> fireball -> radial sparks -> lingering smoke. */
    public static EffectDef combustionExplosion() {
        Color orange = new Color(1f, 0.55f, 0.2f, 1f);
        Color red    = new Color(1f, 0.25f, 0.1f, 1f);
        Color smoke  = new Color(0.45f, 0.42f, 0.42f, 0.4f);
        return EffectDef.effect()
            // 1. Flash — hottest, biggest, dies first.
            .emitter(e -> e
                .burst(1).speed(0f).life(0.14f).size(1.15f)
                .texture(assets.flare(1))
                .sizeOverLife(Interpolation.pow2Out, 2.2f)
                .color(Color.WHITE))
            // 2. Shockwave ring, gone almost as fast.
            .emitter(e -> e
                .burst(1).speed(0f).life(0.29f).size(0.71f)
                .texture(assets.circle(1))
                .sizeOverLife(Interpolation.pow2Out, 3f)
                .colorOverLife(Interpolation.linear, Color.WHITE, orange))
            // 3. Fireball — flame mass shoved outward, easing as it cools.
            .emitter(e -> e
                .burst(10, 0.03f)
                .speed(range(1.15f, 2.25f)).life(range(0.25f, 0.45f)).size(range(0.38f, 0.6f)).spread(180f)
                .jitter(0.1f, 0.15f, 0.1f)
                .drag(2f)
                .textures(
                    assets.flame(1), assets.flame(2), assets.flame(3),
                    assets.flame(4), assets.flame(5), assets.flame(6))
                .sizeOverLife(Interpolation.pow2Out, 1.7f)
                .colorOverLife(Interpolation.pow2In, orange, red))
            // 4. Sparks — fast stretched debris cooling white -> orange.
            .emitter(e -> e
                .burst(14)
                .speed(range(1.8f, 3.5f)).life(range(0.3f, 0.6f)).size(range(0.08f, 0.18f)).spread(180f)
                .drag(2.5f).stretch(0.6f)
                .textures(assets.spark(1), assets.spark(3), assets.spark(5), assets.spark(7))
                .sizeOverLife(Interpolation.pow2In, 0f)
                .colorOverLife(Interpolation.linear, Color.WHITE, orange))
            // 5. Smoke — the cold slow tail of the read.
            .emitter(e -> e
                .burst(4, 0.1f)
                .speed(range(0.15f, 0.4f)).life(range(0.8f, 1.3f)).size(range(0.35f, 0.6f)).spread(180f)
                .drift(0f, 0.25f, 0f)
                .spin(range(-40f, 40f)).fadeIn(0.15f)
                .alphaBlend()
                .texturesOverLife(
                    assets.smoke(1), assets.smoke(3), assets.smoke(5), assets.smoke(7), assets.smoke(9))
                .sizeOverLife(Interpolation.pow2Out, 1.6f)
                .colorOverLife(Interpolation.linear, smoke, new Color(smoke.r, smoke.g, smoke.b, 0f)))
            .build();
    }

    /** Short violet bubbles on a resolved poison tick. */
    public static EffectDef poisonBubbles() {
        Color bright = new Color(0.86f, 0.45f, 1f, 0.9f);
        Color murk   = new Color(0.48f, 0.09f, 0.78f, 0f);
        return EffectDef.effect()
            .emitter(e -> e
                .burst(6, .035f)
                .followAnchor()
                .speed(range(0.05f, 0.15f)).life(range(.16f, .26f)).size(range(0.06f, 0.14f)).spread(20f)
                .atBody()
                .jitter(0.25f, 0.35f, 0.1f)
                .drift(0f, 0.45f, 0f)
                .alphaBlend()
                .textures(assets.circleA(1))
                .sizeOverLife(Interpolation.pow2Out, 1.6f)
                .colorOverLife(Interpolation.linear, bright, murk))
            .build();
    }

    /** Teal spores swirling up a body digesting them into mana. Same read as
     *  poisonBubbles but unmistakably not poison. Continuous while driven. */
    public static EffectDef metabolizeSpores() {
        Color bright = new Color(0.3f, 0.95f, 0.85f, 0.9f);
        Color murk   = new Color(0.15f, 0.5f, 0.5f, 0f);
        return EffectDef.effect()
            .emitter(e -> e
                .continuous(6f)
                .followAnchor()
                .speed(range(0.05f, 0.15f)).life(range(0.6f, 1.0f)).size(range(0.06f, 0.14f)).spread(20f)
                .atBody()
                .jitter(0.25f, 0.35f, 0.1f)
                .drift(0f, 0.45f, 0f)
                .alphaBlend()
                .textures(assets.circleA(1))
                .sizeOverLife(Interpolation.pow2Out, 1.6f)
                .colorOverLife(Interpolation.linear, bright, murk))
            .build();
    }
}
