"""Render an original, temporary 32-second seamless ambient loop for mix checks."""
import wave
from pathlib import Path

import numpy as np

RATE = 48000
TRACK = Path(__file__).resolve().parents[1] / "build/audio-preview/crystal-cave.wav"


def render():
    mix = np.zeros((32 * RATE, 2))

    def note(start, midi, duration, gain, pan, bell=False):
        t = np.arange(round(duration * RATE)) / RATE
        phase = 2 * np.pi * 440 * 2 ** ((midi - 69) / 12) * t
        if bell:
            voice = np.sin(phase) + 0.25 * np.sin(2.006 * phase) + 0.1 * np.sin(3.97 * phase)
            voice *= (1 - np.exp(-35 * t)) * np.exp(-1.35 * t)
        else:
            voice = np.sin(phase) + 0.45 * np.sin(phase * 1.003) + 0.16 * np.sin(phase * 2)
            voice *= np.sin(np.pi * t / duration) ** 2
        stereo = gain * voice[:, None] * np.sqrt([1 - pan, pan])
        # Wrap each tail into the start so there is no silent seam.
        offset = round(start * RATE) % len(mix)
        split = min(len(t), len(mix) - offset)
        mix[offset:offset + split] += stereo[:split]
        mix[:len(t) - split] += stereo[split:]

    chords = [(38, 50, 57, 64), (34, 53, 57, 62), (41, 48, 55, 60), (36, 52, 55, 62),
              (38, 53, 57, 60), (31, 50, 58, 65), (34, 53, 60, 62), (36, 50, 55, 64)]
    for bar, chord in enumerate(chords):
        for i, midi in enumerate(chord):
            note(4 * bar - 2 + i * 0.14, midi, 8, (0.9, 0.46, 0.36, 0.25)[i], (0.5, 0.2, 0.8, 0.4)[i])
        for beat in range(4):
            note(4 * bar + beat, chord[0] + 12, 0.8, 0.16, 0.5, True)
    for start, midi in [(1, 69), (2.5, 72), (5, 65), (9, 67), (12.5, 64),
                        (16, 69), (17.5, 76), (21, 74), (25, 72), (27, 69), (30, 67)]:
        note(start, midi, 5, 0.42, 0.35, True)
        note(start + 0.75, midi, 5, 0.13, 0.8, True)
    return np.rint(mix * (24000 / np.max(np.abs(mix)))).astype("<i2")


if __name__ == "__main__":
    TRACK.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(TRACK), "wb") as out:
        out.setparams((2, 2, RATE, 0, "NONE", ""))
        out.writeframes(render().tobytes())
