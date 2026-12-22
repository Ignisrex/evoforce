"""Render selected Evoforce cues. All times in seconds, at native speed before SoundBank pitch."""
import argparse
from dataclasses import dataclass
from pathlib import Path

import numpy as np
import soundfile as sf
from scipy.signal import butter, sosfilt

from prepare_combat_audio import ROOT, convert

RATE = 48000


@dataclass(frozen=True)
class Clip:
    source: str
    target: str
    trim: float = 0
    onset_fraction: float = 0
    duration: float | None = None
    attack: float = 0
    fade_from: float | None = None
    fade_end: float | None = None
    rms_ceiling: float | None = None


# Rebuild from pack originals, never from an already processed runtime clip.
CLIPS = [
    Clip("AEC_Combat_ClawCombo_P1_Whoosh02", "guard/raise"),
    Clip("AEC_CombatEpic_PunchCombo01_P4_EpicMirrorBreak", "guard/break"),
    *(Clip(f"AEC_Combat_Block_1v{i}", f"guard/block_0{i}") for i in range(1, 4)),
    *(Clip(f"AEC_Combat_Kick_Soft_01v{i}", f"damage/player_soft_kick_01v{i}",
           onset_fraction=.25, duration=.128, attack=.002, fade_from=.060, fade_end=.127, rms_ceiling=6500)
      for i in range(4, 7)),
    *(Clip(f"AEC_Combat_PewCombo_P2_Punch0{i}", f"damage/pew_punch_0{i}") for i in range(1, 4)),
    # At double playback speed the 216 ms source trim advances the hit by 108 ms.
    Clip("AEC_Combat_PewCombo_P2_Punch04", "damage/pew_punch_04", trim=.216, attack=.004),
    Clip("MAGSpel_Magic Generic Spell Ability Barrier Health Holy Bubble Shield Buff Clean Sine Riser 01_ESM_AG",
         "guard/parry", duration=.840, fade_from=.500),
]


def clock(duration):
    return np.arange(round(duration * RATE)) / RATE


def envelope(t, attack, release):
    """Sine-squared attack and release. The last sample is silent."""
    def ramp(x):
        return np.sin(np.pi / 2 * np.clip(x, 0, 1)) ** 2
    return ramp(t / attack) * ramp((t[-1] - t) / release)


def note(t, start, hz, end_hz, decay):
    # Exponential glide towards end_hz with a faint octave overtone.
    u = np.maximum(0, t - start)
    cycles = end_hz * u + (hz - end_hz) * .028 * (1 - np.exp(-u / .028))
    phase = 2 * np.pi * cycles
    return (np.sin(phase) + .12 * np.sin(2 * phase)) * np.exp(-u / decay) * np.minimum(1, u / .004)


def air(t, low, high, seed):
    rng = np.random.default_rng(seed)
    band = butter(2, [low, high], btype="bandpass", fs=RATE, output="sos")
    x = sosfilt(band, rng.standard_normal(len(t)))
    return x / np.std(x)


def defeat_enemy():
    # Dissolving air behind a rising D major third. Leave the first instant for hit confirmation.
    t = clock(.42)
    mist = air(t, 1150, 4300, 71) * np.exp(-t / .12)
    chord = note(t, .024, 555, 587.33, .076) + .84 * note(t, .087, 710, 739.99, .115)
    return (.29 * mist + chord) * envelope(t, .016, .15)


def periodic(player):
    t = clock(.110)
    # Downward motion signals loss. A lighter higher pulse marks damage dealt.
    tone = note(t, 0, 370, 196, .042) if player else note(t, 0, 440, 554, .034)
    return (tone + .11 * air(t, 850, 2600, 23)) * envelope(t, .005, .055)


def strike():
    # Two short descending calls within the 13-tick Strike lead.
    t = clock(.14)
    return (note(t, 0, 985, 880, .034) + .84 * note(t, .057, 778, 659, .031)) * envelope(t, .003, .045)


def resume():
    t = clock(.15)
    return (air(t, 420, 2150, 28) * .25 + note(t, 0, 294, 440, .057)) * envelope(t, .01, .076)


def card(index):
    # Two overlapping strokes, a dry edge and the softer friction of cardstock.
    t = clock(.066)
    edge = air(t, 1800, 4900, 41 + index) * np.exp(-t / .009)
    brush = air(t, 540, 2400, 51 + index) * np.exp(-((t - .022 - .002 * index) / .012) ** 2)
    return (edge + .53 * brush) * envelope(t, .0015, .025)


def write_cue(path, signal, peak):
    path.parent.mkdir(parents=True, exist_ok=True)
    pcm = np.rint(signal * (peak * 32767 / np.max(np.abs(signal)))).astype("<i2")
    sf.write(path, pcm, RATE, subtype="PCM_16")
    print(path.name, round(len(signal) * 1000 / RATE), "ms")


def render_clip(clip, source, output):
    path = output / "combat" / (clip.target + ".wav")
    convert(source, path)
    if not (clip.trim or clip.duration or clip.onset_fraction or clip.attack or clip.fade_from or clip.rms_ceiling):
        return
    pcm, rate = sf.read(path, dtype="int16", always_2d=True)
    x = pcm.astype(float)
    start = round(clip.trim * rate)
    if clip.onset_fraction:
        amplitude = np.abs(x).max(axis=1)
        edge = np.argmax(amplitude >= amplitude.max() * clip.onset_fraction)
        start = max(0, edge - round(.005 * rate))
    x = x[start:]
    if clip.duration:
        x = x[:round(clip.duration * rate)]
    if clip.attack:
        n = round(rate * clip.attack)
        x[:n] *= (np.arange(n) / n)[:, None]
    if clip.fade_from is not None:
        n = round(rate * clip.fade_from)
        last = round(clip.fade_end * rate) if clip.fade_end else len(x) - 1
        phase = np.clip(np.arange(len(x) - n) / (last - n), 0, 1)
        x[n:] *= (.5 + .5 * np.cos(np.pi * phase))[:, None]
    if clip.rms_ceiling:
        x *= min(1, clip.rms_ceiling / max(1, np.sqrt(np.mean(x*x))))
    sf.write(path, np.rint(x).astype("<i2"), rate, subtype="PCM_16")


def render_packs(packs, output):
    sources = {}
    for name in ("Anime Epic Combat Sound Effects Pack", "Anime_Game_24bit"):
        for path in (packs / name).rglob("*.wav"):
            if "__MACOSX" not in path.parts:
                sources.setdefault(path.stem, []).append(path)
    for clip in CLIPS:
        if len(sources.get(clip.source, [])) != 1:
            raise SystemExit(f"Expected one {clip.source}.wav under --packs")
    for clip in CLIPS:
        render_clip(clip, sources[clip.source][0], output)


def render(output):
    write_cue(output / "combat/enemy_death.wav", defeat_enemy(), .76)
    write_cue(output / "combat/player_tick.wav", periodic(True), .60)
    write_cue(output / "combat/enemy_tick.wav", periodic(False), .55)
    write_cue(output / "combat/strike_warning.wav", strike(), .64)
    write_cue(output / "combat/resume.wav", resume(), .64)
    for i in range(3):
        write_cue(output / f"cues/card_{i+1}.wav", card(i), .75)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, default=ROOT / "build/audio-recipes")
    parser.add_argument("--packs", type=Path, default=ROOT)
    parser.add_argument("--combat", action="store_true", help="Also rebuild licensed combat clips from local packs")
    args = parser.parse_args()
    render(args.output)
    if args.combat:
        render_packs(args.packs, args.output)
