package com.silverignis.ui.battle;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.utils.Align;
import com.silverignis.assets.GameAssets;
import com.silverignis.entities.Enemy;
import com.silverignis.render.RenderContext;
import com.silverignis.systems.Encounter;

/** Screen-sized labels anchored to the projected idle box, independent of attack frame padding. */
final class EnemyReadout extends Actor {
    private static final float ICON = .25f, STRIDE = .30f;
    private final Enemy enemy;
    private final Encounter encounter;
    private final StrikeWarningVisual warning;
    private final RenderContext context;
    private final GameAssets assets;
    private final BitmapFont hpFont, countFont;
    private final Vector2 feet = new Vector2();
    private final EnemyStatusRow row = new EnemyStatusRow();
    private final StringBuilder digits = new StringBuilder(6);

    EnemyReadout(Enemy enemy, Encounter encounter, RenderContext context, GameAssets assets, BitmapFont hpFont, BitmapFont countFont) {
        this.enemy = enemy;
        this.encounter = encounter;
        this.warning = new StrikeWarningVisual(assets.strikeWarning());
        this.context = context;
        this.assets = assets;
        this.hpFont = hpFont;
        this.countFont = countFont;
    }

    @Override public void draw(Batch batch, float parentAlpha) {
        if (enemy.isDead()) return;
        float r = enemy.getVisualRow(context.lag());
        context.tileWorld(enemy.getVisualCol(context.lag()), r, feet);
        float alpha = parentAlpha * (enemy.isDying() ? enemy.getAnimController().getRenderAlpha() : 1f);
        float packed = batch.getPackedColor();
        hpFont.setColor(1f, 1f, 1f, alpha);
        text(batch, hpFont, enemy.getHp(), feet.x, feet.y - .05f, false);
        if (enemy.isAlive()) {
            countFont.setColor(1f, 1f, 1f, alpha);
            var statuses = enemy.getStatusContainer();
            row.refresh(statuses);
            float size = context.panelWidth() * context.tileDepthScale(r);
            float y = feet.y + size + .05f;
            float progress = encounter.strikeWarningProgress(enemy, context.alpha);
            if (progress >= 0f) warning.draw(batch, feet, size, y, progress, alpha);
            float x = feet.x - (row.count - 1) * STRIDE / 2f - (row.overflow > 0 ? .13f : 0f);
            for (int i = 0; i < row.count; i++, x += STRIDE) {
                var type = row.visible[i];
                batch.setColor(1f, 1f, 1f, alpha);
                batch.draw(assets.statusIcon(type), x - ICON / 2f, y, ICON, ICON);
                int stacks = statuses.get(type).stacks();
                if (stacks > 0) text(batch, countFont, stacks, x + .09f, y + .105f, false);
            }
            if (row.overflow > 0) text(batch, countFont, row.overflow, x - .02f, y + .18f, true);
        }
        batch.setPackedColor(packed);
    }

    private void text(Batch batch, BitmapFont font, int value, float x, float y, boolean overflow) {
        digits.setLength(0);
        if (overflow) digits.append('+');
        digits.append(value);
        font.draw(batch, digits, x, y, 0f, Align.center, false);
    }
}
