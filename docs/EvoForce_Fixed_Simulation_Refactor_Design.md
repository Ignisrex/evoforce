# EvoForce — Fixed-Timestep Combat Simulation Refactor

**Status:** Proposed architecture  
**Scope:** Combat simulation timing and simulation/presentation boundaries  
**Target runtime:** Java / libGDX  
**Target simulation rate:** 60 updates per second (60 Hz)  
**Prerequisite:** Event-driven input refactor with ordered, immutable `InputFrame` objects  
**Out of scope:** Overworld movement architecture; gameplay action buffering; combo, cancel, and hitstun rules; multiplayer networking and rollback implementation

---

## 1. Purpose

EvoForce currently advances combat using the variable `delta` supplied to `GameScreen.render(float delta)`. Gameplay durations are expressed in seconds, but the **number and spacing of gameplay updates still depend on rendering performance**.

This refactor introduces a **fixed-timestep combat simulation**: combat advances in discrete, consistently sized steps of **1/60 second**, while the game continues to render as often as the display and hardware permit.

The change establishes a stable timing foundation for future fighting-game-style combat mechanics, tests and replays, and potentially rollback netcode. It is primarily an architectural change, not an immediate change to combat balance or visual style.

The design intentionally focuses on **combat**. The long-term overworld format is not a consideration for this work.

## 2. Goals and non-goals

### Goals

1. Run authoritative combat state changes at a fixed 60 Hz, independently of rendering frame rate.
2. Ensure each completed simulation tick uses the same timestep and has a monotonically increasing simulation-frame index.
3. Integrate the previously designed `InputFrame` pipeline so that each simulation tick consumes exactly one frame of player inputs.
4. Preserve current gameplay behavior and system update order during migration.
5. Separate authoritative simulation responsibilities from rendering, interpolation, UI, and visual-effects responsibilities.
6. Handle skill-selection pauses, application focus changes, and screen transitions without accumulating stale combat time.
7. Provide explicit policies for frame stalls, tick catch-up, and input delivery.
8. Make subsequent combat mechanics expressible in discrete frames without adding those mechanics as part of this refactor.
9. Establish clear validation criteria across different rendering frame rates.

### Non-goals

- Implementing new startup, active, recovery, hitstun, invulnerability, cancels, or combo mechanics.
- Adding a gameplay action buffer that retries moves rejected during recovery.
- Introducing local multiplayer, networking, prediction, or rollback state restoration.
- Guaranteeing cross-platform deterministic simulation as a consequence of fixed timestep alone.
- Rewriting the overworld, reward flow, or skill-selection user interface.
- Replacing all second-based timers with integer-frame timers in the same change.
- Rebuilding every particle, animation, or shader implementation before the clock can be introduced.

## 3. Current architecture and timing dependencies

The current combat screen is orchestrated from `GameScreen.render(delta)`:

```text
GameScreen.render(variable delta)
  ├─ input / current state input handling
  ├─ currentState.update(variable delta)
  └─ currentState.render(...), HUD / Stage updates
```

When `PlayState` is active, its update advances `Encounter.tick(delta)` and then updates battlefield decoration, particles, combatant status effects, the environment, and battle-over handling.

`Encounter.tick(delta)` already establishes a meaningful **load-bearing update order**:

1. Player update.
2. Enemy updates.
3. Mana regeneration and staged-skill time.
4. Enemy AI decisions.
5. Status effects.
6. Panel effects.
7. Active skill / combat-system update.

This existing orchestration is a strong foundation. The refactor should preserve the order rather than distributing these operations across unrelated clocks.

### Existing areas of coupling

| Current component | Relevant behavior | Architectural implication |
|---|---|---|
| `GameScreen` | Calls input, update, and render once per rendered frame | Needs a fixed simulation scheduler while retaining per-render presentation |
| `PlayState` | Combines `Encounter.tick`, VFX updates, environment updates, and outcome handling | Needs an explicit simulation/presentation separation |
| `Encounter` | Coordinates combat systems in a specific order | Should remain the central authoritative tick entry point |
| `CombatSystem` | Advances active `SkillInstance` objects, resolves projectile clashes, and removes finished instances | Remains fixed-ticked, but cleanup and visual lifetime require attention |
| `SkillInstance` | Advances unresolved gameplay **and** visual clocks; fires particle triggers | Simulation and presentation are not fully independent today |
| `GridMovement` | Maintains authoritative tile plus a time-derived visual glide | Simulation timing and rendering interpolation must not become interchangeable |
| `SkillSelectState` | Pauses combat, but animates the menu overlay using `delta` | Must remain responsive without advancing combat simulation |
| `Encounter.outcome()` | Victory waits for enemies to finish their death/fade lifecycle | Battle-end semantics depend partly on presentation-related state today |

The objective is **not** to pretend those boundaries are already clean. The design provides a staged way to make them explicit.

## 4. Core timing model

### 4.1 Two independent update domains

EvoForce will have two distinct timing domains:

**Simulation domain — fixed 60 Hz**

- Receives an invariant timestep of 1/60 second.
- Mutates authoritative combat state.
- Consumes one `InputFrame` per simulation tick.
- Advances collision, movement legality, combat effects, skills, statuses, mana, AI, and other gameplay timers.
- Advances an integer simulation-frame counter once for each completed tick.

**Presentation domain — per rendered frame**

- Runs whenever libGDX requests a render.
- Renders world and HUD.
- Advances purely visual effects, UI animations, camera presentation, shader animation, and other non-authoritative presentation work.
- Can use a clamped render delta as appropriate, independently of the gameplay timestep.
- May interpolate between simulation states for smooth rendering.

The key invariant is **rendering must not decide combat outcomes or advance authoritative combat time**. Paused skill-selection UI may still perform explicit, discrete menu transactions (such as staging or committing skills); those are distinct from time-driven combat advancement.

### 4.2 Fixed-step scheduler

A scheduler at the combat-screen level accumulates real elapsed time and runs as many fixed simulation steps as are due, within a defined safety limit.

```text
Render callback arrives
    ↓
Accumulate real elapsed time
    ↓
While one fixed step is due (subject to catch-up limit):
    Build/consume InputFrame for simulation tick N
    Apply player input for tick N
    Advance Encounter by exactly 1/60 second
    Evaluate battle state and transitions
    Increment simulation tick
    ↓
Update presentation and render once
```

A rendered frame may perform **zero, one, or multiple simulation ticks**. It still performs one presentation/render pass.

Examples:

| Rendering rate | Typical simulation work per rendered frame |
|---|---|
| 30 FPS | About two 60 Hz ticks |
| 60 FPS | About one tick |
| 144 FPS | Frequently zero, sometimes one tick |

These are typical averages, not promises about individual callbacks.

### 4.3 Clock representation

- Use a **double-precision accumulator** for elapsed wall-clock time.
- Define the fixed step as the exact design value `1.0 / 60.0` seconds, rather than deriving it from a rounded float.
- Supply a consistent fixed timestep to existing combat APIs that currently accept `float delta`.
- Use a separate integer `simulationTick` for identity, ordering, logging, and future frame-based timing.
- The timestep constant and tick index are distinct concepts: one describes elapsed simulation time, the other identifies an update.

The clock belongs to the **combat session / screen orchestration layer**, not to `SkillInstance`, individual enemies, or the rendering system.

### 4.4 Accumulator and overload policy

A game must not run an unbounded number of catch-up ticks after a long stall. The scheduler should therefore have an explicit overload policy.

**Initial policy:**

- Clamp unusually large incoming render deltas, particularly after a pause, focus change, or debugging breakpoint.
- Cap the number of simulation steps performed in a single render callback (an initial ceiling of **five** is a reasonable tuning value).
- If the cap is exceeded, avoid an ever-growing backlog. Record the overload and discard or normalize surplus *wall-clock accumulator time* under a documented policy.
- **Never silently advance the simulation-frame counter without executing the corresponding simulation tick.**

This bounded-catch-up policy prioritizes local-game responsiveness and avoids a runaway update spiral. Under sustained overload, gameplay may progress more slowly relative to wall-clock time; that is an explicit tradeoff, not full real-time catch-up.

The policy should be easy to revisit when networked play becomes a concrete requirement. Rollback and network synchronization may demand stricter stall handling.

## 5. Ownership and proposed responsibilities

### `GameScreen`: loop coordinator

Owns or coordinates:

- Fixed-step clock and accumulator.
- Simulation-frame counter for the current encounter.
- Decision about whether combat simulation is active.
- Input-frame consumption at simulation boundaries.
- Catch-up/transition safety policy.
- Per-render invocation of presentation updates and drawing.

`GameScreen` should not absorb combat rules. It schedules updates and routes work to the appropriate state/domain.

### `PlayState`: combat-state adapter

Expose an explicit authoritative update operation and a distinct presentation update operation. Names such as `fixedUpdate` and `updatePresentation` are illustrative, not mandatory API requirements.

The authoritative operation:

- Applies a tick's input through the existing gameplay entry points.
- Advances the encounter using the fixed timestep.
- Evaluates combat outcome and initiates transitions at defined tick boundaries.

The presentation operation:

- Updates battlefield decoration, particle systems, status visuals, environment presentation, and other non-authoritative effects.
- Reads simulation state but does not advance gameplay timers or resolve collision/damage.

### `Encounter`: authoritative combat orchestrator

Retain the existing `Encounter.tick` as the primary simulation orchestration point. Initially, it can continue to accept a duration argument, but callers must supply the **fixed** duration rather than arbitrary render delta.

Preserve existing subsystem ordering until behavior is verified. Any later reordering should be a separate, explicitly justified gameplay change.

### `CombatSystem` and `SkillInstance`: gameplay versus visual lifetime

These are the most consequential internal boundaries.

Authoritative concerns include:

- Skill phase transitions and timing that affect gameplay.
- Hitboxes, collisions, clashes, damage, status application, and knockback.
- Cast eligibility and input lock ownership.
- Spawning or retiring gameplay-active skill instances.

Presentation concerns include:

- Particle emitters, trails, hit flashes, animation-only offsets, and shader effects.
- Visual clocks that may continue after gameplay effects resolve.
- Rendering anchors and camera-facing representations.

Today `SkillInstance.tick` combines both. Its gameplay can end while its visual remains alive; `CombatSystem` removes an instance only when its visual is done. The implementation must preserve that behavior or explicitly replace it with a lifecycle that distinguishes **gameplay completion** from **presentation completion**.

**Do not simply move visual updates out of `SkillInstance.tick` without redesigning the lifetime/removal contract.** Otherwise effects may disappear early or resolved skills may never be cleaned up.

### `GridMovement`: authoritative movement with a view representation

Keep the grid tile/occupancy authoritative.

The current `stepElapsed`/`stepProgress` is not purely cosmetic: progress also drives movement invulnerability. Therefore it must advance on the **simulation clock**, even when its value is used to draw a glide.

Rendering may derive a smoothed position, but that position must not become authoritative for gameplay collision or invulnerability.

## 6. Input integration

The event-driven input refactor is the intended prerequisite.

### Input contract

- Device callbacks append ordered logical input events independently of rendering.
- On each combat simulation tick, `InputManager` produces **one immutable `InputFrame`**, including the tick number, ordered events, and held state.
- `PlayState` processes those events in the established sequence before `Encounter.tick` for that simulation tick.
- The simulation does not directly poll `Gdx.input` or mutable device adapters.
- Empty input frames are valid and expected; the encounter still advances.
- An input event is consumed once and never duplicated across catch-up ticks.

If a render callback produces no simulation tick, collected gameplay events remain queued. If it produces multiple simulation ticks, currently queued events are assigned to the next eligible tick under the initial policy; later catch-up ticks do not reprocess that same batch.

### Input order versus action execution

Input order is preserved, including `SKILL_Y` before `SKILL_X` within the same input frame. The combat system continues to decide independently whether the requested action is legal at the moment it is processed.

This refactor does **not** queue failed gameplay commands for later execution. The separate gameplay input buffer remains deferred.

### Held controls and input routing

Held-button state must be interpreted consistently during ordered event processing, particularly for `TRIGGER_RIGHT` skill loading and the combined triggers used to open skill selection.

Input ownership must transition cleanly between `PlayState` and `SkillSelectState`; menu events must not be replayed as attacks on resume.

### Important future nuance

An input frame is a record of **inputs assigned to a simulation tick**, not proof of the exact real-world instant a physical key was pressed. The initial implementation can assign pending events to the next eligible tick. Timestamp-based sub-frame assignment is not required now.

## 7. Combat update order

Preserve the existing `Encounter.tick` ordering for the first migration:

1. Apply this tick's player input/commands.
2. Update player and enemies.
3. Advance mana regeneration and staged skill time.
4. Run enemy AI.
5. Advance status effects.
6. Advance panel effects.
7. Advance active skills and combat resolution (including projectile clashes).
8. Evaluate battle outcome and applicable transitions.

Step 1 occurs in the screen/controller layer before the encounter tick; steps 2–7 are currently orchestrated by `Encounter`; step 8 occurs in `PlayState`.

This ordering is a **compatibility target**, not a claim that it is necessarily ideal for every future mechanic. Fixed timestep should first preserve current behavior.

### Same-tick entity spawning

`CombatSystem` currently takes the active-list size before ticking active skill instances, avoiding double-ticking skills spawned mid-update. Retain this semantic during the refactor.

### Timers and durations

Existing second-based timers may initially remain float durations advanced by fixed dt. Examples include skill phase timers, movement step elapsed time, status durations, mana recovery, AI intervals, and panel tick intervals.

Future startup/recovery/hitstun mechanics can use integer frame counts for exact windows. Converting every existing timer to frames is not a prerequisite for establishing the fixed loop.

Be mindful of boundary comparisons around durations that are not exact multiples of 1/60 second. Such timing may quantize to the next applicable tick. That behavior should be measured rather than treated as an accidental regression.

## 8. Presentation separation and interpolation

### Desired boundary

The long-term presentation layer should be able to draw the scene at any render rate without advancing combat simulation.

Candidate presentation-only updates currently associated with `PlayState.update` include:

- `battlefieldDecor.update` and tile glow presentation.
- `particles.update`.
- Combatant status visual updates.
- `environment.update`, to the extent it controls rendering/camera/ambient animation only.
- UI/HUD and `Stage.act`.

**Classification must be audited at the call-site and data-dependency level.** Some visually named components may emit events, own timers, or influence gameplay. A name alone is insufficient justification to move them out of the simulation.

### Interpolation between fixed ticks

At render rates above 60 FPS, multiple renders can occur without a new simulation state. At lower or irregular render rates, simulation ticks may advance in batches.

A renderer can use an interpolation factor based on remaining accumulated time to smooth visible motion between two simulation snapshots.

Recommended invariant:

- Simulation state is authoritative.
- Previous/current simulation pose or other minimal presentation snapshots may be retained for interpolation.
- Rendering interpolates **read-only** values.
- Interpolated values are never fed back into hit detection, movement legality, invulnerability, or timers.

For tile-based movement, preserve the existing distinction between authoritative grid tile and visible glide. Do not replace gameplay `stepProgress` with render interpolation: `stepProgress` has an invulnerability role.

### Initial migration strategy

Full interpolation does **not** need to land in the first fixed-clock commit. A correct but potentially visibly stepped 60 Hz presentation is an acceptable intermediate milestone. Add interpolation where visual testing identifies a problem, especially at high-refresh displays.

Avoid introducing a second independent smoothing system that fights `GridMovement`'s existing glide. Choose one coherent read-only presentation representation for entity position.

### VFX and delayed cleanup

The design must account for visuals that outlive gameplay-active skills. Possible long-term approaches include a distinct presentation effect lifetime or a skill instance with separately scheduled gameplay and visual updates. The choice can be made while examining actual skill implementations.

Do not change damage/collision semantics just to simplify VFX ownership.

## 9. Pausing, modal states, and lifecycle

### Skill-selection overlay

When `SkillSelectState` is active:

- **Combat simulation does not tick.**
- Discrete skill-staging/menu commands may still change slots, hand contents, or committed resource state by design; they must not advance timers, AI, combat effects, or other combat-time processes.
- The combat accumulator does not continue building a backlog.
- Menu input is consumed through the same event-driven source layer, but on the menu's responsive presentation/update cadence.
- Overlay/UI animation continues with render delta.
- Existing battle state is displayed without being advanced.

On return to `PlayState`, resume the simulation clock from a clean boundary rather than attempting to simulate all elapsed menu time.

### Entering or leaving combat

- Reset accumulator when beginning a new combat session.
- Reset or establish the simulation-frame index for that encounter.
- Prevent a state change during one tick from causing additional ticks of an outgoing `PlayState` in the same render callback.
- If `GameScreen` is replaced by a reward or game-over screen, the old combat loop must stop cleanly.

### Application focus loss and resume

Long OS pauses, minimized windows, or debugger breaks must not produce huge bursts of combat updates on resume.

The scheduler should pause/reset its accumulated wall time on appropriate lifecycle transitions, consistent with the input system's held-button reset policy. Whether the whole game formally pauses on focus loss is a product decision, but the simulation must not attempt to “catch up” minutes of missing time.

### Victory and death presentation

`Encounter.outcome()` currently delays victory until enemy death/fade completion. That behavior is meaningful to the player's experience, even though it touches an animation-related lifecycle.

Before moving animation clocks entirely out of the simulation, distinguish:

- **Gameplay death:** when the entity can no longer act or take damage.
- **Battle completion gate:** when the next screen is permitted to appear.
- **Visual fade:** how death looks on screen.

Preserve existing transition timing or explicitly replace it with a documented simulation-owned transition delay. Do not inadvertently make victory immediate or permanently blocked by moving visual updates.

## 10. Determinism, replay, and rollback readiness

Fixed timestep is a necessary architectural foundation, **not** a guarantee of deterministic behavior or rollback compatibility.

This refactor should make future work easier by establishing:

- Frame-indexed simulation updates.
- Immutable, ordered input frames at the simulation boundary.
- Central ownership of authoritative combat advancement.
- Explicit simulation-versus-presentation responsibilities.
- No dependence of combat decisions on render frequency or presentation interpolation.

Known future audit areas include:

- Gameplay RNG (`MathUtils.random` occurs in skill effect application and AI behavior).
- Floating-point differences across platforms.
- Order-dependent entity iteration and event dispatch.
- Complete mutable state needed to snapshot/restore skills, statuses, timers, AI, and combatants.
- Particle/audio/VFX side effects fired from gameplay callbacks, which cannot simply be repeated during rollback resimulation.
- Gameplay-active versus visual-only entity lifetime and cleanup.

**No state snapshot, rollback, or network serialization framework should be introduced as part of this refactor.** The goal is to avoid decisions that would make those systems disproportionately difficult later.

## 11. Proposed migration sequence

The implementation should be iterative and behavior-preserving. These are **architectural milestones**, not mandatory one-to-one commits.

### Phase A — Establish clock ownership and fixed combat ticking

- Add fixed-step scheduling to combat screen orchestration.
- Route combat input once per simulation tick using the new `InputFrame` interface.
- Advance `Encounter.tick` with the fixed duration.
- Keep the current authoritative subsystem ordering.
- Ensure one render pass per render callback and enforce a bounded catch-up policy.
- Confirm that transitions and modal pause interrupt scheduled ticks correctly.

**Milestone:** Combat is advanced at 60 Hz rather than once per rendered frame.

### Phase B — Audit and separate presentation updates

- Categorize every operation currently in `PlayState.update` as authoritative, presentation-only, or mixed.
- Move clearly visual-only updates to per-render presentation handling.
- Audit `SkillInstance` visual timing and cleanup without changing combat resolution.
- Preserve death animations and battle-over timing.
- Ensure HUD and menu animations still use appropriate clocks.

**Milestone:** Gameplay results no longer depend on how often the world is drawn.

### Phase C — Smooth presentation where needed

- Identify visible jitter at render rates above and below 60 FPS.
- Introduce read-only interpolation snapshots/alpha where beneficial.
- Verify `GridMovement` authoritative tile, glide, and movement invulnerability remain consistent.
- Keep particle and skill visuals aligned with authoritative impacts and phase transitions.

**Milestone:** Rendering can be smoother than 60 FPS without changing combat behavior.

### Phase D — Validation and cleanup

- Add timing, input, transition, and regression tests.
- Remove remaining combat dependencies on render delta and direct device polling.
- Document time ownership for new gameplay and VFX systems.
- Add diagnostic counters for simulation ticks, catch-up count, and overloads.

**Milestone:** The architecture has explicit invariants and measurable behavior across different FPS conditions.

## 12. Test and validation plan

### Clock and tick invariants

- Every completed combat simulation tick advances the encounter by exactly 1/60 second.
- `simulationTick` increments once per executed tick and does not advance for a render-only frame.
- Render callbacks can perform zero, one, or multiple simulation ticks.
- Normal-duration runs accumulate approximately 60 simulation ticks per elapsed active second, subject to startup/quantization and overload policy.
- A render stall cannot trigger unbounded catch-up.
- Accumulator state does not carry paused menu time into combat.

### FPS-independence scenarios

Run the same scripted encounter inputs under controlled render schedules representing 30, 60, 144 FPS and irregular frame intervals.

Where the same inputs are assigned to the same simulation ticks, compare:

- Player and enemy grid positions.
- Mana and relevant cooldowns.
- Skill phase/impact timing.
- Damage, statuses, panel effects, and projectile clashes.
- Enemy AI update cadence with controlled RNG.
- Victory/defeat state and transition timing.

The primary comparison is **simulation-frame outcome**, not the exact rendered appearance at a particular wall-clock instant.

### Input integration

- An input press arriving between ticks is consumed on the next eligible tick.
- A press/release pair between ticks is not lost.
- Y then X retains order, even within one simulation input frame.
- A pending event batch is not repeated across multiple catch-up ticks.
- No gameplay event leaks from skill-selection UI back into combat on resume.
- Held modifiers remain correct when press and release events occur in one input frame.

### Gameplay regressions

- Movement glide and movement invulnerability remain coherent.
- Loaded skill triggers and release behavior remain correct.
- Active skills are cleaned up only after the intended gameplay and visual lifetimes.
- Projectile clash outcomes do not change solely because rendering is faster.
- Status and panel tick intervals remain correct within fixed-step quantization.
- Enemy death/fade completion does not break victory transitions.
- Pausing in skill selection freezes mana regeneration, AI, status damage, and combat skill progression.

### Presentation regressions

- HUD continues to update and display current state.
- Particles, environmental animation, and menu overlays remain active when appropriate.
- No visual effect is advanced twice for one intended presentation update.
- High-refresh rendering does not alter gameplay timing.
- Interpolated draw positions never change gameplay grid occupancy or collision results.

## 13. Key risks and mitigations

| Risk | Mitigation |
|---|---|
| Mixed gameplay and visual logic inside `SkillInstance.tick` | Audit lifetime and trigger behavior; separate responsibility incrementally; preserve resolved/finished semantics |
| Movement visual progress also controls i-frames | Keep progress authoritative at fixed 60 Hz; interpolate draw-only coordinates separately |
| Game state changes during catch-up | Re-check active state after each tick; stop ticking outgoing combat state |
| Input presses lost when no simulation tick occurs | Event queue retains them until consumed by next `InputFrame` |
| Accumulator spirals after stalls | Clamp render delta, cap work per frame, and document overflow policy |
| Game feels slower under sustained overload | Instrument overloads and test lower-performance cases; revisit policy if needed |
| Skill-selection pause accumulates hidden combat time | Pause/reset accumulator at state boundary |
| Victory depends on animation completion | Preserve/replace battle-end gate explicitly before changing animation ownership |
| Gameplay randomness hinders future replay | Record as a future deterministic-RNG concern; keep it out of current scope |
| Too many simultaneous mechanics changes | Do not introduce combo/buffer/cancel or other balance changes in this refactor |

## 14. Architectural decisions

| Decision | Rationale |
|---|---|
| Fixed 60 Hz **combat** simulation | Stable gameplay update frequency and frame-based timing foundation |
| Render separately at display rate | Avoid locking presentation to 60 FPS |
| Central scheduler in combat screen orchestration | One clear owner for accumulated time and tick count |
| Retain `Encounter.tick` as simulation coordinator | Reuse established subsystem boundaries and update order |
| Consume one `InputFrame` per simulation tick | Clean temporal association between player inputs and state transitions |
| Treat rendering as read-only with respect to gameplay | FPS-independent combat outcomes |
| Preserve existing seconds-based timers initially | Reduce migration risk; frame-count conversion can be selective later |
| Interpolation is presentation-only | Prevent visual smoothing from changing combat rules |
| Skill selection pauses the simulation clock | Preserve existing combat-freeze behavior |
| Bounded catch-up under stalls | Avoid runaway frame workloads |
| Rollback state snapshots are deferred | Focus on timing architecture without expanding scope |
| Overworld is out of scope | Match intended future path-selection design |

## 15. Acceptance criteria

The fixed-simulation refactor is complete when:

1. Combat state advances through a fixed 1/60-second tick, independent of render delta.
2. The combat scheduler owns an accumulator, overload policy, and simulation-frame index.
3. Every completed simulation tick consumes exactly one `InputFrame` and applies ordered inputs once.
4. Existing `Encounter` subsystem ordering is preserved unless separately documented.
5. Time-driven combat mechanics cannot advance from the presentation-only render/update path; explicit paused-menu transactions remain supported.
6. Skill-selection and lifecycle transitions cannot produce unintended catch-up ticks or repeated input.
7. `SkillInstance` and other mixed systems have an explicit, correct treatment for gameplay and visual lifetimes.
8. `GridMovement` gameplay progress and authoritative tile state do not depend on render interpolation.
9. Battle-over transitions preserve intended death/fade behavior.
10. Tests or repeatable manual scenarios confirm consistent simulation outcomes at different render rates.
11. The architecture can introduce frame-counted startup, active, recovery, hitstun, and cancel windows later without reworking the top-level timing model.

---

## 16. Final architecture contract

```text
libGDX render callback (variable rate)
    |
    +--> Collect/receive device events continuously
    |
    +--> Fixed-step combat scheduler (only while combat is active)
    |      |
    |      +--> InputFrame for simulation tick N
    |      +--> Apply ordered player commands
    |      +--> Encounter.tick(1/60 sec)
    |      +--> Evaluate outcome / transitions
    |      +--> Advance simulation tick
    |
    +--> Presentation update (render-rate-dependent)
    |      +--> Visual-only effects, overlays, camera, HUD
    |
    +--> Render once (optional simulation-state interpolation)
```

**Core invariant:** Time-driven combat simulation advances only during fixed simulation ticks. Each tick consumes one immutable input frame and advances authoritative systems once in a defined order, independently of rendering callbacks. Paused menus may still perform discrete, explicitly routed staging/commit transactions without advancing combat time.

**Design intent:** Introduce stable time ownership and a clean simulation/presentation boundary now, so future precise combat windows, replays, and rollback can be built on top without another foundational loop redesign.

---

### Repository reference map

The following files were reviewed to ground this proposal in the current architecture:

- `core/src/main/java/com/silverignis/screens/GameScreen.java`
- `core/src/main/java/com/silverignis/screens/state/PlayState.java`
- `core/src/main/java/com/silverignis/screens/state/SkillSelectState.java`
- `core/src/main/java/com/silverignis/systems/Encounter.java`
- `core/src/main/java/com/silverignis/systems/CombatSystem.java`
- `core/src/main/java/com/silverignis/skills/SkillInstance.java`
- `core/src/main/java/com/silverignis/components/GridMovement.java`

Source repository: <https://github.com/Ignisrex/evoforce>
