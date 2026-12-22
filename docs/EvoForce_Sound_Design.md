# Evoforce sound design

## What the player should hear

Magic should feel tangible. A blocked strike lands against something solid. A parry
makes the force disappear. Moving through the hand feels like touching cards inside
a magical interface. Aim for roughly 70% fantasy and 30% digital precision as a
creative direction. This ratio does not describe mixer settings.

Ask what the player must recognize without looking away from the battlefield. Give
each sound one main job. These families guide recording choices. The independent
volume buses remain gameplay, combat, UI and music.

| Family | Character | References in the game |
| --- | --- | --- |
| Physical | Short contact, controlled weight | Guard block, Soft Kick damage |
| Arcane | Air and clean, moving tones | Cleansing parry, shared mana chime |
| Tactical | Close, precise, tactile | Stylish cursor, Fantasy tap, hand slides |
| Reward | Upward motion and a sense of resolution | Pew Punch, enemy release, quest reveal |
| Danger | Short air sweeps, downward gestures, clear rhythm | Strike warning, health alerts, guard break |

## Attention and repetition

- Let critical health, imminent Strikes and guard break cut through. Check a busy
  exchange before raising levels. An individual peak cap cannot guarantee mix headroom.
- Keep frequent confirmations small. A kill adds a little resolution. Reserve richer
  layers for mastery, rare rewards and bosses. Stronger feedback can come from contrast.
- Keep recognizable notification pitches stable. Use multiple takes for repeated
  gestures. Listen for identical consecutive takes, timing drift and late tails.
- Match the first meaningful transient to contact. Check at gameplay pitch. Check
  whether the next accepted voice can cut into a loud tail.
- Limit metallic ringing, abrasive static, deep rumble and piercing menu tones.
  Prefer a clear magical release over a physical crash for an ordinary kill.
- Use silence for unchanged focus. In a deck-building run, browsing is often the
  most repeated interaction. Let the physical part vary while the cursor pitch
  stays recognizable. Reserve larger gestures for assigning, undoing and committing.

## Current cue decisions

| Event | Treatment | Intent |
| --- | --- | --- |
| Hand index changes | Quieter Stylish cursor and three shuffled 66 ms synthesized card slides | A dry edge and soft friction suggest a card passing under the thumb |
| Other staging moves | Existing Stylish cursor and Fantasy tap | Keep orientation when crossing zones |
| Direct enemy hit | Epic Pew Combo 01–04 at double pitch | One family of short reward attacks. Take 04 loses 216 ms of source lead-in |
| Enemy death | Existing damage cue plus 380 ms of Positive Shimmer 02 | A magical release during the fade. An ordinary group kill earns one accent |
| Direct player damage | Epic Soft Kick 01v4–v6 | Short physical consequence |
| Burn or poison | 110 ms pulses. Player falls toward G3, enemy rises toward C♯5 | Convey direction without replaying a full hit each second |
| Strike mark appears | 162 ms Dash Flicker Short 01 on gameplay bus | Calls attention to a committed Strike. The mark identifies the attacker |
| Combat starts or resumes | 150 ms airy lift from D4 toward A4 | Close the planning gesture when the overlay has finished hiding |

The kill and Strike cues use trimmed Anime Game recordings. The Strike
swish suggests motion while the marker identifies the attacker. Give the hand
slide more presence than the pitched cursor when browsing. Harmonic relationships are creative starting points. Keep the
half/full mana relationship intact. Avoid imposing a key on every impact.

Player death already goes straight to defeat and clears pending feedback.
Victory waits for enemy fades and gives way to the reward offer when applicable.
Keep this separation when adding skill-specific audio later. See [the runtime
contract](../SPEC.md#sound-and-mixing) and [SoundBank](../core/src/main/java/com/silverignis/audio/SoundBank.java).

## Local sound work

Use Python 3.12 with [the audio dependencies](../tools/requirements-audio.txt).
Run from the repository root. Use the project interpreter in place of python
if the environment is inactive. The game needs only its packaged assets.

```powershell
python tools/audio_index.py --build
python tools/audio_index.py pewcombo punch --onset 30
python tools/audio_index.py shimmer --tail 900 --treble 0.35
python tools/audio_recipes.py
python tools/audio_recipes.py --combat
python -m unittest discover -s tools -p test_audio_tools.py
```

The index scans the three ignored pack directories. Pass `--packs PATH` to
either tool when they live under another checkout. The SQLite cache in
`build/audio-index.sqlite3` stores relative paths, modification times, sizes
and measurements. Rebuild after changing the library. Unchanged files reuse
measurements and missing paths drop out. Search terms match the path together.

Onset is the first sample reaching 5% of peak. T95 is the time to 95% of
total energy from the file start. Both are in milliseconds at source speed.
Centroid is in Hz. Bass and high columns show energy fractions below 250 Hz and
at or above 3 kHz. Peak and whole-file RMS are in dBFS. Use these to shortlist
recordings and compare them in context. Silence lowers whole-file RMS.

Recipes render six original cues to `build/audio-recipes`. The optional
`--combat` adds the 15 pack-based combat clips using both Anime
libraries. Edit the recipes before rebuilding. Compare output against the
runtime files and promote only intended changes. `--output assets/audio`
overwrites the corresponding live assets. Do not commit source packs or the index.

## Listening checks

1. Browse a full hand repeatedly. Cross into details and visit a modal. Listen for
   one cursor attack per move, a soft texture only between cards and silence at the edge.
2. Pass, then commit on another turn. Check the lift at control return. Compare it
   with the attack warning and make sure they remain distinguishable.
3. Watch a Strike declare, get interrupted, then declare again. Try two enemies
   and a planning pause during a mark. A persistent mark should stay quiet.
4. Compare a beam combo with burn, poison and direct damage on both sides.
   Listen for late fourth hits and whether periodic pulses cover low HP.
5. Compare a single lethal hit, a group kill, final enemy into rewards, and
   player defeat. Check both a quiet room and a busy encounter before tuning.

## References

[Gameplay's interview with Darren Korb on Hades](https://lawson.media/shows/gameplay/episodes/hades-game-music-sound-design-darren-korb-supergiant-games)
informs the emphasis on player feedback and leaving room in the mix.
[The Hades II weapon sound discussion at AirCon26](https://www.youtube.com/watch?v=kxmZlkW2Y2A&t=2095s)
is a reference for repetition review. The cue choices and listening checks here are specific to Evoforce.
