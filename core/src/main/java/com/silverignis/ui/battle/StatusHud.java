package com.silverignis.ui.battle;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.silverignis.assets.GameAssets;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.silverignis.entities.Player;
import com.silverignis.systems.combat.StatusContainer;
import com.silverignis.systems.combat.StatusType;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;
import com.silverignis.ui.theme.UiTheme;

import java.util.EnumMap;
import java.util.EnumSet;

import static com.badlogic.gdx.scenes.scene2d.actions.Actions.*;

/** Stable indicators, harmful effects first. Grow downward only when an extra row is needed. */
public class StatusHud extends Group {

    static final float BAR_HEIGHT = 0.58f;
    private static final StatusType[] TYPES = StatusType.values();
    private static final int COLUMNS = 7;

    private static final float PAD = 0.1f;
    private static final float FADE_TIME = 0.25f;

    private final BitmapFont font;
    private final EnumMap<StatusType, StatusIndicator> indicators = new EnumMap<>(StatusType.class);
    private final Bezel tray;
    private final EnumSet<StatusType> active = EnumSet.noneOf(StatusType.class);
    private final EnumSet<StatusType> displayed = EnumSet.noneOf(StatusType.class);
    private boolean shown = false;

    public StatusHud(RoundedRectShader shader, Viewport viewport, GameAssets assets) {
        tray = new Bezel(shader).fill(UiTheme.SURF_LOW).radius(UiTheme.CORNER_RADIUS);
        addActor(tray);

        Label.LabelStyle style = new Label.LabelStyle(font = genFont(viewport), Color.WHITE);
        for (StatusType t : StatusType.values()) {
            StatusIndicator indicator = new StatusIndicator(assets.statusIcon(t), style, t.isBeneficial());
            indicators.put(t, indicator);
            addActor(indicator);
        }

        getColor().a = 0f;
        setVisible(false);
    }

    /** Update from the player's active statuses; call once per frame before the stage acts. */
    public void refresh(Player player) {
        StatusContainer statuses = player.getStatusContainer();
        active.clear();
        for (StatusType type : TYPES) {
            if (!statuses.has(type)) continue;
            if (type == StatusType.FREEZE && statuses.get(type).blocksCasting()) {
                // Clear the last stack immediately even when the whole tray is fading.
                if (displayed.contains(type)) {
                    indicators.get(type).setVisible(false);
                    displayed.clear();
                }
                continue;
            }
            active.add(type);
            indicators.get(type).update(statuses.get(type));
        }
        boolean any = !active.isEmpty();
        if (any && !active.equals(displayed)) {
            displayed.clear();
            displayed.addAll(active);
            int rows = (active.size() + COLUMNS - 1) / COLUMNS;
            int columns = Math.min(active.size(), COLUMNS);
            tray.setBounds(0, (1 - rows) * BAR_HEIGHT, PAD + columns * StatusIndicator.WIDTH, rows * BAR_HEIGHT);
            int index = 0;
            for (int pass = 0; pass < 2; pass++) {
                for (StatusType type : TYPES) {
                    if (type.isBeneficial() != (pass == 1)) continue;
                    StatusIndicator indicator = indicators.get(type);
                    indicator.setVisible(active.contains(type));
                    if (!indicator.isVisible()) continue;
                    indicator.setPosition(PAD / 2 + index % COLUMNS * StatusIndicator.WIDTH,
                        0.035f - index / COLUMNS * BAR_HEIGHT);
                    index++;
                }
            }
        }

        if (any != shown) {
            shown = any;
            clearActions();
            addAction(any ? sequence(visible(true), fadeIn(FADE_TIME))
                          : sequence(fadeOut(FADE_TIME), visible(false)));
        }
    }

    private static BitmapFont genFont(Viewport viewport) {
        FreeTypeFontGenerator mono = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/JetBrainsMono-Bold.ttf"));
        FreeTypeFontParameter p = new FreeTypeFontParameter();
        int height = Math.max(720, Gdx.graphics.getHeight());
        p.size = Math.round(12f * height / 720f);
        p.minFilter = Texture.TextureFilter.Linear;
        p.magFilter = Texture.TextureFilter.Linear;
        BitmapFont font = mono.generateFont(p);
        font.setUseIntegerPositions(false);
        font.getData().setScale(viewport.getWorldHeight() / height);
        mono.dispose();
        return font;
    }

    public void dispose() {
        font.dispose();
    }
}
