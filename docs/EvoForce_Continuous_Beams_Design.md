# EvoForce — Continuous Beams (combat update, step 2)

Status: implemented, not yet playtested. *As built:* the damage split happens in `DamageSystem` after defense (the `DamageEvent` carries `part` / `parts`), not in `SkillInstance`, so a full beam deals exactly what the single hit did. Follows `EvoForce_Hitstun_Links_Design.md`.
Implementation is a walkthrough: one phase at a time, each compiles and is checked before the next.

## Intent

A beam should feel like a sustained blast: it deals its damage over its active window, holds
whoever it catches, and can be cut short by hitting the caster. Today it is one instant hit that
happens to have a 42-frame hitbox.

## Today

`BeamInstance` keeps a `hit` set and applies the full effect list once per target. The one hit
stuns for 27 and freezes both sides for 4 frames. Because the caster freezes, the beam's action
is 4 frames longer than its frame data says.

## Decisions (each is a recommendation to confirm)

| # | Question | Recommendation | Why |
|---|---|---|---|
| 1 | How often does it tick? | Every 7 active frames, a constant on `BeamInstance`. 42 active frames gives 6 ticks. | One knob per skill (active frames). A per-skill tick rate can come when a skill needs it. |
| 2 | How much per tick? | The skill's damage divided by its tick count, rounded down; the **last tick deals whatever is left**, so a full beam deals exactly the skill's damage. | No rebalancing of the four beams. A target who enters late, or a beam that is cut, deals less. |
| 3 | Statuses (freeze, burn)? | Rolled once per target, on the first tick that lands. | Rolling Flame Torrent's 15% burn six times would make it 62%. |
| 4 | Hitstun? | Every tick re-stuns for the skill's hitstun, so the victim is held for the whole beam and stays stunned after the last tick. | This is the payoff: catch them and the rest is guaranteed, and on a fresh target you are about +20 after recovery to link. |
| 5 | Decay and the combo counter? | The **counter counts every tick** (a full beam reads 6). **Decay counts a beam once** per target: only the first tick steps it, later ticks reuse that tick's scale. | The counter shows what landed; decay measures how many moves you have used. |
| 5b | Decay strength, for every skill | 5% less stun per hit down to a 50% floor (was 20% per hit down to 20%). A starting point for you to tune. | You asked for a lot less aggressive. |
| 6 | Hitstop? | Victim only, every tick, 3 frames (down from 4). The caster never freezes. | A shudder on each tick, and the beam lasts exactly its frame data. Needs the strike-only caster freeze below. |
| 7 | Caster freeze on hit | Only strikes freeze their caster, and the frozen caster shows the last frame of the release clip. | Your earlier request, not yet built. It belongs here because decision 6 depends on it. |

Not changing: beam frames (9 / 42 / 7), the 15-frame fade, clashes, panel boost, `onFire`.

## Consequences to be aware of

1. **Combos last much longer.** The fifth hit now stuns at 80%, not 20%, and no hit ever stuns
   for less than half. With the floor at 50% a beam always holds its target (13 frames of stun
   against a 7-frame tick gap), and decay alone no longer ends a combo; mana, cooldowns and
   burst size do.
   **The last tick is the last scheduled tick**, not "what this target has not taken yet": a
   target who walks in for only the final tick takes the remainder share (25 over 6 ticks is
   4, 4, 4, 4, 4, 5).
2. **Per-damage triggers fire per tick.** Any trait or status that reacts to a damage event sees
   six events from one beam.
3. **Enemy beams hold the player** for the full window plus the tail. Decay is still the only
   guard until asymmetry is designed.
4. **Interrupting a beam is real counterplay now.** Hitting the caster mid-beam loses the
   remaining ticks.
5. **No hurt strips exist**, so the "last release frame" pose is invisible until they are drawn.

## Design

### Caster freeze is data

```java
public record HitData(int hitstun, int hitstop, boolean freezesCaster) { }
```

`defaultFor` sets `freezesCaster` true for STRIKE only. `Skill.Builder.hit(stun, stop)` keeps its
two arguments and takes the flag from the shape. `CombatSystem.registerHit` pauses the attacker
only if `hit.freezesCaster()` and the attacker is still in the action that threw the hit.

`AnimController.skipToEnd()` sets the clip time to its duration. `Encounter.advanceAction` calls
it when the combatant is in hitstop and its action has reached ACTIVE; the existing hold keeps
the last frame until neutral.

### Decay and repeat stuns on `ActionController`

The `STUN_DECAY` table is replaced by two constants and a formula:
`max(DECAY_FLOOR, 1 - DECAY_STEP * hits)` with `DECAY_STEP = 0.05`, `DECAY_FLOOR = 0.5`.

Two counters now, both reset when the stun ends:

- `stunHits`: hits that step decay.
- `comboHits`: every hit, read by the counter display.

```java
void stun(int frames);     // as today; steps both counters
void restun(int frames);   // interrupt, keep the larger stun; steps comboHits only
```

`restun` scales by the decay of the hit it follows (`stunHits - 1`, not below 0).

### Split hits

```java
// SkillInstance
protected boolean applyEffectsTo(Combatant target, SkillContext ctx, int part, int parts, boolean repeat);
```

- Returns whether the damage landed. The existing two-argument form calls it with `0, 1, false`.
- The damage is computed in full as today, then split: every part deals `total / parts`
  (integer division) and the last part (`part == parts - 1`) deals `total - (parts - 1) * (total / parts)`.
- `repeat` skips APPLY_STATUS and is passed to the door.

```java
// CombatSystem
void registerHit(Combatant attacker, Combatant target, HitData hit, Action attackerAction, boolean repeat);
```

`repeat` calls `restun` in place of `stun`. The victim's burst is cleared either way.

### `BeamInstance`

- `TICK_FRAMES = 7`. Tick count is `ceil(active / TICK_FRAMES)`, read from the skill's frame data.
- A `nextTick` counter: a tick fires when `action.frame() >= nextTick`, then `nextTick += TICK_FRAMES`.
  Counting this way means a paused clock can never fire the same tick twice.
- On tick number `i`, for every opposing combatant on the row in front:
  `applyEffectsTo(target, ctx, i, ticks, hit.contains(target))`, and add the target to `hit`
  only if it landed. A shielded tick therefore does not use up the status roll or the decay step.
- Beam default `HitData` becomes 27 / 3.
- `IceBeam` and `FlameTorrent` need no change; `Thunder` and `MiasmaBeam` have no subclass.

## Implementation phases

Each phase ends with `gradlew.bat core:test`, a diff review and a commit.

### Phase 1 — Only strikes freeze the caster

Files: `skills/HitData.java`, `skills/Skill.java`, `systems/CombatSystem.java`,
`animation/AnimController.java`, `systems/Encounter.java`.

Manual check: a strike still freezes both sides; a beam or a point-blank projectile no longer
freezes you; the beam ends on time.

### Phase 2 — Gentler decay and repeat stuns

Files: `components/ActionController.java`, `ActionControllerTest.java`.

| Test | Asserts |
|---|---|
| `stunDecaysPerHit` (changed) | `stun(10)` then `stun(100)`: neutral after exactly **95** advances (was 80) |
| `decayStopsAtTheFloor` | `stun(1)` x12, then `stun(100)`: neutral after exactly 50 advances |
| `restunCountsForTheComboButNotDecay` | `stun(10)`, `restun(10)` x3: `comboHits()` is 4, then `stun(100)` is neutral after exactly 95 advances |
| `restunUsesTheScaleOfTheHitItFollows` | `stun(10)`, `stun(10)`, `restun(100)`: neutral after exactly 95 advances |
| `restunKeepsTheLargerValue` | `stun(20)`, `restun(5)`: neutral only after 20 advances |
| `restunInterruptsTheAction` | begin, `restun(5)`: handle is `interrupted()` |

Manual check: a four-hit burst holds its target noticeably longer than before.

### Phase 3 — Split and repeat hits

Files: `skills/SkillInstance.java`, `systems/CombatSystem.java`. No behaviour change yet: every
caller still passes `0, 1, false`.

### Phase 4 — Beams tick

Files: `skills/instances/BeamInstance.java`, `skills/HitData.java`.

Manual check: a beam deals its damage in six steps that add up to the old single hit; a target
walking in late takes fewer; the victim shudders each tick and cannot act until after the beam;
the combo counter climbs to 6;
hitting an enemy mid-beam stops its damage; Ice Beam freezes once; Flame Torrent with Overheat
still ignites the row once.

### Phase 5 — Docs

`SPEC.md`, `CLAUDE.md`, and the status line of the step 1 design doc.

## Out of scope

Per-skill tick rates, beams that sweep or can be aimed, block and parry (step 3), asymmetry,
counter-hit, post-stun invulnerability, manual links, knockback.
