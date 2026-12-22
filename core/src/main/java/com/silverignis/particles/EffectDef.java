package com.silverignis.particles;

import com.badlogic.gdx.utils.Array;

import java.util.function.Consumer;


public class EffectDef {

    private final EmitterSpec[] specs;

    private final boolean fixed;

    private EffectDef(EmitterSpec[] specs, boolean fixed) {
        this.specs = specs;
        this.fixed = fixed;
    }

    public static Builder effect(){ return new Builder(); }

    public EmitterHandle play(ParticleEngine engine, Anchor anchor, Drive drive, Channel channel) {
        Emitter[] made = new Emitter[specs.length];
        for(int i = 0; i < specs.length; i++){
            made[i] = new Emitter(specs[i], anchor, drive, channel, fixed);
        }
        for (Emitter emitter : made) engine.add(emitter);
        return new EmitterHandle(made);
    }

    public EmitterHandle play(ParticleEngine engine, Anchor anchor, Channel channel) { return play(engine, anchor, Drive.FULL, channel); }

    public static final class Builder {
        private final Array<EmitterSpec> specs = new Array<>(false, 4);

        private boolean fixed;

        /** Advance with the battle simulation so a fast-moving source is sampled every tick. */
        public Builder fixedStep() { fixed = true; return this; }

        public Builder emitter(Consumer<EmitterSpec.Builder> cfg) {
            EmitterSpec.Builder b = new EmitterSpec.Builder();
            cfg.accept(b);
            specs.add(b.build());
            return this;
        }

        public EffectDef build() { return new EffectDef(specs.toArray(EmitterSpec[]::new), fixed);}
    }
}
