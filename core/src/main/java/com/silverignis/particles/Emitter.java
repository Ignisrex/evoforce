package com.silverignis.particles;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.silverignis.render.RenderContext;
import com.silverignis.render.RenderLayer;
import com.silverignis.render.SceneRenderable;

import java.util.Random;

public final class Emitter implements SceneRenderable {

    private final EmitterSpec spec;
    final boolean fixed;
    private Anchor anchor;
    private EmissionPath path;
    private Drive drive;
    private Random random;
    private float timeScale = 1;
    private float previousU, currentU;
    private final Vector3 position = new Vector3();
    private final Vector3 inherited = new Vector3();

    private final Array<Particle> live = new Array<>(false, 64);
    private final Vector3 scratch = new Vector3();
    private final Vector3 lastAnchor = new Vector3();
    private boolean hasLastAnchor;

    private ParticleEngine engine;   // set on add(); owns the pool + the draw routine

    private float accumulator;
    private float delayLeft;
    private int emitted;
    private int spawned;
    private boolean stopped;

    private float depth;
    private final Channel channel;

    public Emitter(EmitterSpec spec, Anchor anchor, Drive drive, Channel channel) {
        this(spec, anchor, drive, channel, false);
    }

    Emitter(EmitterSpec spec, Anchor anchor, Drive drive, Channel channel, boolean fixed) {
        this.anchor = anchor;
        this.spec = spec;
        this.drive = drive;
        this.channel = channel;
        this.fixed = fixed;
        this.delayLeft = spec.delay;
        if (anchor instanceof EmissionPath curve) {
            if (spec.follow || curve.isBurst() != (spec.mode == EmitterSpec.Mode.BURST)) {
                throw new IllegalArgumentException("Path requires detached particles and a compatible schedule");
            }
            path = curve;
            currentU = path.progress();
            path.sample(currentU, position);
        } else anchor.point(position);
        depth = position.z;
    }

    void bind(ParticleEngine engine) {
        this.engine = engine;
        random = engine.random(fixed);
    }

    void resetMotion() {
        hasLastAnchor = false;
        if (path != null && !path.isBurst()) currentU = path.progress();
    }

    void timeScale(float scale) {
        if (stopped) return;
        if (timeScale == 0 && scale > 0) resetMotion();
        timeScale = scale;
    }

    public void stop() {
        stopped = true;
        timeScale = 1f;
        drive = null;
        path = null;
        if (!spec.follow) anchor = null;
    }

    public boolean update(float dt) {
        if (!(dt > 0) || !Float.isFinite(dt) || timeScale == 0) return stopped && live.size == 0;
        float elapsed = dt * timeScale;
        if (!stopped && delayLeft > 0f) {
            delayLeft = Math.max(0, delayLeft - elapsed);
            resetMotion();
        } else if (!stopped && (spec.mode == EmitterSpec.Mode.CONTINUOUS || emitted < spec.count)) {
            spawn(elapsed, dt);
        }
        dt = elapsed;
        for(int i = live.size - 1; i>= 0; i--){
            Particle p = live.get(i);
            p.age += dt;
            if(p.age >= p.life) engine.free(live.removeIndex(i));
            else {
                p.vel.add(spec.accelX * dt, spec.accelY * dt, spec.accelZ * dt);
                if (spec.wander > 0f) {
                    float w = spec.wander * dt;   // ponytail: dt-scaled random walk, eyeball-tuned, not framerate-exact
                    p.vel.add(range(-w, w), range(-w, w), range(-w, w));
                }
                if (spec.drag > 0f) p.vel.scl(Math.max(0f, 1f - spec.drag * dt));
                p.pos.mulAdd(p.vel, dt);
                p.rot += p.spin * dt;
            }
        }
        boolean doneSpawning = stopped || (spec.mode == EmitterSpec.Mode.BURST && emitted >= spec.count);
        return  doneSpawning && live.size == 0;
    }

    private void spawn(float dt, float realDelta) {
        boolean sweep = path != null && !path.isBurst();
        if (sweep) {
            sampleMotion(realDelta);
            if (currentU == previousU) {
                if (currentU >= 1f) stop();
                return;
            }
        }
        int n;
        if(spec.mode == EmitterSpec.Mode.CONTINUOUS) {
            accumulator += spec.rate * drive.value() * dt;
            n = (int) accumulator;
            accumulator -= n;
        }else if (spec.window <= 0f) {
            n = spec.count - emitted;
            emitted = spec.count;
        }else {
            accumulator += spec.count * (dt / spec.window);
            n = Math.min((int) accumulator, spec.count -emitted);
            accumulator -= n;
            emitted += n;
        }
        // Sample even on ticks with no births. Sparse emitters inherit the latest velocity.
        if (!spec.follow && !sweep) sampleMotion(path != null ? dt : realDelta);
        for (int i = 0; i < n; i++) {
            float fraction = (i + .5f) / n;
            spawnOne(fraction);
        }
        if (sweep && currentU >= 1f) stop();
    }

    private void sampleMotion(float dt) {
        if (path == null) {
            anchor.point(position);
        } else {
            previousU = currentU;
            currentU = path.isBurst() ? Math.min(1f, (emitted + accumulator) / spec.count) : path.progress();
            path.sample(currentU, position);
        }
        inherited.setZero();
        if (hasLastAnchor) {
            if (position.dst2(lastAnchor) > spec.teleportDistance * spec.teleportDistance) {
                previousU = currentU;
            } else if (spec.inherit != 0f) {
                inherited.set(position).sub(lastAnchor).scl(spec.inherit / dt);
            }
        }
        lastAnchor.set(position);
        hasLastAnchor = true;
        depth = position.z;
    }

    private float range(float min, float max) { return min + (max - min) * random.nextFloat(); }

    private void spawnOne(float fraction) {
        float burstT = (spec.mode == EmitterSpec.Mode.BURST && spec.count > 1)
            ? Math.min(spawned / (spec.count - 1f), 1f) : 1f;
        if (spec.follow) scratch.setZero();
        else if (path != null) {
            float u = path.isBurst() ? burstT : MathUtils.lerp(previousU, currentU, fraction);
            path.sample(u, scratch);
        } else {
            scratch.set(position);
            anchor.scatter(scratch, random);
        }
        scratch.add(spec.offsetX, spec.offsetY, spec.offsetZ);
        if (spec.jitterX != 0f || spec.jitterY != 0f || spec.jitterZ != 0f) {
            scratch.add(
                range(-spec.jitterX, spec.jitterX),
                range(-spec.jitterY, spec.jitterY),
                range(-spec.jitterZ, spec.jitterZ));
        }
        float sp = spec.speed.sample(random);
        float polar = range(-spec.spreadDeg, spec.spreadDeg) * MathUtils.degRad; //tilt off +Y
        float az = range(0f, MathUtils.PI2);
        float horiz = sp * MathUtils.sin(polar);
        Particle p = engine.obtain();
        p.pos.set(scratch);
        p.vel.set(
            horiz * MathUtils.cos(az),
            sp * MathUtils.cos(polar),
            horiz * MathUtils.sin(az));
        if (spec.dirRot != null) spec.dirRot.transform(p.vel);
        p.vel.add(spec.driftX, spec.driftY, spec.driftZ).add(inherited);

        p.age = 0f;
        p.life = spec.life.sample(random);
        p.rot = spec.rotation.sample(random);
        p.spin = spec.spin.sample(random);
        p.texIndex = spec.clips.length > 1 ? random.nextInt(spec.clips.length) : 0;

        spawned++;
        p.sizeFrom = spec.size.sample(random)
            * (spec.sizeBurstStart + (1f - spec.sizeBurstStart) * burstT);
        p.sizeEndScale = spec.sizeEndScale;
        p.sizeInterp = spec.sizeInterp;


        p.colorFrom.set(spec.colorFrom);
        p.colorTo.set(spec.colorTo);
        p.colorInterp = spec.colorInterp;

        live.add(p);
    }

    // Package-local inspection only. The pool can reclaim the particle on the next update.
    Particle particle(int index) { return live.get(index); }

    public int liveCount() { return live.size; }
    public float depth() { return depth; }
    public Channel channel() { return channel; }

    void clear() {
        for (Particle p : live) engine.free(p);
        live.clear();
    }

    @Override
    public RenderLayer layer() {
        return RenderLayer.BILLBOARD;
    }

    private Vector3 base() {
        if (spec.follow) anchor.point(scratch);
        else scratch.setZero();
        return scratch;
    }

    void collect(ParticleFrame frame) {
        if (live.size == 0) return;
        Vector3 offset = base();
        for (int i = 0; i < live.size; i++) frame.add(live.get(i), spec, offset);
    }

    @Override public void render(RenderContext rc) {
        engine.draw(live, spec, base(), rc);
    }
}
