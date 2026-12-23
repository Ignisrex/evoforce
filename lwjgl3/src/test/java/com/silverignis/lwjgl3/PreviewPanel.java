package com.silverignis.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.silverignis.entities.Battlefield;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.silverignis.render.CombatSpace;
import java.util.Locale;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.ui.UiUtil;

import java.util.ArrayList;
import java.util.List;

import static com.silverignis.lwjgl3.VfxPreview.*;

/** Pixel-space controls around a 16:9 arena. All coordinates are in the fitted UI viewport. */
final class PreviewPanel implements Disposable {
    private static final Color BG = Color.valueOf("0B1019"), PANEL = Color.valueOf("141D2B"),
        HARD = Color.valueOf("263449"), SOFT = Color.valueOf("1C293B"), WHITE = Color.valueOf("EDF4FF"),
        DIM = Color.valueOf("A4B6CF"), MINT = Color.valueOf("66E7CC"), AMBER = Color.valueOf("FFC085"),
        DARK = Color.valueOf("102C33"), LILAC = Color.valueOf("B9A8FF");
    private static final int LEFT = 48, SPAN = 1344;
    private final VfxPreview app;
    private final SkillReplay replay;
    private final SpriteBatch batch;
    private final BitmapFont title, body, mono, small;
    private final Vector3 world = new Vector3();
    private final Vector2 point = new Vector2(), base = new Vector2();
    private final GlyphLayout text = new GlyphLayout();
    private record Button(Rectangle bounds, Runnable action) {}
    private final List<Button> buttons = new ArrayList<>();

    PreviewPanel(VfxPreview app) {
        this.app = app;
        replay = app.replay;
        batch = app.batch;
        var sans = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/SpaceGrotesk-Variable.ttf"));
        var code = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/JetBrainsMono-Bold.ttf"));
        title = UiUtil.genFont(sans, 27, 1);
        body = UiUtil.genFont(sans, 18, 1);
        mono = UiUtil.genFont(code, 16, 1);
        small = UiUtil.genFont(code, 13, 1);
        sans.dispose();
        code.dispose();
    }

    void click(Vector2 point) {
        for (Button button : buttons) {
            if (button.bounds.contains(point)) {
                button.action.run();
                return;
            }
        }
    }

    boolean onTrack(Vector2 p) { return p.x >= LEFT - 5 && p.x <= LEFT + SPAN + 5 && p.y >= 37 && p.y <= 116; }
    void seek(float x) { app.scrub(Math.round((x - LEFT) / SPAN * replay.last())); }

    private void rect(float x, float y, float w, float h, Color color) {
        batch.setColor(color);
        batch.draw(app.generated.pixel(), x, y, w, h);
    }

    private void label(BitmapFont font, String value, float x, float y, Color color) {
        font.setColor(color);
        font.draw(batch, value, x, y + font.getCapHeight() / 2);
    }

    private void center(BitmapFont font, String value, float x, float y, Color color) {
        text.setText(font, value);
        label(font, value, x - text.width / 2, y, color);
    }

    private void button(String value, int x, int y, int w, boolean selected, Runnable action) {
        Rectangle area = new Rectangle(x, y, w, 36);
        buttons.add(new Button(area, action));
        boolean hot = area.contains(app.pointer);
        rect(x, y, w, 36, selected ? MINT : hot ? HARD : SOFT);
        center(mono, value, x + w / 2f, y + 18, selected ? BG : hot ? MINT : WHITE);
    }

    private void skill(String id, int x, String key) {
        var skill = app.session.skills.get(id);
        boolean active = replay.skill == skill;
        Rectangle area = new Rectangle(x, 824, 198, 54);
        buttons.add(new Button(area, () -> app.select(id)));
        rect(x, 824, 198, 54, active ? DARK : area.contains(app.pointer) ? HARD : PANEL);
        if (active) rect(x, 824, 198, 3, MINT);
        batch.setColor(Color.WHITE);
        batch.draw(skill.getIcon(), x + 10, 832, 38, 38);
        label(body, skill.getDisplayName(), x + 59, 852, active ? MINT : WHITE);
        label(small, key, x + 176, 852, DIM);
    }

    private void stepper(String name, int value, int y, Runnable less, Runnable more) {
        label(body, name, 1122, y + 18, WHITE);
        button("-", 1252, y, 38, false, less);
        center(mono, Integer.toString(value), 1322, y + 18, MINT);
        button("+", 1354, y, 38, false, more);
    }

    private void toggle(String name, int x, int y, boolean on, Runnable action) {
        var area = new Rectangle(x, y, 131, 36);
        buttons.add(new Button(area, action));
        rect(x, y, 131, 36, area.contains(app.pointer) ? HARD : SOFT);
        rect(x + 12, y + 12, 12, 12, on ? MINT : DIM);
        if (!on) rect(x + 14, y + 14, 8, 8, SOFT);
        label(mono, name, x + 33, y + 18, on ? WHITE : DIM);
    }

    private void inspector() {
        rect(1100, Y, 316, H, PANEL);
        label(small, "01   CONTACT", 1122, 770, DIM);
        for (var outcome : SkillReplay.Outcome.values()) {
            if (outcome == SkillReplay.Outcome.BREAK) continue;
            int i = outcome.ordinal();
            button(switch (outcome) {
                case HIT -> "Hit";
                case MISS -> "Miss";
                case BLOCK, BREAK -> "Block";
                case PARRY -> "Parry";
            }, 1122 + i % 2 * 139, 714 - i / 2 * 43, 131,
                outcome == replay.outcome || (outcome == SkillReplay.Outcome.BLOCK && replay.outcome == SkillReplay.Outcome.BREAK), () -> {
                replay.outcome = outcome;
                app.rebuild();
            });
        }
        boolean blocking = replay.outcome == SkillReplay.Outcome.BLOCK || replay.outcome == SkillReplay.Outcome.BREAK;
        if (blocking) {
            toggle("Break", 1122, 623, replay.outcome == SkillReplay.Outcome.BREAK, () -> {
                replay.outcome = replay.outcome == SkillReplay.Outcome.BREAK
                    ? SkillReplay.Outcome.BLOCK : SkillReplay.Outcome.BREAK;
                app.rebuild();
            });
        }
        if (replay.beam()) {
            if (!blocking) label(body, "Windup", 1122, 639, WHITE);
            toggle("24 frames", 1261, 623, replay.extendedWindup, () -> {
                replay.toggleWindup();
                app.restart();
            });
        } else if (replay.outcome == SkillReplay.Outcome.HIT) {
            stepper("Hitstop", replay.hitstop, 621,
                () -> { replay.hitstop = Math.max(0, replay.hitstop - 1); app.rebuild(); },
                () -> { replay.hitstop = Math.min(60, replay.hitstop + 1); app.rebuild(); });
        } else if (!blocking) {
            label(body, "Hitstop", 1122, 639, WHITE);
            label(mono, replay.stop() + " frames", 1300, 639, DIM);
        }
        rect(1122, 599, 270, 1, HARD);
        label(small, "02   PLACEMENT", 1122, 574, DIM);
        button("Left", 1122, 515, 131, replay.dir < 0, () -> face(-1));
        button("Right", 1261, 515, 131, replay.dir > 0, () -> face(1));
        stepper("Target tile", replay.col + 1, 469,
            () -> { replay.col--; app.rebuild(); }, () -> { replay.col++; app.rebuild(); });
        stepper("Row", replay.row + 1, 423,
            () -> { replay.row = Math.max(0, replay.row - 1); app.rebuild(); },
            () -> { replay.row = Math.min(Battlefield.ROWS - 1, replay.row + 1); app.rebuild(); });
        rect(1122, 401, 270, 1, HARD);
        label(small, "03   VISIBLE LAYERS", 1122, 376, DIM);
        var rc = app.renderContext;
        toggle(replay.beam() ? "Beam" : "Blade", 1122, 321, rc.drawRoots, () -> rc.drawRoots = !rc.drawRoots);
        toggle(replay.beam() ? "Accents" : replay.skill.getId().equals("flame_claw") ? "Flames" : "Eddy", 1261, 321,
            rc.drawAttachments, () -> rc.drawAttachments = !rc.drawAttachments);
        toggle("Particles", 1122, 277, replay.showParticles, () -> replay.showParticles = !replay.showParticles);
        toggle("Actors", 1261, 277, replay.showActors, () -> replay.showActors = !replay.showActors);
        toggle("Bloom", 1122, 233, app.bloom, () -> app.bloom = !app.bloom);
        button("Reset", 1261, 233, 131, false, () -> {
            rc.drawRoots = rc.drawAttachments = replay.showParticles = replay.showActors = app.bloom = true;
        });
    }

    private void face(int dir) {
        if (dir == replay.dir) return;
        replay.dir = dir;
        replay.col = Battlefield.COLS - 1 - replay.col;
        app.rebuild();
    }

    private float at(int frame) { return LEFT + SPAN * frame / (float) replay.last(); }

    private void segment(int from, int to, Color color, String name) {
        float w = at(to) - at(from);
        if (w <= 0) return;
        rect(at(from), 64, Math.max(1, w - 2), 28, color);
        if (w > name.length() * 9 + 12) center(small, name, at(from) + w / 2, 78, BG);
    }

    private void timeline() {
        rect(24, 24, 1392, 162, PANEL);
        button(app.playing ? "Pause" : "Play", 48, 128, 90, true, app::toggle);
        button("<", 146, 128, 40, false, () -> app.scrub(replay.frame - 1));
        button(">", 194, 128, 40, false, () -> app.scrub(replay.frame + 1));
        button("Restart", 242, 128, 92, false, app::restart);
        button("Loop", 342, 128, 76, app.loop, () -> app.loop = !app.loop);
        center(mono, "FRAME  " + replay.frame + " / " + replay.last(), 602, 146, WHITE);
        button("Contact  C", 763, 128, 124, false, () -> app.scrub(replay.contact()));
        label(small, "SPEED", 960, 146, DIM);
        for (int i = 0; i < SPEEDS.length; i++) {
            int index = i;
            button(switch (i) {
                case 0 -> "0.1x";
                case 1 -> "0.25x";
                case 2 -> "0.5x";
                case 3 -> "1x";
                default -> "2x";
            }, 1025 + 75 * i, 128, 67, app.speed == i, () -> app.speed = index);
        }
        segment(0, replay.contact(), LILAC, "WINDUP");
        segment(replay.contact(), replay.contact() + replay.stop(), AMBER, "HITSTOP");
        segment(replay.contact() + replay.stop(), replay.recovery(), MINT, "ACTIVE");
        segment(replay.recovery(), replay.end(), DIM, "RECOVERY");
        segment(replay.end(), replay.last(), Color.valueOf("778DAF"), "TAIL");
        for (int i = 0; i <= replay.last(); i++) {
            rect(at(i), 96, 1, i % 5 == 0 ? 9 : 4, DIM);
            if (i % 5 == 0) center(small, Integer.toString(i), at(i), 47, DIM);
        }
        rect(at(replay.frame) - 1.5f, 58, 3, 54, WHITE);
        rect(at(replay.frame) - 5, 108, 10, 7, WHITE);
    }

    // Project into the arena first. The surrounding UI is fitted independently of the battle.
    private Vector2 project(Vector3 value, Vector2 out) {
        app.renderContext.project(value.x, value.y, value.z, out);
        return out.scl(W / app.viewport.getWorldWidth(), H / app.viewport.getWorldHeight()).add(X, Y);
    }

    private void marker(Vector2 p, int radius, Color color) {
        rect(p.x - radius - 1, p.y - radius - 1, 2 * radius + 2, 2 * radius + 2, BG);
        rect(p.x - radius, p.y - radius, 2 * radius, 2 * radius, color);
    }

    private void line(Vector2 from, Vector2 to, Color color) {
        float angle = com.badlogic.gdx.math.MathUtils.atan2Deg(to.y - from.y, to.x - from.x);
        batch.setColor(color);
        batch.draw(app.generated.pixel(), from.x, from.y - 1, 0, 1, from.dst(to), 2,
            1, 1, angle, 0, 0, 1, 1, false, false);
    }

    private final Vector2 axisOffset = new Vector2();

    private void axis(String name, float x, float y, float z, Color color) {
        project(world.set(x, y, z), point).add(axisOffset);
        line(base, point, color);
        center(small, name, point.x + 10, point.y, color);
    }

    private void anchors(int col, int row, int facing) {
        project(CombatSpace.tileCenter(col, row, world), base);
        project(CombatSpace.bodyCenter(col, row, world), point);
        line(base, point, LILAC);
        marker(base, 4, WHITE);
        marker(point, 4, LILAC);
        if (replay.beam()) CombatSpace.beamOrigin(col, row, facing, world);
        else CombatSpace.castOrigin(col, row, facing, world);
        project(world, point);
        marker(point, 5, AMBER);
    }

    private void drawAnchors() {
        for (int row = 0; row < Battlefield.ROWS; row++) {
            for (int col = 0; col < Battlefield.COLS; col++) {
                marker(project(CombatSpace.tileCenter(col, row, world), point), 2, WHITE);
            }
        }
        anchors(replay.col, replay.targetRow(), -replay.dir);
        anchors(replay.originCol(), replay.row, replay.dir);
        String cast = String.format(Locale.ROOT, "CAST XYZ  %+.2f  %+.2f  %+.2f", world.x, world.y, world.z);

        // Draw the positive axes at the scene origin, translated into the corner.
        project(world.setZero(), base);
        axisOffset.set(982, 288).sub(base);
        base.add(axisOffset);
        axis("X", .65f, 0, 0, AMBER);
        axis("Y", 0, .65f, 0, MINT);
        axis("Z", 0, 0, .65f, LILAC);
        rect(40, 222, 590, 35, BG);
        label(small, "TILE", 54, 240, WHITE);
        label(small, "BODY", 111, 240, LILAC);
        label(small, "CAST", 168, 240, AMBER);
        label(small, cast, 229, 240, WHITE);
        label(small, String.format(Locale.ROOT, "TILE W %.3f", Battlefield.panelFloorWidth()), 503, 240, DIM);
    }

    void draw() {
        buttons.clear();
        batch.setProjectionMatrix(app.ui.getCamera().combined);
        batch.begin();
        rect(0, 0, WIDTH, Y, BG);
        rect(0, Y + H, WIDTH, HEIGHT - Y - H, BG);
        rect(0, Y, X, H, BG);
        rect(X + W, Y, WIDTH - X - W, H, BG);
        rect(24, 835, 5, 34, MINT);
        label(title, "VFX Preview", 45, 854, WHITE);
        label(small, "EVOFORCE", 237, 852, DIM);
        skill("wind_strike", 347, "1");
        skill("flame_claw", 552, "2");
        skill("ice_beam", 757, "3");
        button("Anchors   A", 966, 834, 216, app.showAnchors, () -> app.showAnchors = !app.showAnchors);
        if (app.showAnchors) drawAnchors();
        button("Reload shader   F5", 1200, 834, 216, false, app::reload);
        rect(40, 747, 175, 36, BG);
        label(mono, replay.phase(), 54, 765, MINT);
        label(small, "60 Hz", 155, 765, DIM);
        if (!app.notice.isEmpty()) {
            rect(747, 746, 316, 37, BG);
            center(mono, app.notice, 905, 765, WHITE);
        }
        inspector();
        timeline();
        batch.setColor(Color.WHITE);
        batch.end();
    }

    @Override public void dispose() {
        title.dispose();
        body.dispose();
        mono.dispose();
        small.dispose();
    }
}
