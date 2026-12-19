package com.silverignis.ui.staging;

import com.silverignis.glossary.Glossary;
import com.silverignis.skills.effects.Effect;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.silverignis.systems.combat.StatusType.*;
import static org.junit.jupiter.api.Assertions.*;

class SkillDetailsTest {
    @Test
    void conditionalKeywordsComeBeforeStatusTermsAndDuplicatesAppearOnce() {
        var info = SkillDetails.describe("Overheat 3. Burn.", List.of(
            Effect.damage(16), Effect.timed(BURN, 4f).chance(15)));
        assertTrue(info.terms().getFirst().definition().contains("3 mana"));
        assertTrue(Glossary.inspect("Overcharge 6s").getFirst().definition().contains("6 seconds"));
        assertEquals(List.of("15% BURN  4s"), info.statuses());
        assertEquals(List.of("Overheat", "Burn"), info.terms().stream().map(Glossary.Term::name).toList());
    }

    @Test
    void distinguishesStacksFromTimedEffects() {
        var info = SkillDetails.describe("", List.of(
            Effect.stacks(POISON, 3),
            Effect.timed(STUN, 1.5f).chance(35)));
        assertEquals(List.of("POISON x3", "35% STUN  1.5s"), info.statuses());
        assertEquals(2, info.terms().size());
    }

    @Test
    void turnAndPersistentApplicationsDoNotShowAZeroSecondDuration() {
        var info = SkillDetails.describe("", List.of(Effect.turns(POWER_UP, 3), Effect.turns(MIASMA, 2), Effect.apply(SHIELD)));
        assertEquals(List.of("POWER UP  3T", "MIASMA  2T", "SHIELD"), info.statuses());
    }

    @Test
    void actionChargesShowStackCountsAndGlossaryTerms() {
        var info = SkillDetails.describe("", List.of(Effect.stacks(VENOM, 3), Effect.stacks(FROSTBITE, 2)));
        assertEquals(List.of("VENOM x3", "FROSTBITE x2"), info.statuses());
        assertEquals(2, info.terms().size());
    }

    @Test
    void regenShowsPerTickValueWithoutPromisingTotalHealing() {
        var info = SkillDetails.describe("", List.of(Effect.regen(4f, 6)));
        assertEquals(List.of("REGEN  +6 HP/tick  4s"), info.statuses());
        assertTrue(SkillDetails.describe("A quick hit.", List.of(Effect.damage(7))).terms().isEmpty());
    }
}
