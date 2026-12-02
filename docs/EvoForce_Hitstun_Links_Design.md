# EvoForce — Hitstun, Interrupts and Links (combat update, step 1)

Status: implemented, not yet playtested. *As built:* Beam frames are 9 / 42 / 7, not the
12 / 42 / 0 listed below; strike hitstop is 10, not 6; hitstop also freezes the pose clock and
shakes the struck sprite. Decay, beam behaviour and the caster freeze were changed again in
`EvoForce_Continuous_Beams_Design.md`. Builds on
`EvoForce_Action_Lifecycle_Design.md` and resolves its deferred question about interrupted chains.
Implementation is a walkthrough: one phase at a time, each phase compiles and is checked before
the next.

## Intent

Give combat weight and depth by letting hits change what the victim can do. A hit stuns, a stun
interrupts, and a combo continues only while the next hit lands before the stun runs out.
Skill shapes get baseline numbers; individual skills deviate from them for variety.

## Goals

1. Every shape has frame data, so every cast is a commitment.
2. A landed skill hit applies **hitstun** (victim cannot act, current action interrupted) and
   **hitstop** (both clocks pause briefly).
3. Hitstun decays over a combo so no sequence stunlocks forever.
4. A combatant who dashes stays forward for the whole combo and snaps home when it ends.
5. Links stay burst-only in input, but nothing in the mechanism mentions bursts, so a manual
   link later is only a new cast gate.

## Not in this step

Continuous beams (step 2). Block and parry (step 3). Counter-hit reward, post-stun
invulnerability, player/enemy asymmetry and armour, manual links and a link-window length,
knockback, dash range, aura/zone durations in turns.

## Anti-goals

- No second clock. Stun and hitstop live on `ActionController` with the action.
- No skill-specific branches in systems. Skills carry hit data; one door applies it.
- Status and panel damage never stun or interrupt.

## Approaches considered (combo home position)

| | Approach | Trade-off |
|---|---|---|
| A | Strike owns its origin and returns itself. | Cannot tell "linked" from "finished"; a linked projectile knows nothing about home; two strikes disagree on where home is. |
| **B (chosen)** | Combo anchor in `MovementSystem`; `CombatSystem` releases it after the link step. | One owner, works for any future link source. Strike loses its return code. |
| C | Return home when the burst queue empties. | Burst-only by construction. |

## Design

### When a combo is over

**A combo is over when the combatant has no action running after the link step.** That covers
recovery running out, an interrupt, and death. A link begins the next action before the check, so
the combatant never passes through "no action" mid-combo.

### Baselines (60 Hz frames, starting points to tune)

| Shape | Frames s / a / r | Hitstun | Hitstop |
|---|---|---|---|
| Strike | 6 / 12 / 6 (unchanged) | 24 | 6 |
| Projectile | 6 / 1 / 12 | 12 | 3 |
| Lob | 6 / 1 / 12 | 20 | 4 |
| Beam | 12 / 42 / 0 (unchanged until step 2) | 20 | 4 |
| Aura, Zone | 4 / 1 / 6 | 0 | 0 |

- Lob is its own baseline. In code it is `Shape.PROJECTILE` with `ProjectileConfig.lob(...)`,
  dispatched to `LobInstance`, so the defaults ask `Skill.isLob()` rather than adding
  `Shape.LOB`.
- `wind_slash` (the player's basic attack) sets `.frames(3, 1, 4).hit(8, 2)`. On the projectile
  default it would lock movement for 19 of every 30 frames.
- The lob's landing cloud is a synthetic ZONE skill, so it takes the zone default and never stuns.

### Stun, decay and hitstop on `ActionController`

```java
void    stun(int frames);     // frames <= 0: no-op. Otherwise interrupt, then keep the larger stun
void    hitstop(int frames);  // keep the larger
boolean isStunned();
boolean isNeutral();          // no action AND not stunned
boolean canChain();           // not stunned AND (no action OR past ACTIVE)
```

- Decay: `STUN_DECAY = {1.0, 0.8, 0.6, 0.4, 0.2}`, indexed by hits taken in the current stun
  (clamped to the last entry). `stun` scales `frames`, rounds, takes the max with what remains,
  then counts the hit. The count resets when the stun reaches 0.
- `advance()`: while hitstop remains, consume one frame of it and do nothing else. Otherwise
  step the action, or count the stun down.
- Timing matches actions: `stun(N)` applied on tick t is neutral again on tick t + N. Hitstop adds
  its length to both sides, so frame advantage is unchanged.
- Gates need no change: `Combatant.canAct()` already reads `isNeutral()`.

### One door for hits

`SkillInstance.applyEffectsTo` ends with one call, made only if the damage landed and the target
is on the other team:

```java
// CombatSystem
void registerHit(Combatant attacker, Combatant target, HitData hit, Action attackerAction);
```

- `hit.hitstun() > 0`: `target.stun(...)` and clear the target's pending burst. The unfired
  skills are lost; they were already popped from their slots.
- `hit.hitstop() > 0`: pause the target, and pause the attacker only if `attackerAction` is still
  the attacker's current action. A projectile landing from range does not freeze its caster.
- A shield that zeroes the damage means no stun.
- Instances already react to `interrupted()`: strike finishes, beam cuts, an unlaunched
  projectile, lob, aura or zone never launches.

### Combo anchor

```java
// MovementSystem
void dash(Combatant c, int col, int row);   // record home if none recorded, then forceGridTeleport
void returnHome(Combatant c);               // teleport to recorded home and forget it; no-op if none
```

- `CombatSystem.update`: `stepChains()`, then for the player and every enemy, `returnHome` if
  `getActionController().current() == null`.
- `StrikeInstance` dashes through `dash` and never returns itself.
- Because instances snapshot the caster's tile when cast, a linked skill fires from the forward
  tile and a second strike dashes one tile further. Home stays the first tile.

### HURT pose follows the stun

The driver in `Encounter.advanceAction` shows HURT while stunned and tells the controller to hold
it. Outside a stun HURT lasts `HURT_MIN = 0.2 s` in place of the hardcoded 1.0 s.

## Behaviour changes (intended)

1. Projectiles, lobs, auras and zones commit the caster. No moving or casting during them.
2. A burst of uncommitted skills is rapid fire (one every startup + active frames), not a
   same-tick volley.
3. Being hit by a skill interrupts you, loses the rest of a released burst, and snaps you home.
4. After a strike you stay in enemy territory, hittable, until the combo ends.
5. Enemies are subject to all of the above. Several enemies can chain stuns on the player;
   decay is the only guard until asymmetry is designed.

## Implementation phases

Each phase ends with `gradlew.bat core:test` (and `lwjgl3:run` where a manual check is listed),
a diff review, and a commit.

### Phase 1 — Stun, decay and hitstop on the controller

Files: `components/ActionController.java`, `core/src/test/.../ActionControllerTest.java`.

Add the API above. New tests, in the existing look-then-advance style:

| Test | Asserts |
|---|---|
| `stunBlocksNeutralForItsLength` | `stun(3)`: not neutral for 3 advances, neutral after the 3rd |
| `stunInterruptsTheAction` | begin 6/12/6, `stun(5)`: handle is `interrupted()`, `current()` is null |
| `zeroStunDoesNothing` | begin, `stun(0)`: action still running, not interrupted |
| `stunKeepsTheLargerValue` | `stun(10)`, advance 2, `stun(2)`: still stunned 7 advances later, neutral after the 8th |
| `stunDecaysPerHit` | `stun(10)` then `stun(100)`: neutral after exactly 80 advances |
| `decayResetsWhenStunEnds` | `stun(2)`, 2 advances, `stun(10)`: neutral after exactly 10 advances |
| `hitstopPausesTheAction` | begin 2/2/2, advance, `hitstop(3)`: phase and frame unchanged for 3 advances, then resumes |
| `hitstopPausesTheStun` | `stun(2)`, `hitstop(2)`: neutral after 4 advances, not before |
| `cannotChainWhileStunned` | `stun(3)`: `canChain()` false until neutral |

### Phase 2 — Hit data and frames for every shape

Files: new `skills/HitData.java`; `skills/FrameData.java`, `skills/Skill.java`,
`skills/SkillFactory.java`, `skills/catalog/WindSlash.java`, `systems/CombatSystem.java`.

- `SkillFactory.isLob` moves to a public `Skill.isLob()`.
- `record HitData(int hitstun, int hitstop)`, rejects negatives,
  `static HitData defaultFor(Shape shape, boolean lob)` from the baseline table.
- `Skill.Builder.hit(int stun, int stop)`, `Skill.getHit()` (never null).
- `FrameData.defaultFor` returns the table for every shape; fix its comment.
- `CombatSystem.spawn`: `getFrames()` is never null now, so delete the uncommitted `else` branch.
- The `wind_slash` override listed in *Baselines*.

Manual check: you cannot move during a projectile cast; a three-projectile burst fires in
sequence; the basic attack still feels light.

### Phase 3 — The hit door

Files: `systems/CombatSystem.java`, `skills/SkillInstance.java`.

- `CombatSystem.registerHit` as specified.
- The call at the end of `applyEffectsTo`.

Manual check: hitting an enemy during its startup cancels its cast; taking a hit mid-burst loses
the rest of the burst; a strike hit visibly pauses both sides; burn and poison ticks interrupt
nothing.

### Phase 4 — Combo anchor, strikes stay forward

Files: `systems/MovementSystem.java`, `systems/CombatSystem.java`,
`skills/instances/StrikeInstance.java`.

- `dash` / `returnHome` on `MovementSystem` (a `Map<Combatant, GridPoint2>`).
- The settle loop in `CombatSystem.update` after `stepChains()`.
- `StrikeInstance`: dash via `dash`; delete `home`, `goHome` and the last-active-frame return;
  interrupted or DONE just finishes.

Manual check: strike then projectile in a burst fires the projectile from the forward tile, then
snaps home after its recovery; two strikes advance two tiles; a lone strike returns after its
recovery; being hit while forward snaps home; a beam linked after a strike keeps you forward
until the beam ends.

### Phase 5 — HURT follows the stun

Files: `animation/AnimController.java`, `systems/Encounter.java`.

- `AnimController.holdHurt(boolean)`; HURT ends at `HURT_MIN` unless held.
- Driver: `holdHurt(actions.isStunned())`, and `showAction(AnimState.HURT)` while stunned.

Manual check: the strobe lasts as long as the stun, and a stunned enemy stops strobing the
moment it can act.

### Phase 6 — Docs

`SPEC.md` and `CLAUDE.md`: the action lifecycle paragraph (stun, hitstop, frames for all shapes,
no uncommitted casts, no volley), the hold-to-load paragraph (interrupted burst is dropped), the
movement paragraph (`dash` / `returnHome`), the HURT lock note in *Animation* and *Known Gaps*.
Mark the deferred question in `EvoForce_Action_Lifecycle_Design.md` as resolved here.

## Watch for while playtesting

1. **Stunlock on the player** with three or more enemies. If it is miserable, asymmetry moves up.
2. **Dashing onto an occupied tile.** `forceGridTeleport` only clamps to the grid edge. This
   exists today but a two-strike combo reaches deeper.
3. **Frozen mid-combo.** A caster who cannot cast when their action ends goes home, and the rest
   of the burst fires from there once they can.
4. **Enemy AI pacing.** Enemies now commit to every cast; the random walk may look stiffer.
5. **Basic attack numbers.** `3 / 1 / 4` and `8 / 2` are guesses; this is the neutral tool.
