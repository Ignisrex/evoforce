package com.silverignis.screens.state;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.crashinvaders.vfx.VfxManager;
import com.silverignis.components.Direction;
import com.silverignis.entities.Battlefield;
import com.silverignis.entities.Enemy;
import com.silverignis.entities.GuardFx;
import com.silverignis.entities.Player;
import com.silverignis.environment.BattlefieldDecor;
import com.silverignis.input.InputEvent;
import com.silverignis.input.InputFrame;
import com.silverignis.particles.Channel;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.particles.Vfx;
import com.silverignis.input.GameAction;
import com.silverignis.render.RenderContext;
import com.silverignis.render.SceneRenderable;
import com.silverignis.render.WorldRenderer;
import com.silverignis.rewards.RewardOffer;
import com.silverignis.screens.GameOverScreen;
import com.silverignis.screens.GameScreen;
import com.silverignis.screens.OverworldScreen;
import com.silverignis.screens.RewardScreen;
import com.silverignis.skills.Skill;
import com.silverignis.skills.slots.ButtonSlot;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.environment.GameEnvironment;
import com.silverignis.environment.PanelSurfaces;
import com.silverignis.systems.Encounter;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.Trigger;

import java.util.ArrayList;
import java.util.List;

public class PlayState implements GameScreenState {

    private GameScreen screen;

    private final Battlefield battlefield;
    private final Encounter encounter;
    private final Player player;
    private final List<Enemy> enemies;

    private final GameEnvironment environment;
    private final VfxManager vfxManager;

    private boolean transitionScheduled = false;

    /** Ticks after a press in which the guard it raises can still parry. */
    private static final int GUARD_BUFFER = 8;
    private int guardBuffer;
    private boolean wasGuarding;
    private boolean guardSpent;

    private final WorldRenderer worldRenderer;
    private final ParticleEngine particles;
    private final RenderContext renderContext;
    private final SceneRenderable playerShadow;
    private final SceneRenderable[] enemyShadows;
    private final SceneRenderable[] enemyHpLabels;
    private final List<GuardFx> guardFx = new ArrayList<>();
    private final BattlefieldDecor battlefieldDecor;
    private final PanelSurfaces panelSurfaces;

    public PlayState(GameScreen screen) {
        this.screen = screen;

        this.encounter = screen.encounter;
        this.player    = encounter.player();
        this.enemies   = encounter.enemies();

        battlefield = this.encounter.battleState().battlefield;
        this.worldRenderer = screen.game.worldRenderer;
        this.particles = screen.game.particles;
        this.environment = screen.game.environment;
        environment.rebuild(MathUtils.random.nextLong());
        this.battlefieldDecor = new BattlefieldDecor(environment, battlefield);
        this.panelSurfaces = new PanelSurfaces(battlefield, screen.game.assets, screen.game.particles);

        Texture shadowTex = screen.game.generated.shadow();
        this.renderContext = screen.game.renderContext;
        this.playerShadow = player.shadowView(shadowTex);
        this.enemyShadows = new SceneRenderable[enemies.size()];
        this.enemyHpLabels = new SceneRenderable[enemies.size()];
        for (int i = 0; i < enemies.size(); i++){
            enemyShadows[i] = enemies.get(i).shadowView(shadowTex);
            enemyHpLabels[i] = enemies.get(i).hpLabelView();
        }

        addGuardFx(player);
        for (Enemy e : enemies) addGuardFx(e);

        vfxManager = screen.game.vfxManager;
    }

    private void addGuardFx(Combatant combatant) {
        GuardFx fx = new GuardFx(combatant);
        encounter.listen(Trigger.ON_BLOCK, combatant, ev -> fx.blocked());
        encounter.listen(Trigger.ON_PARRY, combatant, ev -> fx.parried());
        guardFx.add(fx);
    }

    public Player      getPlayer()  { return player; }
    public List<Enemy> getEnemies() { return enemies; }

    @Override
    public void onEnter() {}

    @Override
    public void onExit() {}


    @Override
    public void input(InputFrame frame) {
        boolean loadHeld = frame.heldBefore().contains(GameAction.TRIGGER_RIGHT);

        for(InputEvent inputEvent : frame.events()) {
            boolean pressed = inputEvent.type() == InputEvent.Type.PRESSED;
            if (inputEvent.action() == GameAction.TRIGGER_RIGHT) {
                loadHeld = pressed;
                continue;
            }
            if (!pressed) continue;

            switch (inputEvent.action()) {
                case MOVE_UP -> encounter.tryMove(player, Direction.UP);
                case MOVE_DOWN -> encounter.tryMove(player, Direction.DOWN);
                case MOVE_LEFT  -> encounter.tryMove(player, Direction.LEFT);
                case MOVE_RIGHT -> encounter.tryMove(player, Direction.RIGHT);

                case ATTACK_BASIC -> encounter.tryCast(player, player.getBasicAttack());
                case GUARD -> guardBuffer = GUARD_BUFFER;

                case SKILL_X -> tryFireSlot(SlotKey.X, loadHeld);
                case SKILL_Y -> tryFireSlot(SlotKey.Y, loadHeld);
                case SKILL_B -> tryFireSlot(SlotKey.B, loadHeld);
                default -> {}
            }
        }
        holdGuard(frame.isHeld(GameAction.GUARD));
        handleReleaseSkills(frame);
    }

    public void fixedUpdate(InputFrame frame, float delta) {
        input(frame);
        encounter.tick(delta);
        if (!checkBattleOver()) handleSkillSelectOpen(frame);
    }

    @Override
    public void update(float delta) {
        encounter.collectCoveredTiles(battlefieldDecor::glow);
        battlefieldDecor.update(delta);

        particles.update(delta);
        player.statusFx().update(delta, particles);
        for (Enemy e : enemies) e.statusFx().update(delta, particles);
        for (GuardFx fx : guardFx) {
            if (fx.update(delta)) Vfx.guardGather().play(particles, fx.anchor(), Channel.COMBAT);
        }
        environment.update(delta);
    }

    /** The encounter reports the result; deciding what a result *means* for the
     *  run — progression, rewards, which screen comes next — is this screen's job. */
    private boolean checkBattleOver() {
        if (transitionScheduled) return true;

        Encounter.Outcome outcome = encounter.outcome();
        if (outcome == Encounter.Outcome.ONGOING) return false;

        encounter.finish();
        encounter.resetStaging();
        transitionScheduled = true;

        if (outcome == Encounter.Outcome.DEFEAT) {
            screen.game.setScreen(new GameOverScreen(screen.game, GameOverScreen.Result.LOST));
            return true;
        }

        screen.game.session.playerProfile.progressPlayer();
        List<RewardOffer> offers = RewardScreen.offersFor(screen.game.session);
        screen.game.setScreen(offers.isEmpty() ? new OverworldScreen(screen.game)
                                               : new RewardScreen(screen.game, offers));
        return true;
    }

    @Override
    public void render(SpriteBatch batch) {
        ScreenUtils.clear(Color.BLACK);

        vfxManager.cleanUpBuffers();
        vfxManager.beginInputCapture();

        ScreenUtils.clear(Color.BLACK);

        // ── 3D cave pass ──────────────────────────────────────────────────
        environment.render(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        panelSurfaces.render(environment.camera());
        // Clear depth so 2D sprites always draw on top regardless of 3D depth
        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);

        // ── 2D battle pass ────────────────────────────────────────────────
        screen.game.viewport.apply();
        batch.setProjectionMatrix(screen.game.viewport.getCamera().combined);
        batch.begin();
        renderWorld();
        batch.end();

        vfxManager.endInputCapture();
        vfxManager.applyEffects();
        vfxManager.renderToScreen();
    }

    @Override
    public void resize(int width, int height) {
        environment.resize(width, height);
    }

    public void renderWorld() {
        worldRenderer.submit(playerShadow);
        if (player.isAlive()) worldRenderer.submit(player);
        for (int i = 0; i<enemies.size(); i++){
            Enemy e = enemies.get(i);
            if (e.isDead()) continue;
            worldRenderer.submit(enemyShadows[i]);
            worldRenderer.submit(e);
            worldRenderer.submit(enemyHpLabels[i]);
        }
        for (GuardFx fx : guardFx) worldRenderer.submit(fx);
        encounter.combat().submitRenderables(worldRenderer);
        worldRenderer.submit(particles.emitters());
        worldRenderer.flush(renderContext);
    }

    public void dispose() {
        BattlefieldDecor.clear(environment);
        panelSurfaces.dispose();
    }

    /**
     * Holding block raises the guard as soon as the player is able. Only a press made within
     * the last {@link #GUARD_BUFFER} ticks opens a parry window, and a guard held until the
     * meter ran out stays down until the button is released.
     */
    private void holdGuard(boolean held) {
        boolean guarding = player.getActionController().isGuarding();
        if (!held) {
            guardBuffer = 0;
            guardSpent = false;
            encounter.dropGuard(player);
        } else {
            if (wasGuarding && !guarding && player.canStartAttack()) guardSpent = true;
            if (!guardSpent && encounter.raiseGuard(player, guardBuffer > 0)) guardBuffer = 0;
            else if (guardBuffer > 0) guardBuffer--;
        }
        wasGuarding = player.getActionController().isGuarding();
    }

    private void handleReleaseSkills(InputFrame frame){
        if (!frame.isHeld(GameAction.TRIGGER_RIGHT) && player.getCaster().areSkillsLoaded()) {
            encounter.releaseLoadedSkills(player);
        }
    }

    private void tryFireSlot(SlotKey key, boolean loadHeld){
        // Checked *before* popping: a refused cast must not eat the staged card.
        // Cooldown is deliberately not re-checked — the card was filtered against
        // cooldowns when it was staged, which is why this uses cast, not tryCast.
        if (!player.canStartCast()) return;

        ButtonSlot slot = player.getSlots().get(key);
        if (slot.isEmpty()) return;

        Skill skill = slot.pop();

        if (loadHeld) {
            encounter.loadSkill(player, skill, key);
        } else {
            encounter.cast(player, skill);
        }
    }

    private void handleSkillSelectOpen(InputFrame frame) {
        boolean open = frame.isHeld(GameAction.MENU_OPEN)
            || (frame.isHeld(GameAction.TRIGGER_LEFT) && frame.isHeld(GameAction.TRIGGER_RIGHT));
        if (open
            && encounter.mana().canOpenMenu()
            && !encounter.combat().hasPending(player)) {
            screen.setState(screen.skillSelectState);
        }
    }

}
