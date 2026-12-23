package com.silverignis.screens;

import com.badlogic.gdx.Screen;
import com.silverignis.Main;
import com.silverignis.components.Team;
import com.silverignis.entities.Enemy;
import com.silverignis.entities.Player;
import com.silverignis.input.InputPrompts;
import com.silverignis.registry.Monster;
import com.silverignis.screens.state.GameScreenState;
import com.silverignis.screens.state.PlayState;
import com.silverignis.screens.state.SkillSelectState;
import com.silverignis.systems.Encounter;
import com.silverignis.systems.FixedStepClock;
import com.silverignis.systems.SpawnSystem;
import com.silverignis.ui.battle.BattleHud;
import com.silverignis.ui.debug.FpsHud;

import java.util.List;

public class GameScreen implements Screen {

    public Main game;
    private final FixedStepClock clock =  new FixedStepClock();

    //States
    public final PlayState playState;
    public final SkillSelectState skillSelectState;
    private GameScreenState currentState;

    /** The battle itself. Owned here rather than by PlayState because
     *  SkillSelectState and the HUDs read it too. */
    public final Encounter encounter;

    public final InputPrompts prompts;
    private final BattleHud battleHud;
    private final FpsHud fpsHud = new FpsHud();

    public GameScreen(Main game) {
        this(game, new java.util.Random());
    }

    /** Supply a repeatable enemy lineup for desktop rendering checks. */
    public GameScreen(Main game, java.util.Random spawnRandom) {
        this.game = game;
        System.out.println("[Battle] Creating encounter");

        var profile = game.session.playerProfile;
        Monster species = profile.getSpecies();
        Player player = new Player(1, 1, species,
            game.monsterRegistry.getAnimSet(species, Team.PLAYER),
            profile.getCaster(), profile.getStats());
        List<Enemy> enemies = new SpawnSystem(game.session.spawnTable,
                                              game.monsterRegistry,
                                              game.session.skills, spawnRandom)
            .spawnNext(profile.getProgressionLevel());
        this.encounter = Encounter.create(player, enemies,
                                          profile.getManaStats(),
                                          game.particles);

        prompts = new InputPrompts(game.input);
        System.out.println("[Battle] Loading HUD");
        battleHud = new BattleHud(game, player, encounter, prompts);

        this.playState = new PlayState(this);
        System.out.println("[Battle] Loading skill selection");
        this.skillSelectState = new SkillSelectState(this);

        setState(encounter.tryBeginPlanning() ? skillSelectState : playState);
        System.out.println("[Battle] Ready for first frame");
    }

    public void setState(GameScreenState nextState) {
        if (currentState == nextState) return;
        if (currentState != null) currentState.onExit();
        currentState = nextState;
        currentState.onEnter();
    }

    @Override
    public void show() {
    }

    @Override
    public void render(float delta) {

        if(currentState == playState) {
            clock.add(delta);
            while(game.getScreen() == this && currentState == playState && clock.step()) {
                playState.fixedUpdate(game.input.nextFrame(clock.tick()), FixedStepClock.DT);
                battleHud.finishTick();
            }
        } else {
            currentState.input(game.input.nextFrame(clock.tick()));
        }
        currentState.update(delta);
        game.renderContext.alpha = clock.alpha();
        currentState.render(game.batch);

        if (currentState != skillSelectState || skillSelectState.isTucked()) {
            battleHud.refresh(currentState == skillSelectState);
            battleHud.act(delta);
            battleHud.draw();
        }
        renderDebugHud(delta);
    }

    private void renderDebugHud(float delta) {
        game.batch.begin();
        int combo = 0;
        for (var e : encounter.enemies()) combo = Math.max(combo, e.getActionController().comboHits());
        fpsHud.render(game.batch, game.viewport, game.font, delta, combo);
        game.batch.end();
    }

    @Override
    public void resize(int width, int height) {
        if(width <= 0 || height <= 0) return;
        game.viewport.update(width, height, true);
        currentState.resize(width, height);
    }

    @Override
    public void pause() {

    }

    @Override
    public void resume() {

    }

    @Override
    public void hide() { encounter.combat().closeVisuals(); }

    @Override
    public void dispose() {
        playState.dispose();
        skillSelectState.dispose();
        battleHud.dispose();
    }
}
