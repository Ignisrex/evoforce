"""Build or query Evoforce's local recording catalog. Paths are relative to the pack root."""
import argparse
import sqlite3
from pathlib import Path

import numpy as np
import soundfile as sf
from scipy.signal import welch

ROOT = Path(__file__).resolve().parents[1]
PACKS = ("Anime Epic Combat Sound Effects Pack", "Anime_Game_24bit", "JRPG UI Sound Effects Pack [OGG]")
DATABASE = ROOT / "build/audio-index.sqlite3"


def measure(path):
    samples, rate = sf.read(path, dtype="float32", always_2d=True)
    if not len(samples) or not np.isfinite(samples).all():
        raise ValueError(f"Empty or invalid recording: {path}")
    peak = float(np.abs(samples).max())
    power = np.mean(samples.astype(float) ** 2, axis=1)
    energy = power.cumsum()
    onset = np.argmax(np.max(np.abs(samples), axis=1) >= peak * .05)
    end = np.searchsorted(energy, energy[-1] * .95)
    # Average channel powers so wide or out-of-phase stereo sounds remain searchable.
    freq, spectrum = welch(samples, rate, nperseg=min(len(samples), 2048), axis=0)
    spectrum = spectrum.mean(axis=1).astype(float)
    spectrum /= max(spectrum.sum(), 1e-18)
    return (len(samples) * 1000 / rate, onset * 1000 / rate, int(end) * 1000 / rate,
            20 * np.log10(max(peak, 1e-9)), 10 * np.log10(max(power.mean(), 1e-18)),
            float(freq @ spectrum), spectrum[freq < 250].sum(), spectrum[freq >= 3000].sum())


def rebuild(db, root):
    files = sorted(p for name in PACKS for p in (root / name).rglob("*")
                   if p.suffix.lower() in {".wav", ".ogg"} and not p.name.startswith("._")
                   and "__MACOSX" not in p.parts and p.is_file())
    if not files:
        raise SystemExit("No recordings found. Pass --packs with the directory containing your packs.")
    with db:
        db.execute("""CREATE TABLE IF NOT EXISTS sounds (
            path TEXT PRIMARY KEY, modified INTEGER, size INTEGER, duration REAL, onset REAL,
            t95 REAL, peak REAL, rms REAL, centroid REAL, bass REAL, treble REAL)""")
        old = {path: (mtime, size) for path, mtime, size in db.execute("SELECT path,modified,size FROM sounds")}
        changed = 0
        for file in files:
            path = file.relative_to(root).as_posix()
            stat = file.stat()
            stamp = stat.st_mtime_ns, stat.st_size
            if old.pop(path, None) != stamp:
                db.execute("INSERT OR REPLACE INTO sounds VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                           (path, *stamp, *measure(file)))
                changed += 1
        db.executemany("DELETE FROM sounds WHERE path=?", [(p,) for p in old])
    print(f"{len(files)} indexed, {changed} analyzed, {len(old)} removed")


def search(db, terms, onset, tail, bright, limit):
    filters = ["onset<=?", "t95<=?", "treble<=?"] + ["instr(lower(path),lower(?)) > 0"] * len(terms)
    sql = """SELECT onset,t95,centroid,bass,treble,peak,rms,path FROM sounds WHERE """
    return db.execute(sql + " AND ".join(filters) + " ORDER BY t95,path LIMIT ?",
                      (onset, tail, bright, *terms, limit))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--build", action="store_true")
    parser.add_argument("--packs", type=Path, default=ROOT)
    parser.add_argument("--onset", type=float, default=1e9, help="maximum ms to 5 percent peak")
    parser.add_argument("--tail", type=float, default=1e9, help="maximum ms to 95 percent energy")
    parser.add_argument("--treble", type=float, default=1, help="maximum energy fraction above 3 kHz")
    parser.add_argument("--limit", type=int, default=10)
    parser.add_argument("terms", nargs="*")
    args = parser.parse_args()
    if not args.build and not DATABASE.exists():
        parser.error("Run with --build first")
    DATABASE.parent.mkdir(parents=True, exist_ok=True)
    with sqlite3.connect(DATABASE) as db:
        if args.build:
            rebuild(db, args.packs)
            if not args.terms:
                return
        print("start t95(ms)  Hz   bass high  peak   RMS  source")
        for row in search(db, args.terms, args.onset, args.tail, args.treble, args.limit):
            print("%4.0f %6.0f %5.0f %5.0f%% %3.0f%% %5.1f %5.1f  %s" %
                  (*row[:3], row[3]*100, row[4]*100, *row[5:]))


if __name__ == "__main__":
    main()
