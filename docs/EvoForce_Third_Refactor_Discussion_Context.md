# EvoForce — Context for the Third Combat Refactor

> **Purpose:** A handoff note to continue an architectural discussion with another AI. This is **not a finalized design document or implementation plan**. Challenge assumptions, examine the current local code, and work through the unresolved choices collaboratively.

## Where the project stands

EvoForce is a Java/libGDX grid-based action roguelite with shape-based skills (Strike, Projectile, Beam, Aura, Zone), a `Combatant` abstraction, `Caster`, `CombatSystem`, `SkillInstance`, `StatusContainer`, and `AnimController`.

Two refactors have already been completed **locally**:
1. **Event-driven input:** ordered input events grouped into one `InputFrame` per gameplay update/simulation tick.
2. **Fixed 60 Hz simulation:** gameplay has a consistent tick separate from rendering.

The connected GitHub branch inspected in earlier discussions still showed pre-refactor code, so **inspect the current local repository rather than assuming those old files are up to date**.

The **third update** being planned is a unified **combat action lifecycle and action-permission system**, inspired by fighting games. The aim is to support explicit startup/active/recovery timing now, with hitstun, links, cancels, combos, and gameplay input buffering later.

## Decisions and strong preferences so far

- **`ActionController` belongs directly to each `Combatant`**, not inside `Caster`. Player and enemies both have one.
- **Replace the existing temporary `InputLock`** with `ActionController` responsibilities, instead of maintaining competing sources of action locks.
- **Consolidate action eligibility in `ActionController`.** Existing statuses already expose `blocksMovement()`, `blocksAttack()`, and `blocksCasting()`; do not reinvent those effects. `StatusContainer` should still own status lifecycles, stacks, durations, and status-specific predicates. `ActionController` combines those with action-phase restrictions. The existing `consumeMoveAttempt()` is *stateful*, unlike a read-only permission check, and should be handled deliberately.
- **Common action lifecycle:** `STARTUP → ACTIVE → RECOVERY`; **Neutral** means there is no committed action. The three phases are universal, but **durations and blocked capabilities are configurable per action/skill**, including potentially zero-duration phases.
- **One authoritative action timeline**, measured in integer **simulation frames** at 60 Hz. No competing timers should decide when a caster's startup, active, or recovery ends.
- Distinguish immutable **action configuration/timing** from the runtime **current action** and its controller. Skill definitions can reference action timing; avoid creating a huge independent move system unnecessarily.
- **Do not make the animation authoritative for hits or recovery.** Action timing determines when gameplay effects and action permissions change.
- **Prefer creating an action-driven `SkillInstance` when the action begins**, so it can participate in startup behavior (e.g., windup movement, beam charging), rather than waiting until ACTIVE to instantiate it. The instance responds to action phase changes and/or phase ticks; it doesn't independently advance the caster's lifecycle.
- A skill effect may **outlive the caster's action**. A launched projectile or lingering zone continues on its own simulation lifetime after the caster enters recovery or neutral. Likewise, visuals can finish independently.
- **Reuse generic character animation assets** across many skills, especially skills of the same shape. A fast beam and slow beam should be able to use the same charging animation despite different startup commitment.
- **Looping animations are increasingly favored over stretching** for reusable charging/channeling/sustained poses. Stretching a short sprite clip across a long startup could look unnatural. A promising pattern is **Intro → Loop → Release**, with the loop running at a natural speed until the authoritative action enters ACTIVE. Some actions still need play-once or play-and-hold behaviors; not everything should loop.
- Keep the **initial implementation focused**. Hitstun, combo tracking, cancels, and gameplay input buffering can follow after the action lifecycle is reliable.

## Existing implementation details that matter

In the older repository version reviewed:

- `Combatant` provides `canAct()`, `canStartAttack()`, `canStartCast()`, and `canUse(skill)`, with eligibility spread across combatant methods, `MovementSystem`, and statuses.
- `MovementSystem.tryGridStep()` separately checks input lock, `StatusContainer.blocksMovement()`, and `consumeMoveAttempt()`.
- `Caster` owns `InputLock`; some skill instances acquire/release it to restrict voluntary actions while controlling the character.
- `StatusContainer` aggregates status-provided movement/attack/casting restrictions. Stun and Freeze already use these hooks. Statuses also implement behavior unrelated to action restrictions.
- `StrikeInstance` independently runs WINDUP → ACTIVE → RECOVERY timers, dashes/teleports the caster, applies its hit, and returns the caster. This is the **prime candidate for eliminating duplicate action timing**.
- `ProjectileInstance` owns independent travel/collision and should continue doing so after launch.
- `AnimController` has `IDLE`, `MOVE`, `ATTACK`, `CAST`, `HURT`, and `DEATH` poses, animation priorities, non-looping clip locks, and its own playback time. It is already separated from authoritative grid position. Its **pose/clip completion should not grant or deny gameplay actions** once `ActionController` owns action timing.
- `CombatSystem` is the main casting/spawning pipeline; staged/loaded skills can resolve several skills as a coordinated burst. A one-action-per-combatant rule must **not accidentally break burst behavior**. Exact handling remains undecided.

## The central architectural problem to solve next

**How should one action timeline coordinate skill execution, character animation, and skill visuals without overengineering it?**

A simple mental model:

```text
Combatant.ActionController
  └─ current action: phase + elapsed/remaining simulation frames
          ├─ SkillInstance observes phase boundaries / active ticks
          │    └─ performs gameplay and triggers VFX when appropriate
          └─ AnimController presents a reusable clip appropriate to the phase
               └─ intro / natural-speed loop / release where appropriate
```

The action clock owns combat timing. Character animation may use its **own presentation playback clock for loops**, but that clock must **never control when ACTIVE starts, when damage applies, or when recovery ends**. The loop should be able to stop on a phase boundary, ideally without visually jarring jumps. For action-aligned animations where precise synchronization matters, sampling action progress may still be useful. Independent world effects retain their own lifetimes.

## Open questions — discussion should start here

1. **Smallest viable integration API:** Does an action-driven `SkillInstance` need callbacks such as phase-enter / phase-tick / interrupted, or can an even simpler direct contract work? Which layer invokes it and with what context?
2. **Animation control:** How does `AnimController` switch from reusable startup intro/loop to release and recovery? Should profiles be generic per action category/shape, with optional overrides per skill? How are smooth transitions handled if a loop is interrupted mid-cycle?
3. **Short startups:** If a generic charging intro takes longer than a skill's startup, do we shorten/skip it, use a shorter variant, or set a minimum supported animation length? Avoid allowing animation length to silently change gameplay timing.
4. **What an ACTIVE phase means for different shapes:** One-time Strike impact, projectile launch, sustained Beam ticks, lingering Aura/Zone effects. Identify what follows the caster's action versus what runs independently.
5. **Movement ownership:** How are action-specific forced dashes/returns coordinated with `MovementSystem`, while voluntary movement remains subject to restrictions?
6. **Exact frame boundaries:** When is an action considered started, when do phase-enter events fire, how do zero-duration phases work, and what happens when the action is interrupted during a tick?
7. **Staged skill bursts:** Should one action represent a multi-skill burst while the burst spawns child skill instances? Preserve current semantics first.
8. **Animation priorities and reactions:** How should existing hurt/death animation priority and clip-lock behavior interact with authoritative actions and future hitstun?

## Suggested direction for the next conversation

Inspect the **latest local** `Combatant`, `ActionController` (if already started), `CombatSystem`, `SkillInstance`, `StrikeInstance`, `AnimController`, and animation assets. Then work through **one concrete Strike and one Beam** from input request → startup animation → phase transitions → gameplay effects → recovery → neutral. Compare a fast and a slow startup reusing the **same looping charging animation**. Keep solutions as small as possible and distinguish settled decisions from proposals.
