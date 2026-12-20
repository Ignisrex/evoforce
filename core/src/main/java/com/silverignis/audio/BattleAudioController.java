package com.silverignis.audio;

import com.silverignis.components.ManaPool;

import static com.silverignis.audio.SoundCue.*;

/** One per encounter. Only completed combat ticks advance the warning clock. */
public final class BattleAudioController {
    private final AudioService audio;
    private boolean readyAnnounced;
    private boolean fullAnnounced;
    private SoundCue warning;
    private int reminderTicks;
    private int breaks;

    public BattleAudioController(AudioService audio) {
        this.audio = audio;
    }

    public void beginCombat(ManaPool mana) {
        readyAnnounced = mana.canOpenMenu();
        fullAnnounced = mana.getCurrent() >= mana.getMax();
    }

    public void tick(ManaPool mana, boolean pending, int hp, int maxHp, int guardBreaks) {
        if (hp <= 0) return;
        if (breaks != guardBreaks) {
            breaks = guardBreaks;
            audio.play(GUARD_BREAK);
        }
        health(hp, maxHp);
        if (pending || !mana.canOpenMenu() || mana.getDebt() > 0) return;
        if (!fullAnnounced && mana.getCurrent() >= mana.getMax()) {
            fullAnnounced = readyAnnounced = true;
            audio.play(MANA_FULL);
        } else if (!readyAnnounced) {
            readyAnnounced = true;
            audio.play(MANA_READY);
        }
    }

    private void health(int hp, int maxHp) {
        long percent = 100L * hp;
        if (percent > 35L * maxHp) {
            warning = null;
            return;
        }
        if (percent <= 15L * maxHp && warning != HEALTH_CRITICAL) {
            warning = HEALTH_CRITICAL;
            reminderTicks = 0;
        } else if (warning == HEALTH_CRITICAL && percent > 20L * maxHp) {
            warning = HEALTH_LOW;
            reminderTicks = 480;
            return;
        } else if (warning == null && percent <= 30L * maxHp) {
            warning = HEALTH_LOW;
            reminderTicks = 0;
        }
        if (warning != null && --reminderTicks <= 0) {
            audio.play(warning);
            reminderTicks = warning == HEALTH_CRITICAL ? 240 : 480;
        }
    }
}
