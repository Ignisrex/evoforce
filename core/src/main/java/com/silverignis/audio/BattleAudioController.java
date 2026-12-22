package com.silverignis.audio;

import com.silverignis.components.ManaPool;
import com.silverignis.systems.Encounter;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.systems.combat.event.DamageEvent;

import java.util.HashSet;
import java.util.Set;

import static com.silverignis.audio.SoundCue.*;
import static com.silverignis.systems.combat.StatusType.BURN;
import static com.silverignis.systems.combat.StatusType.POISON;

/** One per encounter. Only completed combat ticks advance the warning clock. */
public final class BattleAudioController {
    private final AudioService audio;
    private final CombatSoundResolver resolver = new CombatSoundResolver();
    private final Set<Combatant> marked = new HashSet<>();
    private Combatant player;
    private long currentTick;
    private boolean readyAnnounced;
    private boolean fullAnnounced;
    private SoundCue warning;
    private int reminderTicks;
    private int breaks;

    public BattleAudioController(AudioService audio) {
        this.audio = audio;
    }

    public void beginTick(long tick) {
        currentTick = tick;
    }

    private void request(SoundCue cue, Combatant source, Combatant target) {
        resolver.enqueue(new CombatSoundRequest(cue, currentTick, source, target));
    }

    private void submit(CombatSoundRequest request) {
        audio.play(request.cue());
    }

    /** Sample the same final state as EnemyReadout, after all catch-up ticks. */
    public void present(Encounter encounter) {
        if (encounter.turns().inCombat()) {
            for (var enemy : encounter.enemies()) {
                observeStrike(enemy, enemy.isAlive() && encounter.strikeWarningProgress(enemy, 0f) >= 0f);
            }
        }
        resolve();
    }

    void observeStrike(Combatant enemy, boolean visible) {
        if (!visible) marked.remove(enemy);
        else if (marked.add(enemy)) request(STRIKE_WARNING, enemy, player);
    }

    public void resolve() {
        resolver.resolve(this::submit);
    }

    public void attach(Encounter encounter) {
        this.player = encounter.player();

        // Listen on the target side so status ticks count and ON_HIT_LAND never doubles a hit.
        encounter.listen(Trigger.ON_DAMAGE_TAKEN, null, event -> {
            DamageEvent damage = (DamageEvent) event.payload;
            if (damage.resolved <= 0) return;
            boolean periodic = damage.sourceTag == DamageEvent.Source.STATUS
                && (damage.sourceStatus == BURN || damage.sourceStatus == POISON);
            boolean incoming = damage.target == player;
            SoundCue cue = periodic ? (incoming ? PLAYER_DOT : ENEMY_DOT)
                                    : (incoming ? PLAYER_DAMAGED : ENEMY_DAMAGED);
            request(cue, damage.source, damage.target);
        });

        encounter.listen(Trigger.ON_DEATH, null, event -> {
            DamageEvent death = (DamageEvent) event.payload;
            if (death.target != player) request(ENEMY_DEATH, death.source, death.target);
        });

        encounter.listen(Trigger.ON_BLOCK, player,
            event -> {
                DamageEvent damage = (DamageEvent) event.payload;
                request(GUARD_BLOCK, damage.source, damage.target);
            });

        encounter.listen(Trigger.ON_PARRY, player,
            event -> {
                DamageEvent damage = (DamageEvent) event.payload;
                request(GUARD_PARRY, damage.source, damage.target);
            });
    }

    public void guardRaised() {
        request(GUARD_RAISE, player, null);
    }

    public void burstLoaded() {
        request(BURST_LOAD, player, null);
    }

    public void burstReleased() {
        request(BURST_RELEASE, player, null);
    }

    public void defeat() {
        resolver.clear();
        submit(new CombatSoundRequest(DEFEAT, currentTick, null, null));
    }

    public void victory(boolean rewardsFollow) {
        resolver.clear();

        if (rewardsFollow) return;
        submit(new CombatSoundRequest(VICTORY, currentTick, null, null));
    }

    public void enterPlanning() {
        resolver.resolve(request -> {
            if (request.cue() == MANA_READY || request.cue() == MANA_FULL) {
                return;
            }

            submit(request);
        });
    }

    public void beginCombat(Encounter encounter) {
        beginCombat(encounter.mana());
        if (encounter.turns().inCombat()) audio.play(COMBAT_RESUME);
    }

    void beginCombat(ManaPool mana) {
        readyAnnounced = mana.canOpenMenu();
        fullAnnounced = mana.getCurrent() >= mana.getMax();
    }

    public void tick(Encounter encounter) {
        var player = encounter.player();
        tick(
            encounter.mana(),
            encounter.combat().hasPending(player),
            player.getHp(),
            player.getMaxHp(),
            player.getActionController().guardBreaks()
        );
    }

    public void tick(ManaPool mana, boolean pending, int hp, int maxHp, int guardBreaks) {
        if (hp <= 0) return;
        if (breaks != guardBreaks) {
            breaks = guardBreaks;
            request(GUARD_BREAK, null, player);
        }
        health(hp, maxHp);
        if (pending || !mana.canOpenMenu() || mana.getDebt() > 0) return;
        if (!fullAnnounced && mana.getCurrent() >= mana.getMax()) {
            fullAnnounced = readyAnnounced = true;
            request(MANA_FULL, null, player);
        } else if (!readyAnnounced) {
            readyAnnounced = true;
            request(MANA_READY, null, player);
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
            request(warning, null, player);
            reminderTicks = warning == HEALTH_CRITICAL ? 240 : 480;
        }
    }
}
