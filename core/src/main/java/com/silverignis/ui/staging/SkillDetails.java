package com.silverignis.ui.staging;

import com.silverignis.glossary.Glossary;
import com.silverignis.skills.effects.Effect;
import com.silverignis.skills.effects.EffectType;

import java.util.ArrayList;
import java.util.List;

/** Base effects only. Conditional bonuses remain in the authored description. */
public record SkillDetails(List<String> statuses, List<Glossary.Term> terms) {
    public static SkillDetails describe(String description, List<Effect> effects) {
        List<String> lines = new ArrayList<>();
        for (Effect effect : effects) {
            if (effect.getType() != EffectType.APPLY_STATUS) continue;
            String name = effect.getStatusType().name().replace('_', ' ');
            String chance = effect.getChance() < 100 ? effect.getChance() + "% " : "";
            float duration = effect.getDuration();
            String time = duration > 0 ? "  " + (duration == (int) duration
                ? Integer.toString((int) duration) : Float.toString(duration)) + "s" : "";
            String value = switch (effect.getStatusType()) {
                case BURN, POISON, VENOM, FROSTBITE, FREEZE, COMBUSTION, CHILL -> " x" + effect.getValue();
                case POWER_UP, MAGIC_UP, MIASMA -> "  " + effect.getValue() + "T";
                case REGEN -> " x" + effect.getValue() + "  +" + effect.getHpPerTick() + " HP/tick";
                default -> time;
            };
            lines.add(chance + name + value);
        }
        String text = description + "\n" + String.join("\n", lines);
        return new SkillDetails(List.copyOf(lines), Glossary.inspect(text));
    }
}
