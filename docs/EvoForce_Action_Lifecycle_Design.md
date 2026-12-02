# EvoForce — Action Lifecycle Design (third combat refactor)

Status: implemented. Sections marked *As built* record where the code differs from the original design. Follows the event-driven input and fixed 60 Hz tick refactors.
Supersedes the open questions in `EvoForce_Third_Refactor_Discussion_Context.md`.

## Intent

Apply fighting-game structure to EvoForce combat: every skill use is a committed **action** with
startup, active and recovery frames, counted on one authoritative clock per combatant.

Why:

- **Varied skills.** Each skill defines its own frame data, so two strikes can feel different.
- **Reusable animation.** A few generic clips per pose family must fit any frame data. No per-skill
  character animation.
- **A base for combat options.** Cancels, links, interrupts, hitstun and input buffering all need one
  place that knows what a combatant is doing and what it may do next.

## Goals

1. `Skill` carries frame data (startup / active / recovery, integer frames at 60 Hz).
2. Each `Combatant` owns an `ActionController`: the single authority on its current action and on
   whether it may move, attack or cast.
3. `InputLock` is deleted; the controller replaces it.
4. Skill instances follow the action clock while they need it and run on their own clock afterwards.
5. A loaded burst is a chain: each skill cancels the previous skill's recovery.
6. Character poses are driven from the action phase, using reusable windup/release clips.
7. With default frame data, combat feels the same as today, except where listed under
   *Behaviour changes*.

## Non-goals (v1)

Hitstun, manual cancels, links, input buffering, combo counters, per-phase permission flags
(for example "may move during recovery"), and drawing the new animation strips.

## Anti-goals

- Animation length must never change gameplay timing. Poses read the action; nothing reads the pose.
- No second timer may decide when a caster's startup, active or recovery ends.
- No general "move system" separate from skills. Frame data lives on `Skill`.

## Approaches considered

| | Approach | Trade-off |
|---|---|---|
| **A (chosen)** | Controller owns the clock; the instance is created at action start and reads the action each tick. | One clock, cancels and interrupts live in one place. Strike and Beam are rewritten. |
| B | Instance keeps the clock; the controller only reports its phase. | Smallest diff, but a projectile's lifetime is not the caster's commitment, so two clocks appear anyway, and every cancel has to reach into an instance. |
| C | Split into Action (caster commitment) and Effect (world object spawned at ACTIVE). | Cleanest model, but startup behaviour (beam charge, strike dash-out) loses its home and all five shapes plus every visual are reworked. |

A was picked because it gives one clock and one gate without restructuring the shapes that already
work.

## Design

### Frame data

```java
public record FrameData(int startup, int active, int recovery) { }   // active >= 1, others >= 0
```

`Skill.builder().frames(s, a, r)` is optional. `Skill.getFrames()` returns the override or the
shape default:

| Shape | Default | Reproduces |
|---|---|---|
| Strike | 6 / 12 / 6 | today's 0.10 s dash, 0.20 s hit, 0.10 s return |
| Beam | 12 / 42 / 0 | today's 0.20 s charge, 0.70 s fire; the fade is the beam's own |
| Projectile, Lob, Aura, Zone | none (`getFrames()` is `null`) | today's fire-and-keep-moving |

`FrameData` rejects `active < 1`.

*As built:* a skill with no frame data is **uncommitted**: it begins no action. A 1-frame default
action would have dropped a same-frame second press and the move right after a shot.

### Action

```java
public final class Action {
    public enum Phase { STARTUP, ACTIVE, RECOVERY, DONE }
    public static final Action FREE;        // DONE, not interrupted: for instances with no caster action

    public Phase   phase();
    public int     frame();                 // frame within the current phase, from 0
    public float   progress();              // frame / phase length, for visuals
    public boolean reached(Phase p);        // phase is p or later
    public boolean interrupted();           // ended early by something other than its own clock or a chain
}
```

Only `ActionController` mutates an `Action`.

### ActionController

Lives in `components`, one per `Combatant` (`Combatant.getActionController()`), for player and
enemies alike. It replaces `Caster.getInputLock()` and `Combatant.isInputLocked()`.

```java
Action  begin(FrameData frames, ActionPose pose);   // starts the action, returns the handle
void    advance();              // one sim frame; called once per tick by Encounter
void    interrupt();            // current action -> DONE, interrupted = true
boolean isNeutral();
boolean canChain();             // neutral, or current action is past ACTIVE
```

- **Committed means fully committed.** While an action is in any phase, movement, basic attack and
  casting are refused.
- *As built:* the gates stay on `Combatant`. `canAct()` is `isAlive() && isNeutral()`, and
  `canMove / canStartAttack / canStartCast` add the status checks. The controller is a pure
  timeline with no dependencies, which is what makes it unit-testable.
  `MovementSystem.tryGridStep` asks `canMove()` and then still calls `consumeMoveAttempt()` last,
  because that call has a side effect.
- `begin` on a controller whose action is past ACTIVE ends the old action normally (`DONE`, not
  interrupted). That is the chain.
- Zero-length phases are skipped: a skill with startup 0 begins in ACTIVE.

### Tick order

Every instance must see every frame of its action exactly once, including frame 0.

*As built* (this replaces the original "fresh" flag, which made every action one frame longer
for input):

1. Input (`PlayState.input`) and enemy AI may `begin` actions.
2. Statuses, panels.
3. `CombatSystem.update`: the chain step, then all instances, then clashes and pruning.
4. `Encounter.advanceAction` for every combatant, **last**: interrupt if dead, drive the pose,
   `advance`.

Instances look, then the clock advances. A 24-frame action is seen on ticks 1 to 24 and input is
free on tick 25. The chain step runs before the instance pass, so a new link is ticked at frame 0
on the tick it begins and costs no extra frame.

### How instances follow the action

`SkillInstance` gets an `action` field, default `Action.FREE`, set by `CombatSystem.spawn` through
a setter (the same pattern as `setCastInfo` and `setPanelBoost`). Constructors and the
`.instance(X::new)` factories keep their signatures.

Instances poll; there are no callbacks. Two rules:

- Check `interrupted()` first.
- Ask `reached(X)`, never "is this frame 0 of X", because zero-length phases are skipped.

Letting go is not a step. An instance simply stops reading the action.

| Shape | Follows the action | Then |
|---|---|---|
| Strike | whole life. First tick: dash out. ACTIVE: hitbox live. Last ACTIVE frame: return home (so a chained strike snapshots the right origin). DONE: finish. Interrupted or caster dead: return home, finish. | nothing |
| Beam | STARTUP: charge. ACTIVE: row live. Left ACTIVE or interrupted during ACTIVE: start fade. Interrupted during STARTUP: finish. | 15-frame fade on its own counter |
| Projectile, Lob | until `reached(ACTIVE)`: wait. Interrupted before that: finish without launching. | existing flight code, unchanged |
| Aura, Zone | until `reached(ACTIVE)`: wait. Interrupted before that: finish. | existing expand / hold / fade code, unchanged |

Synthetic instances (the lob's landing cloud) keep `Action.FREE` and behave as today.

Strike and Beam lose their float phase timers and constants. Their `visualState.phase` mirrors the
action phase and `phaseProgress` comes from `action.progress()`. `Action.Phase` is the caster's
commitment; the existing `skills.visuals.Phase` remains the effect's phase, set by the instance.

### What ACTIVE means

The hitbox is live on **every** active frame and hits each target **once**.

- Strike keeps an already-hit set and re-checks its tiles each active tick through
  `Combatant.hittableAt`, so the mid-step dodge still counts.
- Beam does the same over its row (replacing the single `hitApplied` instant). Once-only work
  goes in `BeamInstance.onFire(ctx)`, called on the first active frame (`FlameTorrent` ignites
  panels there; with the row live on every frame it would otherwise run 42 times).
- A waiting instance (`launchOnActive()`) fires no trigger, draws nothing, and is skipped by
  clashes and tile glow until it launches.
- Projectile and Lob launch on the first active frame. Aura and Zone apply or appear on it.

### Bursts are chains

- `CombatSystem` keeps a pending queue per combatant. `resolveLoadedSkills` fills it instead of
  casting everything at once.
- Chain step, each tick before the instance pass: for each combatant with a non-empty queue who
  is alive, `canChain()` and not `blocksCasting()`, cast the next entry through the normal `cast`
  path with its `CastInfo`. It loops, so uncommitted skills fire together as a volley.
- A frozen or silenced caster's queue waits; it is not lost.
- The staging menu cannot open while a chain is pending (a pending skill is in no slot and not
  yet on cooldown, so the hand could deal it).
- Cooldown (`Caster.onUsed`) and `ON_SKILL_RESOLVED` therefore fire as each skill begins.
- Only the last skill in a chain pays recovery.
- The queue is cleared on death and in `finishAll`.

What happens to unfired skills when a chain is interrupted was deferred to the hitstun work.
*Resolved in `EvoForce_Hitstun_Links_Design.md`:* they are dropped. That update also gives
every shape frame data (no uncommitted casts, no volley) and moves the strike's return home to
the combo anchor.

### Animation

The controller is the only thing that sets poses during an action.

- `AnimState.ATTACK` and `CAST` are replaced by four states: `ATTACK_WINDUP`, `ATTACK_RELEASE`,
  `CAST_WINDUP`, `CAST_RELEASE`. Family by shape: ATTACK for Strike, Projectile, Lob; CAST for Beam,
  Aura, Zone.

| Action phase | Clip | Why it fits any frame data |
|---|---|---|
| STARTUP | windup, looping at its natural speed | cut wherever startup ends |
| ACTIVE | release, played once | starts exactly on the first active frame |
| RECOVERY | release, last frame held | holds until neutral |
| ends | idle | |

- *As built:* the pose family rides on the `Action` (`ActionPose`, from `Skill.getPose()`), and
  `Encounter.advanceAction` is the driver, so the controller stays free of animation code.
- The driver asserts the pose for the phase every tick. `AnimController` ignores a request for
  the state it is already in, so playback is not restarted. This also restores the action pose
  after a HURT flash ends.
- HURT and DEATH keep their priority and still override the pose. They do not affect the action.
- An uncommitted cast plays the release clip once and returns to idle.
- Known limits: an uncommitted cast fired while the release is already showing does not restart
  it, and a hurt flash during a held release replays the release afterwards.
- All `vs.pose.enterCast()/enterAttack()/enterIdle()` calls are removed from the `SkillVisual`s.
- `AnimSet` already falls back to IDLE for a missing clip, and no ATTACK or CAST strips exist
  today, so the game looks the same until the four strips per monster are drawn.
- No intro clip and no stretching in v1. A hard cut on the phase boundary is accepted.

### Death and battle end

A combatant's death interrupts its action and clears its chain. `Encounter.finish` interrupts every controller.

## Behaviour changes (intended)

1. Strike and Beam can hit a target that enters their area late in the active window.
2. A released burst plays in sequence, takes real time, and skips recovery between skills.
3. Beam: the caster is committed for the same span as today (charge + fire), now expressed as frames.
4. Two loaded strikes no longer run on top of each other.

Everything else should play as before on default frame data.

## Left to the builder

- Exact class and package placement beyond what is named here.
- How `ActionController` reaches the `AnimController` and `StatusContainer` (constructor
  references are fine).
- Whether Strike/Beam fold shared "follow the action" code into `SkillInstance`.
- The nine catalog subclasses (`ArcBolt`, `FlameTorrent`, `IceBeam`, `SeedBomb`, `SporeDraught`,
  `ToxicSpine`, `UmbralWave`, `VerdantFang`, `VoltLance`) override shape
  hooks. Each must be checked against the rewritten Strike and Beam.
- `EnemyAi` needed no change: it already routes through `Combatant`'s gates.

## Verification

- `ActionControllerTest` (JUnit, alongside `FixedStepClockTest`): phase progression, zero-length
  phases, every frame seen once, `interrupt`, and `canChain`.
- Manual: strike and beam timing unchanged on defaults; projectiles still fire while moving; a
  three-skill burst chains; a skill with custom `.frames(...)` visibly differs.

## Docs to update with the code

`SPEC.md` and `CLAUDE.md`: the `InputLock` paragraph, the "three separate action gates" paragraph,
the skill execution paragraph, and the animation paragraph.
