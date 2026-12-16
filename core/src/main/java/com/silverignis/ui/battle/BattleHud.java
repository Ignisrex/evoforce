package com.silverignis.ui.battle;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.Main;
import com.silverignis.entities.Player;
import com.silverignis.input.GameAction;
import com.silverignis.input.InputManager;
import com.silverignis.input.InputPrompts;
import com.silverignis.systems.Encounter;
import com.silverignis.systems.combat.Trigger;
import com.silverignis.ui.components.BezelDrawable;
import com.silverignis.ui.theme.UiTheme;
import com.silverignis.ui.UiUtil;
import com.silverignis.ui.cards.CardEffectRenderer;
import com.silverignis.ui.components.RoundedRectShader;

public final class BattleHud implements Disposable {
    private final Player player;
    private final Encounter encounter;
    private final InputManager input;
    private final InputPrompts prompts;
    private final BitmapFont keyFont;
    private final CardEffectRenderer effects;
    private final RoundedRectShader hudShader;
    private final Stage hudStage;
    private final ManaBarHud manaBarHud;
    private final GuardBarHud guardBarHud;
    private final SlotsHud slotsHud;
    private final LoadedHud loadedHud;
    private final LifeBarHud lifeBarHud;
    private final StatusHud statusHud;
    private final BasicAttackHud basicAttackHud;

    public BattleHud(Main game, Player player, Encounter encounter, InputPrompts prompts) {
        this.player = player;
        this.encounter = encounter;
        this.input = game.input;
        this.prompts = prompts;
        Texture pixel = game.generated.pixel();
        effects = new CardEffectRenderer(pixel);
        this.hudShader      = new RoundedRectShader(pixel);
        FreeTypeFontGenerator mono = new FreeTypeFontGenerator(Gdx.files.internal("ui/fonts/JetBrainsMono-Bold.ttf"));
        // Keep hints within the fixed world-unit panel at small window sizes.
        int height = Math.max(720, Gdx.graphics.getHeight());
        int pixels = Math.round(13f * height / 720f);
        keyFont = UiUtil.genFont(mono, pixels, game.viewport.getWorldHeight() / height);
        mono.dispose();
        Label.LabelStyle keyStyle = new Label.LabelStyle(keyFont, Color.WHITE);
        this.slotsHud       = new SlotsHud(hudShader, keyStyle, effects);
        this.loadedHud      = new LoadedHud(hudShader, keyStyle, effects);
        this.lifeBarHud     = new LifeBarHud(hudShader, keyStyle);
        this.manaBarHud     = new ManaBarHud(hudShader, keyStyle);
        this.guardBarHud    = new GuardBarHud(hudShader, keyStyle, pixel);
        encounter.listen(Trigger.ON_BLOCK, player, event -> guardBarHud.blocked());
        encounter.listen(Trigger.ON_PARRY, player, event -> guardBarHud.parried());
        this.statusHud      = new StatusHud(hudShader, game.viewport);
        this.basicAttackHud = new BasicAttackHud(game.generated, keyStyle);

        this.hudStage = new Stage(game.viewport, game.batch);
        hudStage.addActor(basicAttackHud);
        hudStage.addActor(slotsHud);
        hudStage.addActor(loadedHud);

        Table bars = UiUtil.newTable();
        bars.setBackground(new BezelDrawable(hudShader, UiTheme.PANEL, UiTheme.OUTLINE_V_60,
            UiTheme.BORDER_THIN, UiTheme.CORNER_RADIUS));
        bars.pad(0.10f, 0.16f, 0.08f, 0.16f);
        bars.defaults().width(VitalsMeter.WIDTH);
        bars.add(lifeBarHud).height(LifeBarHud.BAR_HEIGHT).row();
        bars.add(manaBarHud).height(ManaBarHud.BAR_HEIGHT).padTop(0.045f).row();
        bars.add(guardBarHud).height(GuardBarHud.BAR_HEIGHT).padTop(0.045f);

        Table root = UiUtil.newTable();
        root.setFillParent(true);
        root.top().left().padTop(LifeBarHud.MARGIN_TOP - 0.1f).padLeft(LifeBarHud.MARGIN_LEFT - 0.16f);
        root.add(bars).row();
        root.add(statusHud).size(VitalsMeter.WIDTH, StatusHud.BAR_HEIGHT).padTop(0.06f);
        hudStage.addActor(root);
    }

    public void refresh(boolean tucked) {
        boolean pending = encounter.combat().hasPending(player);
        boolean loading = !tucked && input.isHeld(GameAction.LOAD_MODIFIER);
        // A step or recovery temporarily prevents casting without changing the bonus.
        // Rechecking canStartCast here would replay the ignition after every step.
        boolean previewEnabled = !tucked && player.isAlive() && !player.getStatusContainer().blocksCasting()
            && !pending;
        loadedHud.refresh(player.getCaster(), loading, prompts, tucked);
        slotsHud.refresh(player.getSlots(), prompts, encounter.mana(), loading, player.getCaster().loadedCount(), previewEnabled, tucked);
        basicAttackHud.refresh(player, prompts.label(GameAction.ATTACK_BASIC));
        lifeBarHud.refresh(player);
        manaBarHud.refresh(encounter.mana(), pending, tucked,
            prompts.label(GameAction.MENU_OPEN));
        guardBarHud.refresh(player.getActionController());
        statusHud.refresh(player);
    }

    public void act(float delta) {
        hudStage.act(delta);
    }

    public void draw() {
        hudStage.draw();
    }

    @Override
    public void dispose() {
        hudStage.dispose();
        statusHud.dispose();
        keyFont.dispose();
        effects.dispose();
        hudShader.dispose();
    }
}
