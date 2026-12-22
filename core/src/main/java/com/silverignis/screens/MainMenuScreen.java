package com.silverignis.screens;

import com.badlogic.gdx.utils.viewport.FitViewport;
import com.silverignis.settings.SettingsSession;
import com.silverignis.ui.settings.AudioTab;
import com.silverignis.ui.settings.DisplayTab;
import com.silverignis.ui.settings.SettingsStyle;
import com.silverignis.ui.settings.SettingsView;
import com.silverignis.audio.AudioSettings;
import com.silverignis.audio.SoundCue;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.silverignis.Main;
import com.silverignis.input.GameAction;
import com.silverignis.input.InputFrame;
import com.silverignis.ui.MenuBackdrop;
import com.silverignis.ui.MainMenuStyle;
import com.silverignis.ui.UiUtil;

import java.util.ArrayList;
import java.util.List;

public class MainMenuScreen implements Screen {

    final Main game;
    private final MenuBackdrop backdrop;
    private final Stage stage;
    private final MainMenuStyle style;
    private long inputTick;

    private final List<TextButton> buttons = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private int selected = 0;
    private boolean pressing;
    private final Table root = UiUtil.newTable();
    private final Stage settingsStage;
    private final SettingsStyle settingsStyle;
    private SettingsView settings;

    public MainMenuScreen(Main game){
        this.game = game;
        this.backdrop = new MenuBackdrop();
        this.style = new MainMenuStyle(game.generated, game.viewport);
        this.stage = new Stage(game.viewport, game.batch);

        settingsStage = new Stage(new FitViewport(1600, 900), game.batch);
        settingsStyle = new SettingsStyle(game.generated.pixel());

        root.setFillParent(true);
        root.bottom().left().pad(0.4f);
        stage.addActor(root);

        addButton(root, "New Game", this::startGame);
        addButton(root, "Multiplayer", () -> {}).setDisabled(true);
        addButton(root, "Settings", this::openSettings);
        addButton(root, "Exit", () -> Gdx.app.exit());
        root.add(new Label("v" + version(), style.version)).left().padTop(0.1f);

        prepareButtons();
    }

    private void openSettings() {
        game.displaySettings.beginEdit();
        var session = new SettingsSession(() -> {
            if (!game.displaySettings.apply()) return false;
            game.audioSettings.save(Gdx.app.getPreferences(AudioSettings.PREFERENCES));
            return true;
        });
        settings = new SettingsView(settingsStyle,
            List.of(AudioTab.create(settingsStyle, game.audioSettings, game.audio),
                DisplayTab.create(settingsStyle, game.displaySettings)), session, this::closeSettings);
        settingsStage.addActor(settings);
        game.inputMux.removeProcessor(stage);
        game.inputMux.addProcessor(settingsStage);
    }

    private void closeSettings() {
        game.inputMux.removeProcessor(settingsStage);
        settingsStage.clear();
        settings = null;
        game.inputMux.addProcessor(stage);
        game.audio.play(SoundCue.UI_CANCEL);
    }

    private void prepareButtons() {
        root.validate();
        for (TextButton b : buttons) {
            b.setTransform(true);
            b.setOrigin(b.getWidth() / 2f, b.getHeight() / 2f);
        }
        focus(0);
    }

    /** Written by the generateAssetList gradle task from projectVersion. */
    private static String version() {
        var f = Gdx.files.internal("version.txt");
        return f.exists() ? f.readString().trim() : "dev";
    }

    private TextButton addButton(Table root, String text, Runnable action) {
        TextButton b = new TextButton(text, style.button);
        b.setRound(false);   // world-unit stage; see UiUtil.newTable()
        int index = buttons.size();
        b.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) { press(index); }
        });
        b.addListener(new ClickListener() {
            @Override public void enter(InputEvent event, float x, float y, int pointer, Actor from) {
                if (pointer == -1 && !b.isDisabled()) focus(index);
            }
        });
        buttons.add(b);
        actions.add(action);
        root.add(b).size(MainMenuStyle.BUTTON_W, MainMenuStyle.BUTTON_H).padBottom(MainMenuStyle.BUTTON_GAP).row();
        return b;
    }

    /** Punch the plate and flash it, then run the button's action. */
    private void press(int index) {
        if (pressing) return;
        pressing = true;
        game.audio.play(SoundCue.UI_CONFIRM);
        TextButton b = buttons.get(index);
        b.setStyle(style.buttonPressed);
        b.addAction(Actions.sequence(
            Actions.scaleTo(0.94f, 0.94f, 0.05f, Interpolation.pow2Out),
            Actions.scaleTo(1f, 1f, 0.12f, Interpolation.swingOut),
            Actions.run(() -> {
                pressing = false;
                focus(index);
                actions.get(index).run();
            })));
    }

    private void focus(int index) {
        if (selected != index) game.audio.play(SoundCue.UI_NAVIGATE);
        buttons.get(selected).setStyle(style.button);
        selected = index;
        buttons.get(selected).setStyle(style.buttonFocused);
    }

    /** Move the focus by `dir`, skipping disabled buttons. */
    private void moveFocus(int dir) {
        int n = buttons.size(), i = selected;
        do { i = (i + dir + n) % n; } while (buttons.get(i).isDisabled() && i != selected);
        focus(i);
    }

    private void startGame() {
        game.setScreen(new OverworldScreen(game));
    }

    @Override
    public void show() {
        game.inputMux.addProcessor(stage);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.BLACK);

        InputFrame frame = game.input.nextFrame(inputTick++);
        if (settings != null) {
            settings.input(frame, game.input.activeDevice(), delta);
            if (settings != null) {
                settingsStage.getViewport().apply();
                settingsStage.act(delta);
                settingsStage.draw();
                return;
            }
            renderMenu(delta);
            return;
        }

        if (frame.pressed(GameAction.MOVE_UP)) moveFocus(-1);
        if (frame.pressed(GameAction.MOVE_DOWN)) moveFocus(1);
        if (frame.pressed(GameAction.SKILL_SELECT_CONFIRM)) press(selected);
        renderMenu(delta);
    }

    private void renderMenu(float delta) {
        backdrop.update(delta);

        game.viewport.apply();
        game.batch.setProjectionMatrix(game.viewport.getCamera().combined);

        game.batch.begin();
        backdrop.draw(game.batch, game.viewport.getWorldWidth(), game.viewport.getWorldHeight());
        game.batch.end();

        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        if(width <= 0 || height <= 0) return;
        game.viewport.update(width, height, true);
        settingsStage.getViewport().update(width, height, true);
    }

    @Override
    public void pause() {

    }

    @Override
    public void resume() {

    }

    @Override
    public void hide() {
        game.inputMux.removeProcessor(settingsStage);
        game.inputMux.removeProcessor(stage);
    }

    @Override
    public void dispose() {
        settingsStage.dispose();
        settingsStyle.dispose();
        backdrop.dispose();
        stage.dispose();
        style.dispose();
    }
}
