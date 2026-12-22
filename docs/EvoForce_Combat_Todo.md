# EvoForce — Running TODO

## Current review list

**Next — player status indicators.** Make active effects and stack counts easy to read during combat. Check for clutter alongside sprite effects and the HUD.

**Keep enemy indicators as they are.** More than three statuses rarely occur. Revisit icon cycling only if overflow becomes common.

### Review after playtesting

- Compare Flame Claw against `lwjgl3:run -PlegacyClaw` for blade edges, attachments, hitstop, bloom and character overlap before retiring the comparison path. Check the wake through contact at low and high frame rates, the dissolve after gameplay ends and cleanup on mid-effect exit. Review the retuned reward spiral.

- Check combat pacing, hit flash, Flame Claw contact hold, Strike recoil, skill balance and combo routes against feedback from the Windows build.
- Investigate accidental reward claims and input handling across screen transitions.
- Review [Strike home occupancy](#strike-home-occupancy) and [Electro Ball field interruption](#electro-ball-field-interruption).
- Check whether Overheat, Surge and Cultivate are clear in battle. Reconsider poison target highlights and the alternate Stun visual.
- Standardize typography in staging and across the game.

### Longer-term ideas

- Browse the hand in field view and preview targeting on the full battlefield.
- Review burst capacity and balance, plus Advance Skill recipes, card fusion and cinematic execution.
- Assess incentives to delay staging under player-controlled turns.
- Expand traits and explore evolution.

## Earlier combat notes — verify against SPEC.md before acting

Collected from the design discussions for the combat update (steps 1 to 3). Nothing here is
scheduled. Items are grouped by kind, and within a group roughly by how soon they are likely to
matter.

Where things stand: step 1 (hitstun, hitstop, links, combo anchor) and step 2 (ticking beams,
gentler decay) are implemented on branch `combat-hitstun-links`. Step 3 (block, parry, guard
bar, shader barrier) is implemented there too and recorded in `EvoForce_Block_Parry_Design.md`;
its lockouts are switched off and its numbers are untested in play.

## Loose ends to close before merging the branch

| Item | Detail |
|---|---|
| ~~Commit the last-tick beam stun~~ | Done (`cc427ce`). |
| Review the starting deck | `sessions/PlayerProfile.java` includes Flame Claw alongside Wind Strike as a thirteenth card for visual playtesting. Check both strikes on hits and misses before deciding the final lineup. |
| Decide the combo counter's future | It is a debug line drawn from `FpsHud`. Either keep it as debug or give it a real HUD element. |
| Remove the damage log line | `DamageSystem.apply` prints `[dmg] ...` on every damage event. With ticking beams that is six lines per beam. |
| ~~Update the test list in `CLAUDE.md`~~ | Done. |
| Merge `combat-hitstun-links` into master | After step 3, or earlier if you want steps 1 and 2 on master first. |

## Decisions you deferred

1. **Parry reward.** You floated two: building a combo meter, or faster startup plus
   invulnerability frames on your next action. Step 3 only fires `ON_PARRY`; the reward and any
   traits that react to a parry come after.
2. **Counter-hit reward.** You want one (hitting an enemy during its startup) but had not
   decided what it gives.
3. **Player and enemy asymmetry, and armour.** Enemies obey every rule the player does. Several
   enemies can chain stuns on the player and an enemy beam holds the player for its full window.
   Decay used to be the guard against this and is now mild (5% per hit, 50% floor). This is the
   item most likely to need pulling forward.
4. **Invulnerability after hitstun.** A few safe frames when recovering from a stun, so being
   hit once does not guarantee being hit again.
5. **Whether holding block needs a stronger cost.** A held block negates everything. You said
   the meter running out should be deterrent enough, and that you may revisit it.
6. **Advanced Skills (deferred).** When a burst queue matches a recipe, animate the
   matching cards collapsing into one Advanced Skill card in the queue. Before building
   this, decide how order, overlapping recipes, card consumption and cooldowns work.

## Mechanics still to build

1. ~~**Manual links.**~~ Done: any press cancels recovery, hit or whiff, and a step is an action.
   Parked follow-ups: hit-only cancels if always-cancel proves too strong, and a per-skill link
   window on `FrameData`.
2. **Knockback and walls.** `Effect.KNOCKBACK` is reserved and does nothing. Includes what
   happens when a knocked-back target meets the grid edge or another combatant.
3. ~~**Strike dash range.**~~ Implemented per-skill maximums, including cultivated Verdant Fang.
4. ~~**Dashing onto an occupied tile.**~~ Strikes stop before the first occupant. A new
   blocker invalidates the committed dash without redirecting the hit.
5. **Aura and zone durations in turns.** You wanted these measured in turns rather than seconds.
6. **Juggling.** Discussed as a direction; no rules settled.
7. **Per-skill beam tick rate.** All beams tick every 7 active frames. A skill-level setting
   was left until a skill needs it.
8. **Enemies that block.** The guard will live on the controller every combatant has, but no
   enemy AI uses it.
9. **Using columns and position in skill design.** You noted this may come down to the design
   of individual skills rather than a system.

## Tuning passes (numbers that are first guesses)

| What | Where | Current |
|---|---|---|
| Stun decay | `ActionController` `DECAY_STEP`, `DECAY_FLOOR` | 5% per hit, 50% floor |
| Hitstun and hitstop per shape | `skills/HitData.java` | Strike 32/15, Projectile 16/5, Lob 27/6, Beam 27/5 |
| Frames per shape | `skills/FrameData.java` | Strike 6/12/6, Beam 9/42/7, Projectile and Lob 6/1/12, Aura and Zone 4/1/6 |
| Basic attack | `skills/catalog/WindSlash.java` | Frames 3/1/4, hit 11/2 |
| Beam last-tick stun | `BeamInstance.LAST_TICK_STUN` | 1.5x |
| Hurt flash | `AnimController` `HURT_FLASH_PEAK`, `HURT_FLASH_TIME` | 60% white, 0.25 s |
| Hit shake | `Player.HIT_SHAKE` | 5% of sprite width |
| Guard and parry | `ActionController` | Window 12 frames, hold 3 s, refill 1 s, lockouts off |

Skill-by-skill deviations from the shape baselines have not started: only the basic attack
overrides its defaults. That was the original point of the baseline design.

## Things to watch that may turn into work

1. **The hurt flash restarts on every beam tick**, so a target in a beam stays mostly white.
   The fix, if wanted, is to flash on the first tick only.
2. **Anything that reacts to a damage event sees six events from one beam.** No trait misbehaves
   today, but a "when damaged" trait would trigger six times.
3. **The voluntary step tween is not frozen during hitstop**, so a combatant hit mid-step finishes sliding
   while otherwise frozen.
4. **A caster who is frozen or silenced when their action ends goes home**, and the rest of the
   burst fires from there.
5. **Enemy pacing.** Enemies commit to every cast now; their random walk may look stiff.
6. **Small-damage beams.** A beam whose damage after defence is below its tick count deals 0 on
   every tick but the last. None of the four beams is close.

## Art and presentation

1. **Attack, cast and hurt strips for the monsters.** Only idle strips exist. Until they are
   drawn, windup and release poses, the frozen striker's "connect" frame, and the stunned pose
   are all invisible, and a stunned target is unreadable once its flash fades.
2. **Shield colour variants.** The concept sheet shows Arcane, Aether and Nature; step 3 builds
   the default only.
3. **Sound.** Hit, guard, parry, periodic damage and enemy death cues are implemented. See [listening checks](EvoForce_Sound_Design.md#listening-checks) for the remaining mix review.
4. **Lob as its own shape.** It is `Shape.PROJECTILE` with a lob config. Promote it to
   `Shape.LOB` only if it needs more than its own numbers.

## Strike home occupancy

Evaluate reserving the original tile during a Strike combo. Another combatant can currently occupy
it before a normal return or interrupted recoil, especially during extended hitstop. Decide how
reservation should affect pathfinding, displacement and targeting before changing occupancy.

## Electro Ball field interruption

Electro Ball's landing interrupts through lob hitstun. Its periodic cloud copies the Stun chance
but uses Zone hit data (0/0), so a successful Stun can leave an existing cast running. Decide how
to interrupt on successful Stun without making every ordinary damage tick interrupt.
