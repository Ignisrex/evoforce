package com.silverignis.ui.battle;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.Main;
import com.silverignis.assets.GameAssets;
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
    private final GameAssets assets;
    private final ManaCues cues = new ManaCues();
    private final Encounter encounter;
    private final InputManager input;
    private final InputPrompts prompts;
    private final BitmapFont keyFont;
    private final BitmapFont enemyHpFont;
    private final BitmapFont enemyCountFont;
    private final CardEffectRenderer effects;
    private final RoundedRectShader hudShader;
    private final Stage hudStage;
    private final CombatNumbers numbers;
    private final ManaBarHud manaBarHud;
    private final GuardBarHud guardBarHud;
    private final SlotsHud slotsHud;
    private final LoadedHud loadedHud;
    private final LifeBarHud lifeBarHud;
    private final StatusHud statusHud;
    private final Label turnNumber;
    private int shownTurn;
    private final BasicAttackHud basicAttackHud;

    public BattleHud(Main game, Player player, Encounter encounter, InputPrompts prompts) {
        this.player = player;
        assets = game.assets;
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
        enemyHpFont = readoutFont(mono, 45, game.viewport.getWorldHeight());
        enemyCountFont = readoutFont(mono, 39, game.viewport.getWorldHeight());
        numbers = new CombatNumbers(game.renderContext, encounter, player, height, game.viewport.getWorldHeight());
        mono.dispose();
        Label.LabelStyle keyStyle = new Label.LabelStyle(keyFont, Color.WHITE);
        this.slotsHud       = new SlotsHud(hudShader, keyStyle, effects);
        this.loadedHud      = new LoadedHud(hudShader, keyStyle, effects);
        this.lifeBarHud     = new LifeBarHud(hudShader, keyStyle);
        this.manaBarHud     = new ManaBarHud(hudShader, keyStyle);
        this.guardBarHud    = new GuardBarHud(hudShader, keyStyle, pixel);
        encounter.listen(Trigger.ON_BLOCK, player, event -> guardBarHud.blocked());
        encounter.listen(Trigger.ON_PARRY, player, event -> guardBarHud.parried());
        this.statusHud      = new StatusHud(hudShader, game.viewport, assets);
        this.basicAttackHud = new BasicAttackHud(game.generated, keyStyle);

        this.hudStage = new Stage(game.viewport, game.batch);
        for (var enemy : encounter.enemies())
            hudStage.addActor(new EnemyReadout(enemy, game.renderContext, assets, enemyHpFont, enemyCountFont));
        hudStage.addActor(numbers);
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

        Table turn = UiUtil.newTable();
        turn.setBackground(new BezelDrawable(hudShader, UiTheme.PANEL, UiTheme.CYAN_45,
            UiTheme.BORDER_THIN, UiTheme.CORNER_RADIUS));
        turn.add(new Label("TURN", keyStyle)).padRight(.11f);
        turnNumber = new Label("", keyStyle);
        turnNumber.setColor(UiTheme.CYAN_HI);
        turn.add(turnNumber);
        turn.pad(.10f, .18f, .10f, .18f);
        Table center = UiUtil.newTable();
        center.setFillParent(true);
        center.top().padTop(LifeBarHud.MARGIN_TOP - .10f);
        center.add(turn);
        hudStage.addActor(center);
    }

    // Two samples per pixel at 4K. Mipmaps keep the stroke smooth at smaller
    // viewport sizes without rebuilding glyphs on resize or monitor changes.
    private static BitmapFont readoutFont(FreeTypeFontGenerator mono, int pixelsAt4K, float worldHeight) {
        var params = new FreeTypeFontGenerator.FreeTypeFontParameter();
        params.characters = "0123456789+ ";
        params.size = pixelsAt4K * 2;
        params.borderWidth = 6f;
        params.borderColor = Color.valueOf("0C0A1C");
        params.genMipMaps = true;
        params.minFilter = Texture.TextureFilter.MipMapLinearLinear;
        params.magFilter = Texture.TextureFilter.Linear;
        BitmapFont font = mono.generateFont(params);
        font.setUseIntegerPositions(false);
        font.getData().setScale(worldHeight / (2160f * 2f));
        return font;
    }

    public void finishTick() {
        numbers.finishTick();
    }

    public void refresh(boolean tucked) {
        int current = encounter.turns().number();
        if (current != shownTurn) {
            shownTurn = current;
            turnNumber.setText(Integer.toString(current));
            turnNumber.clearActions();
            turnNumber.getColor().a = .5f;
            turnNumber.addAction(Actions.fadeIn(.14f));
        }
        numbers.setVisible(!tucked);
        boolean pending = encounter.combat().hasPending(player);
        boolean loading = !tucked && input.isHeld(GameAction.LOAD_MODIFIER);
        // A step or recovery temporarily prevents casting without changing the bonus.
        // Rechecking canStartCast here would replay the ignition after every step.
        boolean active = !tucked && player.isAlive();
        boolean castLocked = active && player.getStatusContainer().blocksCasting();
        boolean previewEnabled = active && !castLocked && !pending;
        loadedHud.refresh(player.getCaster(), loading, prompts, tucked, current);
        slotsHud.refresh(player.getSlots(), prompts, encounter.mana(), loading,
            player.getCaster().loadedCount(), previewEnabled, tucked, castLocked, current);
        basicAttackHud.refresh(player, prompts.label(GameAction.ATTACK_BASIC));
        lifeBarHud.refresh(player);
        if (!tucked && player.isAlive()) {
            switch (cues.update(encounter.mana(), pending)) {
                case READY -> assets.playSelectionCue(false);
                case FULL -> assets.playSelectionCue(true);
                case NONE -> { }
            }
        }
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
        numbers.dispose();
        keyFont.dispose();
        enemyHpFont.dispose();
        enemyCountFont.dispose();
        effects.dispose();
        hudShader.dispose();
    }
}
