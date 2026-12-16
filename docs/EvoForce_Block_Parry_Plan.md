# EvoForce — Block and Parry (combat update, step 3): implementation plan

Status: planned, nothing implemented. Written to be picked up by an agent with no memory of the
design conversation. Follows `EvoForce_Hitstun_Links_Design.md` (step 1) and
`EvoForce_Continuous_Beams_Design.md` (step 2), both implemented.

## Context

Combat has hitstun, links and ticking beams, but no defensive option beyond moving out of the
way. This step adds a held block with a timed parry, a guard meter shown on the HUD, a pixel-art
mana shield that forms in front of the blocker, and a parry event that later bonuses and traits
can hook into.

## Before you start

- **Read first:** `CLAUDE.md` and the *Action lifecycle* paragraph of `SPEC.md`. `SPEC.md` is
  canonical and must be updated with the code.
- **Branch:** `combat-hitstun-links`. Steps 1 and 2 are committed there; it is not merged to master.
- **Uncommitted work already in the tree, both intentional:**
  - `skills/instances/BeamInstance.java`, `skills/SkillInstance.java`, `SPEC.md`: a beam's last
    tick stuns for 1.5x its hitstun (`hitFor`, `LAST_TICK_STUN`). Finished and tested; commit it
    on its own before starting.
  - `sessions/PlayerProfile.java`: a temporary deck holding every skill, for playtesting. Never
    commit it. The original nine-skill list is in the comment beside it.
- **Commits:** one per phase, plain messages in the style of `git log`, and **no
  Co-Authored-By trailer**.
- **Comments:** minimal; none for simple code, and nothing that refers to this conversation.
- **Build and test (Windows, PowerShell):** `.\gradlew.bat core:test lwjgl3:compileJava --console=plain -q`,
  then read `$LASTEXITCODE` and `core/build/test-results/test/*.xml`. Gradle prints nothing on success.
- **Boot check:** `.\gradlew.bat lwjgl3:run` opens the game window; close any earlier game
  window first, because a stale instance locks the jar and hides a new build. The game cannot
  be driven automatically into a battle, so gameplay checks belong to the user.
- **Process the user expects:** implement a phase, verify it, commit it, move on. Two stops for
  the user: the shield art before it is wired in (phase 3), and gameplay at the end.
- **Do not** invoke the `game-vfx-shaders` skill or model new shaders on the existing `.frag`
  files; the user considers those poorly made.

## How the relevant code works today

- `components/ActionController.java`: one per combatant, a pure timeline with no dependencies
  (that is why it is unit-tested). Holds the current `Action`, stun frames, hitstop frames and
  the decay and combo counts. `advance()` is called once per tick, last, from
  `Encounter.advanceAction`; while hitstop remains it does nothing else.
- `systems/combat/Combatant.java`: `canAct()` is `isAlive() && getActionController().isNeutral()`,
  and `canMove / canStartAttack / canStartCast` build on it. Making `isNeutral()` false is
  therefore enough to block all three.
- `systems/combat/DamageSystem.java` `apply(DamageEvent)`: returns whether the damage landed.
  `skills/SkillInstance.java` `applyEffectsTo` only rolls statuses and calls
  `CombatSystem.registerHit` (the one door for stun and hitstop) when it did. Returning `false`
  from `apply` is how the existing `ShieldStatus` negates a hit.
- `systems/combat/TriggerBus` with `Trigger` and `event/TriggerEvent`: the event bus traits and
  statuses subscribe to. The payload contract per trigger is the comment at the top of `TriggerEvent`.
- Input: `input/GameAction.java` is the action list; `GamepadInputSource` and
  `KeyboardInputSource` map devices to it; `screens/state/PlayState.java` reads it each fixed tick.
  LB is currently only `SKILL_SELECT_UNDO`, which is read inside the staging menu.
- HUD: `ui/ManaBarHud.java` and `ui/LifeBarHud.java` are Scene2D groups drawn with
  `ui/RoundedRectShader`; `screens/GameScreen.java` lays them out in a `bars` table and
  refreshes them each render.
- Sprites: `entities/Player.java` `render` draws the character; hit shake and the hurt flash are
  applied there.

## Settled rules (decided by the user)

- **Block** is held on LB (keyboard: Left Shift). While it is up, skill hits deal no damage, do
  not stun and roll no statuses. Status and panel damage ignore it, as they do the shield status.
- **Parry** is a block that catches a hit in the first frames after the guard is raised. In this
  version it negates the hit like a block, flashes the shield, briefly freezes the parrier, and
  fires an event. Rewards come later.
- **One parry covers a multi-hit skill.** A successful parry restarts the parry window, so the
  following beam ticks are parried too while the button stays held.
- **Block is a commitment.** No moving, attacking or casting while guarding. It can only be
  raised when the combatant is free to act, never while stunned.
- **Guard is a meter, shown on the HUD.** It drains while block is held and refills while it
  is not, like a stamina bar. When it empties the guard drops. A small bar under the mana
  bar shows how much is left.

## Numbers (starting points, named constants on `ActionController`)

| Constant | Value | Meaning |
|---|---|---|
| `PARRY_WINDOW` | 8 frames | A hit within this many frames of raising (or of the last parry) is a parry |
| `GUARD_MAX` | 90 | Meter size. It drains 1 per frame held, so a full meter is a 1.5 s hold |
| `GUARD_REGEN_EVERY` | 2 frames | Refills 1 per this many frames when not guarding (empty to full in 3 s) |
| `GUARD_LOCKOUT` | 20 frames | After the guard drops: no re-raise and no refill for this long |
| `GUARD_BREAK_LOCKOUT` | 60 frames | The same delay when the meter was drained to empty |
| `PARRY_STOP` | 8 frames | Freeze on the parrier (and on a striking attacker) |

Raising needs a fresh press and any amount of meter above zero. Tapping block repeatedly to
fish for parries is limited by the lockout, not by a cost per raise.

## Decisions made by the planner (the user has not objected, but has not explicitly confirmed)

1. Player only for now. The mechanism lives on the controller every combatant has, but no enemy
   AI uses it.
2. The guard is effective from the frame it is raised; the forming animation is visual only.
3. A parry freezes the parrier, and the attacker only when the skill is one that freezes its
   caster (strikes). This matches the rule from step 2.
4. No block-only event yet; only `ON_PARRY`.

## Phase 1 — Guard on the controller

`components/ActionController.java`, `ActionControllerTest.java`.

```java
boolean raiseGuard();     // only if neutral and not locked out
void    dropGuard();      // starts the lockout
boolean isGuarding();
boolean canParry();       // guarding and within PARRY_WINDOW
void    parried();        // restart the parry window, start the flash counter
int     guardFrames();    // age since raised, for the forming animation
float   guardRatio();     // meter left, 0..1, for the HUD
int     parryFlash();     // frames left of the parry flash, for the visual
```

- `advance()`: after hitstop, a guarding controller ages, drains the meter and drops when it
  hits 0 (with the longer lockout); otherwise the lockout counts down, and once it is over the
  meter refills.
- `isNeutral()` and `canChain()` are false while guarding, so the existing `Combatant.canAct()`
  gates block movement, attack and cast with no further change.
- `stun()` and `begin()` drop the guard.

Tests: cannot raise while committed or stunned; guarding is not neutral; a full meter drops the
guard after exactly `GUARD_MAX` frames; a partly drained meter gives a shorter hold; the meter
refills only after the lockout; emptying it uses the longer lockout; cannot re-raise during the
lockout; `canParry` is true for exactly `PARRY_WINDOW` frames;
`parried()` restarts the window; hitstop pauses the guard's age.

Verify: `gradlew.bat core:test`.

## Phase 2 — Input, the block itself, and the parry event

- `input/GameAction.java`: new `GUARD`. `GamepadInputSource`: LB also sets `GUARD` (LB stays
  undo inside the menu; the two states never overlap). `KeyboardInputSource`: Left Shift.
- `screens/state/PlayState.java` `input`: press raises, release drops, through
  `Encounter.guard(combatant, boolean)`.
- `systems/combat/Trigger.java`: new `ON_PARRY`. Subject is the defender, payload the
  `DamageEvent` with its amount as it was before being negated. Add the line to the contract
  comment in `TriggerEvent`.
- `systems/combat/DamageSystem.java` `apply`: for `Source.SKILL` damage on a guarding target,
  before the health change: if `canParry()`, call `parried()`, apply `PARRY_STOP` hitstop and
  fire `ON_PARRY`; in both cases return `false`. Returning false is what makes
  `SkillInstance.applyEffectsTo` skip statuses and the stun door, so nothing else changes.
- `systems/Encounter.java` `advanceAction`: a dead combatant drops its guard.

Verify: `gradlew.bat core:test lwjgl3:compileJava`, then a boot check. A temporary log line on
block and parry lets the user confirm the mechanic before the art exists; it is removed in phase 4.

## Phase 3 — Shield art (user review before wiring)

Made with PixelLab's `vfx_workbench`, using the concept sheet at `docs/reference/mana_shield_concept.png` as the reference: a squared
panel with cut corners, angled to stand in front of a south-east facing character, blue arcane
palette.

- `guard_form`: 8 frames. Four corner sparks, streaks converging, outline, then the filled panel
  with the centre sigil. The same strip played backwards and faster is the dissolve.
- `guard_flash`: about 4 frames. The panel flares to near white with the edges blooming outward,
  then settles.

Saved as horizontal strips in `assets/skills/animations/`, which `GameAssets` already preloads
from the asset manifest. Show the user both strips and stop for their approval or changes before phase 4.

## Phase 4 — Drawing the shield

- New `animation/GuardFx.java`: holds the two strips and draws the right frame from the
  controller's `isGuarding()`, `guardFrames()` and `parryFlash()`. It tracks one thing itself:
  how far the dissolve has played since the guard dropped.
- `entities/Player.java` `render`: draw it after the sprite, offset about a third of a tile
  toward the enemy side, sized about one panel wide. Forming takes about 10 ticks; the dissolve
  about 6.
- Remove the temporary log line from phase 2.

Verify: build, tests, boot check.

## Phase 5 — Guard bar on the HUD

- New `ui/GuardBarHud.java`, modelled on `ui/ManaBarHud.java` (a Scene2D `Group` on the shared
  `RoundedRectShader`): background, fill and frame, with `refresh(ActionController)` setting the
  fill width from `guardRatio()`. Half the mana bar's height and about 60% of its width, in a
  pale blue matching the shield. The fill dims while the guard is locked out, so an empty or
  recovering bar reads as unavailable.
- `screens/GameScreen.java`: add it to the `bars` table in a row under `manaBarHud`, and refresh
  it beside the other two bars.

Verify: build, tests, boot check.

## Phase 6 — Docs

`SPEC.md` (input map, action lifecycle, trigger list, known gaps), `CLAUDE.md` (one sentence in
the action clock paragraph), and a short `docs/EvoForce_Block_Parry_Design.md` recording the
rules, numbers and what was deferred. `SPEC.md` also gets the guard bar in its HUD section.

## Final review (the user's)

1. LB raises the shield from four corners; releasing dissolves it quickly.
2. You cannot move, attack or cast while it is up, and cannot raise it mid-cast or while stunned.
3. A blocked skill deals nothing and does not stun; burn and poison still tick.
4. The small bar under the mana bar drains while you hold and refills after you let go.
   Holding until it is empty drops the guard, and it will not come back for about a second.
5. Raising it just before a hit flashes the shield and briefly freezes you.
6. Parrying the first tick of a beam parries the whole beam while held.
7. Does 8 frames feel like the right parry window, 1.5 s the right hold, and 3 s the right refill?

## Out of scope

Parry rewards and traits that react to `ON_PARRY`, enemies blocking, blocked hits costing extra
meter, blockstun, chip damage, directional blocking, shield colour variants, sound.
