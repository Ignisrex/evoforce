package com.silverignis.ui.staging;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.silverignis.components.Team;
import com.silverignis.entities.Enemy;
import com.silverignis.systems.Encounter;
import com.silverignis.systems.combat.Combatant;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Paused battle snapshot. Sprite regions remain owned by the animation registry. */
public record EffectSubject(Team team, String name, TextureRegion sprite, int hp, int maxHp, List<StatusDetails> effects) {
    public static List<EffectSubject> capture(Encounter encounter) {
        List<EffectSubject> subjects = new ArrayList<>();
        subjects.add(from(encounter.player()));
        encounter.enemies().stream().filter(Enemy::isAlive)
            .sorted(Comparator.comparingInt(Enemy::getCol).thenComparingInt(Enemy::getRow))
            .forEach(enemy -> subjects.add(from(enemy)));
        return List.copyOf(subjects);
    }

    static EffectSubject from(Combatant actor) {
        return new EffectSubject(actor.getTeam(), actor.getSpecies().name().replace('_', ' '), actor.getAnimController().currentFrame(),
            actor.getHealth().getCurrent(), actor.getHealth().getMax(), StatusDetails.capture(actor.getStatusContainer()));
    }
}
