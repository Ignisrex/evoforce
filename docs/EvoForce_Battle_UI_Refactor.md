# Evoforce battle UI

Review battle UI at 1920x1080 (minimum target), 2560x1440 (primary) and 3840x2160 (4K). Check readability at native size and after a window resize.

## Phase 1 as built

GameScreen controls visibility. BattleHud owns the gameplay stage, shader and shared
card font. It refreshes from the player and encounter, advances visual actions using
render delta, then draws outside the battle VFX pass. The FPS and combo readout
stays separate. Tucking the staging overlay reveals the HUD over the frozen field.

SlotsHud keeps three stacks with the existing raised middle slot. Each stack keeps
its front card and reuses deeper cards. ButtonSlot caches an immutable snapshot
until its contents change. LoadedHud keeps the vertical queue beside the attacks.
Released cards animate in their own group, leaving the next queue independent.
SkillCard uses an opaque face for the top card and a dark keycap for its prompt.
BasicAttackHud shares that frame. During cooldown only the icon dims, and a thin
cyan bar fills across the top inset before disappearing at readiness.
The stack count uses the same keycap treatment. Staging retains its layout.

InputPrompts defaults to keyboard and follows new presses. Switching devices while
holding the same logical action updates prompts without generating a second press.
Keyboard labels come from KeyboardInputSource. Controller labels use Xbox conventions.

| Action | Keyboard | Controller |
| --- | --- | --- |
| Skill slots | 1 / 2 / 3 | X / Y / B |
| Basic attack | J | A |
| Hold to load | E | RB |
| Execute burst | R | RT |
| Open staging | Q | LT |
| View field | Tab | RB |
| Guard | Left Shift | LB |
| Confirm / cancel / undo | Enter / Escape / Backspace | A / Back / LB |

## Regression checks

1. Open staging, assign several cards to one slot, tuck and restore the overlay.
2. Verify that the first staged card is visible on top and that replacing a card
   without changing the stack size updates the icon.
3. Hold load, queue two skills, switch devices without changing the queue, then
   release the modifier. Verify the queue persists and press R or RT to execute. Check the origin prompts, fly-out and subsequent load independently.
4. Check basic attack cooldown, resize, leave battle and enter another encounter.
5. Run core:test and lwjgl3:compileJava with the Java 25 wrapper.

## Roadmap

### Phase 2 as built. Reactive cards

CardEffect uses immutable Overheat, Surge, Cultivate and Overcharge parameters shared
with combat. ManaPool.canSpend, Surge.matches and Overcharge.activeOn are the read-only checks.
Overcharge uses a pale gold rail with two smooth white currents and a short
entry sweep on the combat slot and burst queue. Staging keeps frames quiet
and marks the glossary entry ACTIVE from the threshold turn onward.
Cultivate.ready reads the caster's use count for that skill. When the next
cast qualifies, two vines grow up the sides of the combat or loaded card and
settle after 0.64 seconds. Staging marks the glossary term ACTIVE.
BattleHud owns one shared card effect shader. Persistent CardEffectFrame actors
track onset and fade, and reset when the underlying skill changes.
Keep resource spending in the simulation. Show subtle rising fire for Overheat
and short electrical arcs for Surge between artwork and prompts. Keep effects
local to actionable cards. Use a brief transition into readiness, then quiet motion.
Keep a distinct static edge treatment so a still frame conveys readiness.

Flame Torrent costs 2 MP to stage. Overheat checks for an additional 3 MP when
the instance starts. Current mana can indicate readiness for a direct cast.
Avoid guaranteeing future mana for every queued card. Arc Bolt qualifies for
Surge when loaded third. Show the opportunity while loading with two cards
queued and preserve the position cue on the qualifying loaded card.

### Phase 3 as built. Resources

The upper-left panel groups HP, mana and guard over a dark backing. Current HP
updates immediately. An orange damage trail drains after a short hold and clears
on healing. Critical health starts at 25%. The mana row shows charging, the
current staging button when available, full charge, burst blocking or the field
view indicator. Violet debt counts down until mana can refill.

Guard uses eight segments with a low warning, block and parry feedback, and a
brief break indicator independent of the actual guard lockout. The compact status
tray prioritizes debuffs and wraps at seven per row. Stacks above one show their
total. Cast-blocking statuses and released bursts dim filled slots, while steps
and recovery leave them steady. The vertical burst column stays beside the attacks.
Ordinary enemies retain their existing world labels. Revisit a dedicated boss
display when designing bosses.

### Phase 4 as built. Staging rules and navigation

Each visit edits a draft after Bargain returns expire. View Field shows committed
cards without reactive frames. Assign only from hand or detail. Undo refunds the
original price and Chill, returns the card to the end of the hand and leaves
other picks at their original prices. Stack focus removes its tail.

The hand and detail price share the exact assignment preview. Prepaid cards show
mint 0 MP. Cyan prices include Chill discounts. Free picks can follow borrowing.
Paid picks must permit the full new shortfall. Violet projected debt is separate
from remaining mana. A failed assignment shakes the hand card without changing
the draft. Leaving defaults to Keep Editing. Confirming either exit spends the bar
and begins combat on the current turn. Only commit spends Chill and creates debt.

### Phase 5. Staging presentation

Phase 5A (as built) keeps separate Scene2D layers for operator, details,
target preview, stacks, field hint, hand and dialogs. Successful draft edits invalidate
the draft panels. Focus movement reuses hand and stack actors. Card wrappers
animate independently of layout. The existing proportions remain for this step.

Use the concept mockup for hierarchy only. Keep the existing visual language.
Phase 5B (as built) adds the Beastkin portrait and trait entry, a centered
segmented mana bar and current effects. Cyan represents mana retained after the
highlighted pick and blue represents the cost. Projected debt is violet.
The status summary prioritizes Chill, then harmful effects, then buffs. When
more than four are active, the fourth position reports overflow. Full inspection
is available from Active Effects. Existing combat and staging bindings remain unchanged.

Phase 5C (as built) centers up to six non-overlapping cards. The navigator
drives a clipped horizontal row with hidden counts on either side. The art
window displays the same skill icon used in combat. Hand and detail stats use direct damage or healing
when available. Cooldown appears once in the detail panel.

Phase 5D (as built) keeps skill descriptions visible while browsing. Focus
the detail pane to inspect keyword values and status definitions. Direct effects
show their chance, duration or stack count as applicable. The player can still
assign from detail. No additional cost breakdown is shown.

Phase 5E (as built) expands one card per stack. Other entries retain their
names in execution order. Up and down inspect cards. Left and right switch
stacks and clamp depth. Down past the last card returns to the hand. Esc or
View closes a modal first, otherwise returns from inspection to the hand.
Only the hand opens leave confirmation. Undo names and removes the final
card of the focused stack, even when inspecting an earlier card.

Phase 5F (as built) opens a five-row scrolling inspector from either header
panel. The player can compare effects and traits against the visible hand.
Up from a stack's first entry reaches Active Effects. Left and right switch
header panels. Confirm opens or closes the list. Back closes the list first.
The effects inspector distinguishes reserved Chill from available stacks,
shows remaining time or stack count, and includes effects beyond the summary.

Phase 5G (as built) consolidates contextual prompts into a device-aware
footer. Stack undo identifies the actual tail, and View Field shows a single
return prompt. Review summarizes the loadout, Chill and debt. Discard & Leave
preserves the old loadout and defaults to Keep Editing. Both dialogs explain
the turn and mana cost. Hand cards are slightly shorter to clear the footer.

Phase 5H (as built) animates assignment and undo between the displayed
drafts. The hand closes gaps without changing card order. Rapid undo redirects
the transfer from its current position. Offscreen returns travel to the edge
count. The cursor uses a short ease-out for nearby changes, a local fade for
panel changes and a steady outline at rest. Mana text follows the draft
immediately while the bar eases to the new balance.

Phase 5I (as built) centralizes staging geometry in StagingLayout. The darker
field and quieter panel edges leave gold focus and the shared Execution Stacks
panel visible. Portrait cards show numeric cost in a quarter circle at the upper left. Green
means discounted or free, red means unaffordable and violet means borrowing.
Frost indicates Chill. Violet strands indicate borrowing. The header switches
to a proportional violet debt bar after assignment. Confirm opens review.
Stack inspection animates over 110 ms and arrivals settle over 75 ms.
Detailed cost breakdowns remain deferred.

### Skill card faces (as built)

Hand and expanded stack cards use the combat icon from Skill.getIcon().
The staging shader draws the elemental diamond, clipped frame, divider
and conditional cost corner. Scene2D fits the icon inside the card while
preserving its proportions. The [illustration study](Card-Art-Review.md)
records ideas for future custom art. Labels still use the live draft. The small combat slots retain their icons
and use a faint neutral top edge. Overheat concentrates color in moving
flames along the sides and bottom. Surge retains the blue electrical arc.

### Phase 6. Target preview (as built)

Skill descriptions include their mechanic definitions directly underneath.
StagingTargetPreview stays visible in hand, stack and detail focus. Damage,
healing, cooldown and status values stay at the bottom of the detail pane.
Definitions use the description type with spacing between entries. The cyan diamond starts
in column three, second row from the top. This example omits opponents. Strikes show the maximum dash for the next cast,
including cultivated range. A nearer occupant shortens the actual dash. Empty selections, inspectors and confirmation dialogs hide the miniature.

SkillTargeting resolves the base pattern from the definition and origin.
Filled panels indicate beam or strike coverage. Arrows mark projectile paths,
the cyan chevron shows a dash, and the dotted arc shows a lob landing.
Zones have a diamond and pull zones add inward arrows along cardinal rays.
Self effects mark only the caster. Motion runs on presentation time.

Future work includes battlefield projection and browsing the hand in View
Field. No field controls changed in this phase.

### Phase 7. Persistent burst queue (as built)

E or RB modifies each slot press, including buffered presses. Loading during
recovery leaves the current action intact. Release preserves the queue.
R or RT commits the sequence. Ordinary casts still work while cards are
reserved. Staging commit and cancellation preserve reservations. Draws omit
loaded skills before sampling and the queue has independent storage with no
capacity limit. Cooldowns begin on cast.

### Phase 8. Advanced Skills (deferred)

Track burst recipes and the card transformation animation in the
[combat to-do list](EvoForce_Combat_Todo.md#decisions-you-deferred).

### Phase 9A. Floating combat numbers (as built)

Direct hits update one total per target until the combo ends. Changa One Italic numerals
with a navy ink contour travel behind the target over 15 ticks
(left for players, right for enemies). Healing rises to the rear and incidental numbers fall to the rear. Follow-up hits
keep the original flight and pulse the total in place.
Warm ivory indicates enemy damage, coral indicates player damage, mint with a
plus sign indicates healing and smaller lavender numbers show incidental damage.
Numbers reflect actual HP changes. Repeated hits briefly enlarge the total.
The final value holds for 350 ms and fades over 250 ms of combat time.

### Phase 9B. Hit readability (as built)

The hurt flash fades from 60% white over three combat ticks, even in hitstop.
Hits less than 12 ticks apart peak at 18% and never restart an active pulse.
Status damage still skips the hurt pose and flash. Hitstop, sprite shake and
pose holds are unchanged. Directional recoil and comic accents are deferred.

### Phase 9C. Pacing (as built)

Shorter windups and the original hitstun apply equally to manual and queued
casts. Dash strikes hit eight ticks after the initial dash. See the [timings and combo audit](EvoForce_Combo_Audit.md).

### Phase 9D. Enemy intent (as built)

Enemies commit before casting. The next 6 simulation ticks (100 ms) show a red-amber
glow over the full threatened path, then normal startup begins. Strikes show
only hit tiles. Lobs and zones show the landing tile. Overlapping warnings
use the strongest tint and override normal skill glow. Self auras skip intent.
Moving away succeeds as a dodge if the attack misses. The enemy stays put and
keeps its original aim. Displacement, stun, death or a blocked action cancels
the warning and resets the decision timer without starting cooldown.

### Phase 9E. Guard and parry (as built)

Guard lasts 120 ticks and recharges from empty in 75 ticks. A translucent steel-blue panel wraps around the front of the defender at waist height, with the block ripple starting at the center of the panel. The rim and parry ring use smooth edges. Fractures spread from the rim and seed short-lived motes of cyan dust that scatter in all directions on exhaustion. Fractures appear
on the barrier at half meter and deepen with an amber pulse at a quarter.
Exhaustion shatters the barrier and shakes the battlefield for 120 ms.
The HUD stays stationary. Parry adds a white-cyan flash, expanding ring and
radial sparks. Ordinary blocks retain their ripple.

### Phase 9F. Enemy readouts (first pass)

The enemy's idle body width sets a stable overhead anchor. HP stays below the
feet. Three icons and +N mark eligible effects. Use stable order within groups.

1. Conductive, Freeze buildup, Combustion, Poison
2. Power Up, Magic Up, Gravity, Venom, Frostbite
3. Burn, Regen, Sap, Miasma

Shield retains its skill visual. Stun uses electrical sparks. Freeze accumulates
frost along the sprite silhouette. At one and two stacks the combat icon shows the count. At three, frost reaches the upper body and the icon clears on both sides. Mana-only effects stay off enemy rows.
Flame Claw applies one stack per hit. Stacks persist until the second stack detonates them.
Keep attack space clear in front. Keep the rearward damage path.

### Future status work

- Consider rotating three-icon pages for six seconds on the primary page and
  three on later pages. Crossfade whole pages distinctly from individual expiry.
- Revisit shared status descriptions when the final copy is ready.
- Revisit Shield consumption feedback, orbiting angular daze stars for Stun,
  and violet outlines on targets that qualify for Virulence.
- See [Phase 10 battle turns](EvoForce_Battle_Turns.md) for the shared
  turn counter, planning entry rules and planned status lifetimes.

### Phase 9G. Blocked casting (as built)

Occupied combat stacks show a small amber lock while a status blocks casting
(Stun or full Freeze). Steps, recovery, burst playback and staging do not trigger it.

### Phase 9H. Active Effects inspection (as built)

The header pairs combat icons with counts or durations. The inspector repeats
each icon beside its name in the list and detail pane. Cyan identifies the player,
coral identifies enemies, and gold indicates focus. Left/right selects the player
or a living enemy in battlefield order. The sprite strip scrolls beyond five
combatants. Up/down browses every effect,
including those hidden in combat. The selected species and HP stay visible
even with no effects. Only the player accounts for reserved Chill. LB or
Backspace closes the inspector without modifying the draft.

### TODO — Standardize typography across the game

Start with the staging menu. Define shared font families, weights, sizes,
line spacing and resolution scaling for headings, body copy, prompts, labels
and numbers. Apply the same roles to the battle HUD and other screens.
Check readability, wrapping and clipping at 1080p, 1440p and 4K.

### Remaining combat feedback direction

Skip buffer expiry messages. Revisit conditional effects after playtesting.
A settings toggle for combat numbers is a future option.

## Full mana feedback

A blue rim follows the player silhouette at full mana. A strong beat and a
softer echo repeat every two seconds. White hurt flashes take priority.
The rim disappears on spending and stays off while the bar refills.

The half- and full-mana readiness indicators are silent.

## Deferred audio

Revisit navigation, selection, assignment, undo, invalid input, confirmation,
cancellation, conditional readiness and activation,
loading, burst release, guard impact, break and parry. Keep frequent cues short.
