"""Render the two mana prompts as short, mono, 16-bit PCM samples."""
import math
import struct
import wave
from pathlib import Path

RATE = 44100
OUTPUT = Path(__file__).resolve().parents[1] / "assets" / "audio"


def pluck(t, frequency, duration):
    if not 0 < t < duration:
        return 0.0
    # Soft transient, a tiny upward scoop, and a rounded triangle-like tone.
    phase = math.tau * frequency * (t - 0.0018 * (1 - math.exp(-t / 0.013)))
    attack = math.sin(math.pi / 2 * min(t / 0.009, 1)) ** 2
    tail = math.cos(math.pi / 2 * t / duration) ** 2
    tone = math.sin(phase) - 0.082 * math.sin(3 * phase) + 0.014 * math.sin(5 * phase)
    body = 0.31 * math.sin(phase / 2) * math.exp(-t / 0.06)
    return attack * tail * math.exp(-t / 0.105) * (tone + body)


def render(name, notes, peak):
    end = max(start + duration for start, _, duration, _ in notes)
    samples = [sum(gain * pluck(i / RATE - start, 440 * 2 ** ((midi - 69) / 12), duration)
                   for start, midi, duration, gain in notes) for i in range(round(RATE * end))]
    scale = 32767 * peak / max(map(abs, samples))
    with wave.open(str(OUTPUT / name), "wb") as wav:
        wav.setparams((1, 2, RATE, 0, "NONE", ""))
        wav.writeframes(struct.pack(f"<{len(samples)}h", *(round(x * scale) for x in samples)))


if __name__ == "__main__":
    OUTPUT.mkdir(exist_ok=True, parents=True)
    render("select-ready.wav", [(0, 67, .115, .75), (.073, 72, .167, 1)], .155)
    render("mana-full.wav", [(0, 67, .120, .77), (.065, 72, .145, .88),
                             (.135, 76, .225, 1), (.135, 60, .225, .42)], .20)
