package com.silverignis.systems.ai;

import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillTargeting.*;

/** A west-facing threat fixed at decision time. Never follows the player. */
public record EnemyIntent(Skill skill, int col, int row, Pattern pattern) {
    static final int DURATION = 6;

    public interface Sink {
        void warn(int col, int row, float strength);
    }

    static void emit(Pattern pattern, int tick, Sink sink) {
        if (tick < 1 || tick > DURATION) return;
        float strength = Math.min(1f, Math.min(tick / 2f, (DURATION + 1 - tick) / 3f));
        switch (pattern) {
            case Beam b -> {
                for (int c = b.firstCol(); c >= b.lastCol(); c--) sink.warn(c, b.row(), strength);
            }
            case Lane l -> {
                for (int c = l.firstCol(); c >= l.lastCol(); c--)
                    for (int r = l.firstRow(); r < l.firstRow() + l.rowSpan(); r++)
                        sink.warn(c, r, strength);
            }
            case StrikeGeometry s -> {
                for (int i = 0; i < s.hitTiles(); i++) sink.warn(s.firstHitCol() - i, s.row(), strength);
            }
            case Landing l -> sink.warn(l.col(), l.row(), strength);
            case Zone z -> sink.warn(z.col(), z.row(), strength);
            case Self ignored -> { }
        }
    }
}
