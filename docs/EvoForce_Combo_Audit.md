# Combo audit for Phase 9C

These measurements predate faster projectiles and variable strike dashes.
The strike follow-up below is historical. Adjacent strikes now stay in place.

## Timings after the Phase 9C pacing revision

| Shape | Original startup | First 9C pass | Current startup | Restored hitstun |
| --- | ---: | ---: | ---: | ---: |
| Wind Slash | 3 | 6 | 4 | 11 |
| Straight projectile | 6 | 15 | 9 | 16 |
| Strike | 6 | 18 | 8 | 32 |
| Beam | 9 | 21 | 13 | 27 |
| Lob | 6 | 12 | 8 | 27 |
| Aura | 4 | 9 | 6 | 0 |
| Zone | 4 | 12 | 6 | 0 |

At 60 Hz the basic attack now has a separate 45-tick cooldown. Strike movement
begins immediately. Its first damaging tick is 8. The beam finisher applies
40 ticks of base stun before decay. Hitstop, recovery and active times are unchanged.

The same 2,268-case sweep ran again. All 938 burst cast timelines matched
manual play. At two columns of separation, the margins in ticks are now:

| First cast | Wind Slash | Arc Bolt | Wind Strike | Ice Beam | Seed Bomb |
| --- | ---: | ---: | ---: | ---: | ---: |
| Wind Slash | Cooldown | 6 | 10 | 5 | Gap |
| Arc Bolt | 14 | 9 | 13 | 8 | Gap |
| Wind Strike | 16 | 11 | Miss | 7 | Miss |
| Ice Beam | 29 | 24 | 28 | 23 | Gap |
| Seed Bomb | Reverse gap | Reverse link | Reverse link | Reverse link | 22 |

Margins measure the first free tick after the opener minus the earliest
follow-up impact. Duplicate cards are theoretical timing probes. A reverse
link means the second cast hits first and both impacts share a combo.

- Wind Strike > Arc Bolt > Ice Beam now links at ticks 8, 39 and 53 through 88.
- Arc Bolt > Wind Strike > Ice Beam links at ticks 12, 18 and 53 through 88.
- Arc Bolt > Heal > Wind Strike now links at 12 and 25. Heal adds no hit.
- Seed Bomb > Arc Bolt > Wind Strike hits with the bolt at 21, the strike at 27 and the seed at 37.
- Ice Beam > Seed Bomb still drops. Control returns at 91 and the lob lands at 92.

---

## Archived first 9C pass

The following measurements and recommendations apply only to the previous,
slower version. See the table above for current timings.

## Timing at 60 Hz

| Shape | Startup original / first pass | First pass (ms) | Hitstun original / first pass | Hitstop | Active / recovery |
| --- | ---: | ---: | ---: | ---: | ---: |
| Wind Slash (basic) | 3 / 6 | 100 | 11 / 14 | 5 | 1 / 4 |
| Straight projectile | 6 / 15 | 250 | 16 / 20 | 3 | 1 / 12 |
| Strike | 6 / 18 | 300 | 32 / 36 | 10 | 12 / 6 |
| Beam | 9 / 21 | 350 | 27 / 30 | 3 | 42 / 7 |
| Lob | 6 / 12 | 200 | 27 / 30 | 4 | 1 / 12 |
| Aura | 4 / 9 | 150 | 0 / 0 | 0 | 1 / 6 |
| Zone | 4 / 12 | 200 | 0 / 0 | 0 | 1 / 6 |

Startup ends at release. Flight, zone appearance and aura expansion take additional time.
A strike still dashes on its first tick, so the attacker spends the longer windup at the dash destination.
Only strikes freeze the attacker on hit. Beam hits are seven ticks apart and the last scheduled hit gets 45 ticks of base stun before decay.

## What counts as a link

A follow-up must hit while the target is still in the preceding combo. If control returns on the hit tick, the defender already has an input opportunity. A zero margin fails this test. A margin of 1 means only the earliest legal cast works. Count from tick 0 at first cast. Distance means the difference in column indices, so adjacent is 1.

The table uses two columns of separation, same row, no movement inputs, and earliest legal casts. Values give the number of possible consecutive cast starts for a direct link, derived from first free tick minus second impact tick. R means hits connect in reverse cast order. A dash, range change or different projectile speed can change the result.

| First cast | Wind Slash | Arc Bolt | Wind Strike | Ice Beam | Seed Bomb |
| --- | ---: | ---: | ---: | ---: | ---: |
| Wind Slash | Cooldown | 3 | 3 | Gap | Gap |
| Arc Bolt | 16 | 7* | 7 | 4 | Gap |
| Wind Strike | 18 | 9 | Miss | 3 | Miss |
| Ice Beam | 32 | 23 | 23 | 20* | Gap |
| Seed Bomb | Reverse gap | R | R | R | 21* |

*Repeated cards are timing probes only. Distinct alternatives that connected include Arc Bolt into Fire Blast, Ice Beam into Thunder and Seed Bomb into Venom Bomb. Wind Slash is manual only. Values above assume the first cast hits as measured. They are timing margins, not guaranteed input buffer lengths.*

- **Projectiles reward spacing.** Arc Bolt into Ice Beam has one legal start at distance 1 and four at distance 2. At distance 5 the beam lands first. Wind Slash into Ice Beam fails at 2 but connects at 3. Arc Bolt into the slower Void Collapse works at 1 and 2, then drops at 3 through 7.
- **Strikes change the next target tile.** Wind Strike leaves an adjacent victim. A second one overshoots. At distance 3, Flame Claw hits with its outer tile and Wind Strike follows on tick 58 while the defender is still stunned. Wind Strike into Ice Beam at distance 2 accepts delays of 0, 1 or 2 ticks. Delay 3 fails.
- **Beams are the strongest bridge.** Ice Beam into Thunder produces twelve hits. Ice Beam into Seed Bomb or Venom Bomb breaks exactly on tick 104, the first free tick. The reverse order is powerful. Seed Bomb into Ice Beam hits with the beam on tick 34 and the seed on 41. Delaying the beam by 8 ticks puts the seed first and the beam one tick later.
- **Support fits inside stronger links.** Ice Beam into Heal into Arc Bolt lands Arc Bolt at 91 before control returns at 104. Heal adds no hit and costs ten ticks before the next cast. Arc Bolt into Heal into Wind Strike drops at 41 before the strike lands at 44.
- **Zones can overlap a combo without extending it.** At distance 1, Ice Beam into Frost Trap ticks at 103, one tick before the beam stun expires. The trap adds no hitstun. At distance 2, Void Pull into Ice Beam puts the pull at 81 during beam stun. In reverse order the pull arrives at 144, long after control returned at 104. Separate status restrictions can still affect the defender.

## Three-card routes to playtest at distance 2

| Cast order | Observed direct impact ticks | Result |
| --- | --- | --- |
| Arc Bolt > Wind Strike > Ice Beam | 18, 34, 77 through 112 | Eight hits. The last link is tight after stun decay. |
| Wind Strike > Arc Bolt > Ice Beam | 18, 55, 77 through 112 | Drops on 77, the first free tick. |
| Wind Strike > Ice Beam > Arc Bolt | 18, 61 through 96, 118 | Links and enables third-slot Surge in a burst. |
| Seed Bomb > Arc Bolt > Wind Strike | 31, 41, 47 | Arc Bolt hits first, then the seed, then the strike. |
| Seed Bomb > Heal > Ice Beam | 41, 44 through 79 | Heal fills flight time and lets the seed hit first. |
| Ice Beam > Heal > Thunder | 21 through 56, 94 through 129 | Twelve hits with time for a support cast. |

## Scope and limitations

The desktop probe ran 2,268 encounters using the real skill library, combat system, action timeline and damage triggers. The stationary target had 10,000 HP, zero defense and no AI. Panels started normal. Both combatants started on row 1. The enemy started in column 4 for distances 1-4. For 5-7 the player started in column 0. Positions could change through skills. No reliance on random status procs for the link test.

The sweep covered 13 representative skills at all seven distances, including single casts, ordered pairs, selected three-card sequences and delayed inputs. Manual staged casts used the first legal recovery tick. Basics respected cooldown. Burst cases used the real queue. All 938 matched manual cast timelines. Five three-card cases had an extra damage event from third-position Arc Bolt Surge. A damage event does not necessarily increment the combo counter.

The probe bypassed hand generation and staging costs. It tests timing given available cards. It does not guarantee that a deck can draw a particular sequence, that an enemy will stand still before the opener, or that an opponent cannot interrupt startup. Collision with other projectiles and additional enemies were excluded.

## Balance recommendation

Playtest the current numbers before increasing stun again. In particular, check how it feels to receive consecutive beams. The beam finisher already allows a support cast between two damaging skills. If a beam-to-lob link is desirable, test a one-tick change to lob timing in isolation. Keep manual and burst timings shared.
