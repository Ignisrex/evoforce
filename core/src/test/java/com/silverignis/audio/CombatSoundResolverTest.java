package com.silverignis.audio;

import com.silverignis.components.Caster;
import com.silverignis.components.Stats;
import com.silverignis.components.Team;
import com.silverignis.entities.Player;
import com.silverignis.registry.Monster;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.silverignis.audio.SoundCue.*;
import static org.junit.jupiter.api.Assertions.*;

class CombatSoundResolverTest {
    private final CombatSoundResolver resolver = new CombatSoundResolver();
    private final List<CombatSoundRequest> played = new ArrayList<>();

    private CombatSoundRequest enqueue(SoundCue cue, long tick) {
        var request = new CombatSoundRequest(cue, tick, null, null);
        resolver.enqueue(request);
        return request;
    }

    @Test void groupKillsAndStrikeMarksConsolidateOnlyWithinOnePresentation() {
        var death = enqueue(ENEMY_DEATH, 10);
        var warning = enqueue(STRIKE_WARNING, 10);
        enqueue(STRIKE_WARNING, 10);
        enqueue(ENEMY_DEATH, 11);
        resolver.resolve(played::add);
        var next = enqueue(ENEMY_DEATH, 12);
        resolver.resolve(played::add);
        assertEquals(List.of(death, warning, next), played);
    }

    @Test void preservesOrderAroundSuppressedNotifications() {
        var first = enqueue(GUARD_RAISE, 100);
        enqueue(MANA_READY, 100);
        var second = enqueue(GUARD_PARRY, 101);
        var full = enqueue(MANA_FULL, 102);
        resolver.resolve(played::add);
        assertEquals(List.of(first, second, full), played);
    }

    @Test void preservesRepeatedOccurrencesAcrossTicks() {
        var first = enqueue(GUARD_BLOCK, 100);
        var second = enqueue(GUARD_BLOCK, 101);
        resolver.resolve(played::add);
        assertEquals(List.of(first, second), played);
    }

    @Test void preservesDistinctOccurrencesWithIdenticalFields() {
        var first = enqueue(GUARD_BLOCK, 100);
        var second = enqueue(GUARD_BLOCK, 100);
        resolver.resolve(played::add);
        assertEquals(2, played.size());
        assertSame(first, played.getFirst());
        assertSame(second, played.getLast());
    }

    @Test void loneLowHealthWarningIsAudible() {
        var low = enqueue(HEALTH_LOW, 100);
        resolver.resolve(played::add);
        assertEquals(List.of(low), played);
    }

    @Test void criticalHealthSupersedesLowHealth() {
        enqueue(HEALTH_LOW, 100);
        var critical = enqueue(HEALTH_CRITICAL, 101);
        resolver.resolve(played::add);
        assertEquals(List.of(critical), played);
    }

    @Test void fullManaWinsOnTheSameTick() {
        enqueue(MANA_READY, 100);
        var full = enqueue(MANA_FULL, 100);
        resolver.resolve(played::add);
        assertEquals(List.of(full), played);
    }

    @Test void earlierCriticalWarningCannotSuppressLaterLowHealth() {
        var critical = enqueue(HEALTH_CRITICAL, 100);
        var low = enqueue(HEALTH_LOW, 101);
        resolver.resolve(played::add);
        assertEquals(List.of(critical, low), played);
    }

    @Test void warningsForDifferentTargetsAreIndependent() {
        var low = new CombatSoundRequest(HEALTH_LOW, 100, null, player());
        var critical = new CombatSoundRequest(HEALTH_CRITICAL, 100, null, player());
        resolver.enqueue(low);
        resolver.enqueue(critical);
        resolver.resolve(played::add);
        assertEquals(List.of(low, critical), played);
    }

    private static Player player() {
        return new Player(1, 1, Monster.BEASTKIN, null, new Caster(Team.PLAYER), new Stats(1, 1, 100, 1, 1));
    }

    @Test void resolvedRequestsAreNotReplayed() {
        var block = enqueue(GUARD_BLOCK, 100);
        resolver.resolve(played::add);
        resolver.resolve(played::add);
        assertEquals(List.of(block), played);
    }

    @Test void clearDiscardsOnlyPendingRequests() {
        enqueue(GUARD_BLOCK, 100);
        resolver.clear();
        var next = enqueue(GUARD_RAISE, 101);
        resolver.resolve(played::add);
        assertEquals(List.of(next), played);
    }
}
