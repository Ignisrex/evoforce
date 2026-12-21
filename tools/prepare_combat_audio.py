"""Prepare Anime Epic Combat samples. Requires Python 3 and NumPy."""
import argparse
import hashlib
import re
import wave
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / "Anime Epic Combat Sound Effects Pack"
CACHE = ROOT / "build/audio-preview/combat"
RUNTIME = ROOT / "assets/audio/combat"


def convert(source, target):
    """Preserve channels and rate. Apply deterministic TPDF dither once at 16-bit depth."""
    with wave.open(str(source), "rb") as wav:
        channels, width, rate, frames = wav.getparams()[:4]
        if width != 3 or channels not in (1, 2) or not frames:
            raise ValueError(f"Expected nonempty mono/stereo 24-bit PCM: {source}")
        raw = wav.readframes(frames)
    if len(raw) != frames * channels * width:
        raise ValueError(f"Truncated recording: {source}")
    # Interpret the high byte as signed before assembling little-endian samples.
    b = np.frombuffer(raw, dtype=np.uint8).reshape(-1, 3)
    samples = (b[:, 2].view(np.int8).astype(np.int32) << 16) | (b[:, 1].astype(np.int32) << 8) | b[:, 0]
    rng = np.random.default_rng(int.from_bytes(hashlib.sha256(raw).digest()[:8], "little"))
    noise = rng.random(samples.size) - rng.random(samples.size)
    pcm = np.rint(samples / 256.0 + noise).clip(-32768, 32767).astype("<i2")
    target.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(target), "wb") as wav:
        wav.setparams((channels, 2, rate, 0, "NONE", ""))
        wav.writeframes(pcm.tobytes())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--preview", action="store_true", help="Build local audition cache")
    mode.add_argument("--export", nargs=2, metavar=("SOURCE_STEM", "CATEGORY/NAME"),
                      help="Example: --export AEC_Combat_Block_1v1 guard/block_01")
    args = parser.parse_args()
    sources = {p.stem: p for p in PACK.rglob("AEC_*.wav") if "__MACOSX" not in p.parts}
    if not sources:
        parser.error(f"No AEC WAV files in {PACK}")
    if args.export:
        stem, name = args.export
        if stem not in sources or not re.fullmatch(r"[a-z0-9_]+/[a-z0-9_]+", name):
            parser.error("Use an existing AEC stem and a lowercase category/name without extension")
        target = RUNTIME / (name + ".wav")
        convert(sources[stem], target)
        print(f"{stem} -> {target}")
        return

    # Only the current source roster is visible in the preview, even after pack changes.
    for stem, source in sorted(sources.items()):
        target = CACHE / source.name
        if not target.exists() or target.stat().st_mtime_ns < max(source.stat().st_mtime_ns, Path(__file__).stat().st_mtime_ns):
            convert(source, target)
    (CACHE / "samples.txt").write_text("\n".join(sorted(sources)), encoding="utf-8")
    print(f"Prepared {len(sources)} clips in {CACHE}")


if __name__ == "__main__":
    main()
