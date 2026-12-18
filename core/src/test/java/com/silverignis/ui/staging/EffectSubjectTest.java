package com.silverignis.ui.staging;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.silverignis.animation.AnimSet;
import com.silverignis.animation.FrameClip;
import com.silverignis.components.Caster;
import com.silverignis.components.Stats;
import com.silverignis.components.Team;
import com.silverignis.entities.Enemy;
import com.silverignis.entities.Player;
import com.silverignis.registry.Monster;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EffectSubjectTest {
    @Test
    void inspectorReadsSpeciesFromBothCombatants() {
        var idle = new AnimSet(new FrameClip(Array.with(new TextureRegion()), 7f, true));
        var stats = new Stats(1, 1, 100, 1, 1);
        var player = new Player(1, 1, Monster.LYCAN, idle, new Caster(Team.PLAYER), stats);
        var enemy = new Enemy(5, 1, Monster.ELDER_LICH, idle, stats);

        assertEquals(Team.PLAYER, EffectSubject.from(player).team());
        assertEquals(Team.ENEMY, EffectSubject.from(enemy).team());
        assertEquals("LYCAN", EffectSubject.from(player).name());
        assertEquals("ELDER LICH", EffectSubject.from(enemy).name());
    }
}
