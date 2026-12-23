# EvoForce — Block and Parry (combat update, step 3): as built

Follows `EvoForce_Hitstun_Links_Design.md` and `EvoForce_Continuous_Beams_Design.md`.
`EvoForce_Block_Parry_Plan.md` was the plan; where the two differ, this file and `SPEC.md` are right.

## Rules

- **Block** is held on LB / Left Shift. While the guard is up, skill hits deal no damage, do not
  stun and apply no statuses. Status and panel damage ignore it.
- **Block is a commitment.** No moving, attacking or casting while guarding.
- **Parry** is a block that catches a hit within the parry window after a fresh press. It negates
  the hit, freezes the parrier briefly (and a striking attacker), and fires `ON_PARRY`.
  A parry restarts the window, so one parry covers every tick of a beam while block is held.
- **The guard is a meter.** It drains while block is held and refills while it is not. At zero
  the guard drops and stays down until the button is released.
- **Any combatant can guard.** The mechanism is on `ActionController` and the block is decided in
  `DamageSystem` by target. Only the player has input for it; no enemy AI raises a guard yet.

## Numbers (`ActionController`, 60 frames per second)

| Constant | Value | Meaning |
|---|---|---|
| `PARRY_WINDOW` | 12 | Frames after a raise (or the last parry) in which a hit is parried |
| `GUARD_HOLD_TICKS` | 120 | Full guard lasts 2 s |
| `GUARD_REFILL_TICKS` | 75 | Empty to full in 1.25 s |
| `GUARD_LOCKOUT` | 0 (was 10) | Frames after a drop with no re-raise and no refill. Off for playtesting |
| `GUARD_BREAK_LOCKOUT` | 0 (was 40) | The same after the meter empties. Off for playtesting |
| `PARRY_STOP` | 12 | Hitstop frames on a parry |
| `CombatInputBuffer.RETRY_TICKS` | 12 | Retry ticks outside player hitstop, a buffered guard press can parry (was a guard-only 8) |

The parry window was chosen against other games: fighting games use 2 to 10 frames because a
parry should be a read on a human; action games against AI sit near 12 frames (200 ms).

## Leniency

- **Hold to raise.** Holding block raises the guard on the first tick the player is able.
- **Parry needs a recent press.** Only a guard press still in the shared input buffer opens a parry window.
  Holding through a stun brings up a plain block.
- **No cancel into guard.** The guard cannot be raised during the player's own action, recovery
  included. It was tried and removed; holding block through the action raises it as the action ends.

## Where it lives

| Concern | Place |
|---|---|
| Meter, parry window, raise and drop | `components/ActionController` |
| Negating the hit, `ON_BLOCK` / `ON_PARRY`, parry hitstop | `systems/combat/DamageSystem.guarded` |
| Skill extras skipped on a hit that did not land | `SkillInstance.applyEffectsTo` returns boolean |
| Raise and drop doors, trigger subscription for visuals | `systems/Encounter` |
| Player input, press buffer, hold rules | `screens/state/PlayState.holdGuard` |
| Barrier drawing, block ripple, parry flash | `entities/GuardFx` + `skills/shaders/guard.frag` |
| Gather motes | `particles/Vfx.guardGather` |
| Guard bar | `ui/battle/GuardBarHud` |

The controller stores nothing visual. `GuardFx` learns about hits from the two triggers and
keeps its own render-side timers. It reads guardRatio for barrier fractures at
half meter and a warm pulse at a quarter. A change in guardBreaks triggers
shards and a 120 ms battlefield shake. Voluntary release stays quiet.
GuardGeometry builds a shared 144-degree bowed panel with triangle-local coordinates and pivots.
The guard vertex shader rotates and scatters the same triangles on exhaustion. GuardFx submits
the depth-tested surface through WorldRenderer. A parry compresses the glass, sends a wave
across it and adds a gold flash, ring and sparks that finish after release. All responses use
the existing combat signals. Preview Block > Break pre-drains the isolated defender so the
meter expires at the contact frame. In battle only holding guard drains the meter.

## Open after playtesting

- Whether the lockouts come back, and at what length. Without them, tapping block gives a fresh
  parry window on every press.
- Whether holding block needs a stronger cost now that the meter is 2 s up and 1.25 s to refill.
- Barrier size, rim contrast, ripple and flash strength, especially over bright terrain.

## Deferred

Parry rewards and traits that react to `ON_PARRY`, enemy AI that guards, blocked hits costing
meter, blockstun, chip damage, directional blocking, a late-parry grace window, shield colour
variants, sound.
