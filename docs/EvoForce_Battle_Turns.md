# Phase 10 — Battle turns

Phase 10A implements the shared clock, entry gates, turn events, draft creation
and HUD counters. Phase 10B implements player and enemy cooldowns.
Phase 10C adds explicit status applications, fixed-step timing and turn hooks.
Phase 10D migrates buildup and single charges.
Phase 10E migrates Power Up, Magic Up and Miasma.
Phase 10F migrates Venom and Frostbite.
Phase 10G migrates periodic stacks. Phase 10H ties Overcharge to the shared turn.

## Clock ownership (as built)

Encounter owns the shared turn number and phase. Both teams use this number
for turn effects. Show it at the top center in combat and during planning.
Combat time pauses during planning. A player can extend combat past full mana.

Initial entry starts Turn 1 in planning. Run the start-of-turn steps below
without ending a previous turn. Confirming or leaving with no assignments
starts combat on that same turn. A pass still spends the planning opportunity
and empties mana. Leaving cannot undo a turn transition.

The next turn begins when the encounter accepts a request to open skill
selection from combat. Check the mana gate and pending burst before starting.
Reject duplicate requests during the transition or planning. Browsing, undo,
field inspection and returning from field inspection never advance turns.

## Resolution order

In Phase 10A each trigger snapshots living participants, player first then
enemies in roster order. The payload is the integer turn number. The hooks
are `ON_TURN_END`, `ON_TURN_START` and `ON_COMBAT_PHASE_START`. The last
runs after the staging exit animation. Phase 10C snapshots active status types
and turn durations for all participants. Status end hooks run before turn-end
listeners. Only unchanged durations from the snapshot are then consumed.

1. Finish the current simulation tick. Check the outcome and entry gates.
   Accept at most one transition and suspend ordinary combat updates.
2. Snapshot living combatants, active status types and expiring turn charges.
   Evaluate end-of-turn effects against this snapshot, including effects with
   one turn left. Use stable battle order (player, then enemies in roster order).
3. Resolve end-of-turn damage, healing and triggered reactions. Resolve the
   whole batch before deciding the outcome.
4. Consume one duration charge from each eligible turn effect present at
   step 2. Preserve new applications and refreshes made during resolution.
   Remove expired effects and run their cleanup once. Expire Bargain returns.
5. Check the outcome. If the battle is decided, skip the next turn and draw.
   Use living combatants for this decision even if death animations are pending.
   Preserve defeat priority if both sides die. Allow death visuals to finish.
6. Advance the number once and enter planning. Run start-of-turn effects,
   resolve their consequences and check the outcome again.
7. Capture the resulting budget, statuses and available skills, then draw
   the hand once. Start combat on confirmation or pass. Neither path ticks
   turn durations or advances the number again.

## Cooldowns (Phase 10B as built)

Each skill defines one nonnegative whole-turn cooldown. Zero is immediate. For a positive cooldown N, a player
cast on turn T skips the next N draws and becomes eligible on T + N + 1.
A 1T cast on Turn 1 skips Turn 2 and can appear on Turn 3, even after a pass.
Direct casts and burst casts explicitly start cooldowns. Loading alone does not count.
Enemy skills recover continuously at six combat seconds per cooldown turn,
measured from use. This recovery never triggers shared turn events.
Both trackers belong to Caster. Player availability updates before turn-start
listeners and the draw. Neither exit changes cooldowns. Enemy recovery advances with combat time. Basic attacks recover independently in 0.75s.

## Tempo (Phase 10H as built)

Overcharge 6 activates on Turn 6 and later for both teams. The skill can be
newly drawn, already staged or loaded in a previous turn. Each cast captures
the shared turn before cast reactions. Each burst member receives its own
execution turn. Projectiles keep that value through impact. Neither waiting
in combat nor previous casts change the threshold.

Volt Lance uses this condition for its 1.5-second stun and Lightning tile.
Its normal damage, mana cost and cooldown remain unchanged.

## Status lifecycle (Phase 10C as built)

Use explicit timed, stacked, turn or persistent applications in skill definitions.
The factory validates combinations and creates a new status per target. Keep
one lifetime per status type in the catalog. Reapplication preserves elapsed
pulse ticks. Poison reapplied at tick 48 still pulses on tick 60 using the full
merged count. Expiration, removal and death detach event listeners immediately.

## Persistent effects (Phase 10D as built)

Time and turn changes preserve buildup and unspent charges. Death clears both.
Thresholds resolve on first application and on reapplication.

- Three Freeze stacks become Frozen for 180 combat ticks. Further Freeze
  applications during Frozen neither extend it nor start new buildup.
- Two Combustion stacks immediately detonate once for 50 base damage and
  ignite the tile. The inspector shows progress toward both thresholds.
- Shield retains one charge on recast. Status and panel damage bypass it.
- A lightning skill hit primes Conductive. The next status tick consumes it
  for 15 base damage and electrifies the tile.
- Gravity consumes the next voluntary movement attempt. Chill lasts until spent.

## Turn effects (Phase 10E as built)

- Power Up and Magic Up each grant three turns of their existing triple
  multiplier. Reapplication resets that effect to three. Neither duration
  nor strength stacks. The two effects can coexist. Both skills have 3T cooldowns.
- Miasma Beam applies or refreshes two turns of Miasma. At turn end, deal 4 damage per
  distinct active harmful status on the target, including Miasma itself,
  then spend one charge. Use status classification, independent of HUD
  visibility. Five Poison stacks count once. Miasma alone guarantees at
  least 4 damage against defense. Apply normal
  defense to the total with a floor of 4 before other damage reactions.
  Miasma leaves player mana and enemy cooldown recovery unchanged.

## Action charges (Phase 10F as built)

Both effects accept explicit stack counts. Reapplication adds stacks.
Time and turn changes leave them intact. Each action consumes a charge
before immediate damage so a reaction cannot reuse the last stack.
Damage values below are before defense.

- Venom spends one charge per actual cast, including basics and each executed
  burst skill. A multi-hit cast counts once. Loading, failed inputs and
  individual hits consume nothing. Damage is 6 per charge.
- Frostbite spends one charge for a successful voluntary step or a skill
  moving its own caster, including an outbound strike dash. Damage is 4 per
  charge. Count the dash once regardless of distance or hits. Failed steps,
  zero-distance moves, forced displacement and automatic returns cost nothing.
  A strike can trigger Venom on cast and Frostbite on movement.
- Lethal Venom stops the skill before spawn and cancels pending burst casts.
  The committed card and cooldown are spent. Lethal Frostbite on a dash
  stops the strike before its hit.
- No current catalog skill grants either status. Venom Bomb applies Poison.

## Periodic stacks (Phase 10G as built)

- Burn consumes one stack per combat second for 5 damage and keeps its
  healing reduction. Poison consumes one per second and deals 3 times the
  pre-tick stack count. Fire Blast grants five Burn stacks on a successful
  roll and Flame Torrent grants four.
- Regen grants eight stacks of 6 HP. Each half second consumes one stack.
  Queued heals retain their original amounts in order of application.
- Seed Bomb direct hits add three Sap stacks. Each second, one stack heals
  its living caster for 15 HP and drains 1 MP from the victim if available.
- Metabolize consumes one stack per second even at full mana, restoring
  1 MP when possible. Each effect keeps its partial interval on reapplication.
  Planning pauses all pulse clocks.

## Boundary checks for implementation

- Reapplying a buff with one turn left restores three. Reapplying at three
  leaves three. On the next ordinary turn boundary it falls to two.
- Miasma plus Poison plus Burn yields 12 base damage even when Poison has
  multiple stacks. A beneficial effect contributes zero. The last Miasma
  charge still deals damage. A lethal tick must not open an empty battle.
- Damage from a cast and its movement can each spend one charge. An interrupted
  strike that never moves spends no Frostbite. No event can spend an already
  consumed final charge.
