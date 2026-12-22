"""Run with python -m unittest discover -s tools -p test_audio_tools.py."""
import sqlite3
import tempfile
import unittest
from pathlib import Path

import numpy as np
import soundfile as sf

from audio_index import PACKS, rebuild, search
from audio_recipes import RATE, Clip, render, render_clip


class AudioToolsTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)

    def test_catalog_search_and_removal(self):
        pack = self.root / PACKS[0]
        pack.mkdir()
        path = pack / "Hit_04.wav"
        # Opposite channels would disappear if averaged before measurement.
        x = np.zeros(4800)
        x[480:960] = .4 * np.sin(2 * np.pi * 750 * np.arange(480) / RATE)
        sf.write(path, np.column_stack((x, -x)), RATE)
        sf.write(pack / "._Hit.wav", x, RATE)
        db = sqlite3.connect(":memory:")
        self.addCleanup(db.close)
        rebuild(db, self.root)
        row, = search(db, ["hit", "04"], 11, 21, 1, 10)
        self.assertAlmostEqual(row[0], 10, delta=.1)
        self.assertEqual(list(search(db, [], 9, 100, 1, 10)), [])
        path.unlink()
        sf.write(pack / "new.ogg", x, RATE)
        rebuild(db, self.root)
        self.assertEqual(db.execute("SELECT count(*) FROM sounds").fetchone()[0], 1)
        self.assertEqual(list(search(db, ["hit"], 100, 100, 1, 10)), [])

    def test_trim_preserves_stereo_and_fades(self):
        source = self.root / "original.wav"
        sf.write(source, np.ones((RATE, 2)) * .5, RATE, subtype="PCM_24")
        render_clip(Clip("original", "test", trim=.1, duration=.128, attack=.002,
                         fade_from=.060, fade_end=.127), source, self.root)
        x, rate = sf.read(self.root / "combat/test.wav")
        self.assertEqual(x.shape, (round(.128 * rate), 2))
        self.assertTrue(np.all(x[[0, -1]] == 0))
        self.assertAlmostEqual(x[200, 0], .5, delta=.001)

    def test_synthetic_recipes_repeat_and_leave_headroom(self):
        render(self.root)
        files = {p: p.read_bytes() for p in self.root.rglob("*.wav")}
        self.assertEqual(len(files), 8)
        render(self.root)
        for path, data in files.items():
            self.assertEqual(path.read_bytes(), data)
            x, rate = sf.read(path)
            self.assertEqual(rate, RATE)
            self.assertTrue(.1 < np.max(np.abs(x)) < .9)
            self.assertEqual(x[0], 0)
            self.assertEqual(x[-1], 0)
