package com.silverignis.ui.battle;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.silverignis.components.Team;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.render.RenderContext;
import com.silverignis.systems.Encounter;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.systems.combat.event.DamageEvent;
import com.silverignis.systems.combat.event.HealEvent;

import java.util.ArrayList;
import java.util.List;

/** Project signed rear offsets from the combatant on the HUD. */
final class CombatNumbers extends Actor implements Disposable {
    private static final Color DAMAGE = Color.valueOf("FFEDCE");
    private static final Color HURT = Color.valueOf("FF9388");
    private static final Color PERIODIC = Color.valueOf("D6BEDF");
    private static final Color HEAL = Color.valueOf("83F4C0");

    // Offsets in HUD units from the projected feet, mirrored by team.
    private record Path(float back, float height, float outward, float rise) {}
    private static final Path HIT_PATH = new Path(.51f, .86f, .24f, .035f);
    private static final Path TICK_PATH = new Path(.49f, .51f, .20f, -.14f);
    private static final Path HEAL_PATH = new Path(.53f, 1.03f, .18f, .16f);

    private final RenderContext context;
    private final BitmapFont font;
    private final float scale;
    private final Vector2 point = new Vector2();
    private final List<Target> targets = new ArrayList<>();

    CombatNumbers(RenderContext context, Encounter encounter, Combatant player, int height, float worldHeight) {
        this.context = context;
        font = createFont(height, worldHeight);
        scale = font.getScaleX() * .76f;
        targets.add(new Target(encounter, player, HURT));
        for (var enemy : encounter.enemies()) targets.add(new Target(encounter, enemy, DAMAGE));
    }

    private static BitmapFont createFont(int height, float worldHeight) {
        var generator = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/ChangaOne-Italic.ttf"));
        try {
            var params = new FreeTypeFontGenerator.FreeTypeFontParameter();
            params.characters = "0123456789+ ";
            params.size = Math.round(34f * height / 720f);
            params.borderWidth = 2f * height / 720f;
            params.borderColor = Color.valueOf("17152D");
            params.shadowOffsetY = Math.round(params.borderWidth);
            params.shadowColor = params.borderColor;
            params.minFilter = params.magFilter = TextureFilter.Linear;
            BitmapFont result = generator.generateFont(params);
            result.setUseIntegerPositions(false);
            result.getData().setScale(worldHeight / height);
            return result;
        } finally {
            generator.dispose();
        }
    }

    private static final class Target {
        final Combatant unit;
        final Color color;
        final CombatNumber hits = new CombatNumber();
        final CombatNumber ticks = new CombatNumber();
        final CombatNumber heals = new CombatNumber();

        Target(Encounter encounter, Combatant unit, Color color) {
            this.unit = unit;
            this.color = color;
            encounter.listen(Trigger.ON_DAMAGE_TAKEN, unit, event -> {
                var damage = (DamageEvent) event.payload;
                if (damage.sourceTag == DamageEvent.Source.SKILL) {
                    hits.add(damage.resolved, unit.getActionController().comboHits() > 0, false);
                } else {
                    ticks.add(damage.resolved, false, false);
                }
            });
            encounter.listen(Trigger.ON_HEAL, unit, event ->
                heals.add(((HealEvent) event.payload).resolved, false, true));
        }

        boolean inCombo() {
            return unit.isAlive() && unit.getActionController().comboHits() > 0;
        }
    }

    void finishTick() {
        for (Target target : targets) {
            target.hits.finishTick(target.inCombo());
            target.ticks.finishTick(false);
            target.heals.finishTick(false);
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        for (Target target : targets) {
            var unit = target.unit;
            context.tileWorld(unit.getVisualCol(context.lag()), unit.getVisualRow(context.lag()), point);
            float behind = unit.getTeam() == Team.PLAYER ? -1f : 1f;
            drawNumber(batch, target.hits, target.color, behind, HIT_PATH, target.hits.damageScale(), parentAlpha);
            drawNumber(batch, target.ticks, PERIODIC, behind, TICK_PATH, .65f, parentAlpha);
            drawNumber(batch, target.heals, HEAL, behind, HEAL_PATH, .75f, parentAlpha);
        }
    }

    private void drawNumber(Batch batch, CombatNumber number, Color color, float direction,
                            Path path, float size, float parentAlpha) {
        float alpha = parentAlpha * number.alpha();
        if (alpha <= 0) return;
        float settle = Math.max(0f, 1f - number.sinceHit / 7f);
        // Only the first hit launches the total. Further hits punch it in place.
        float t = Math.min(1f, number.age / 15f);
        float travel = t * (2f - t);
        font.getData().setScale(scale * size * (1 + .16f * size * settle));
        float x = point.x + direction * (path.back + path.outward * travel);
        float y = point.y + path.height + path.rise * travel;
        font.setColor(color.r, color.g, color.b, alpha);
        font.draw(batch, number.text, x, y, 0, Align.center, false);
    }

    @Override
    public void dispose() {
        font.dispose();
    }
}
