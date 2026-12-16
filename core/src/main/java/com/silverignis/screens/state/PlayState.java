package com.silverignis.screens.state;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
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
    private FrameBuffer battleFrame;
    private final VfxManager vfxManager;

    private boolean transitionScheduled = false;

    /** Ticks a refused press is retried for. A guard press can parry for the same span. */
    private static final int INPUT_BUFFER = 6;
    private GameAction buffered;
    private int bufferTicks;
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
        environment.loadCrystalCave();
        this.battlefieldDecor = new BattlefieldDecor(battlefield);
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
    public void onExit() { buffered = null; }


    @Override
    public void input(InputFrame frame) {
        boolean loadHeld = frame.heldBefore().contains(GameAction.TRIGGER_RIGHT);

        if (buffered != null && (perform(buffered, loadHeld) || --bufferTicks <= 0)) buffered = null;

        for(InputEvent inputEvent : frame.events()) {
            boolean pressed = inputEvent.type() == InputEvent.Type.PRESSED;
            if (inputEvent.action() == GameAction.TRIGGER_RIGHT) {
                loadHeld = pressed;
                continue;
            }
            if (!pressed) continue;

            if (perform(inputEvent.action(), loadHeld)) {
                buffered = null;
            } else {
                buffered = inputEvent.action();
                bufferTicks = INPUT_BUFFER;
            }
        }
        holdGuard(frame.isHeld(GameAction.GUARD));
        handleReleaseSkills(frame);
    }

    /** Whether the press is spent. A refused one is buffered and retried; the latest press wins. */
    private boolean perform(GameAction action, boolean loadHeld) {
        // A released burst owns the caster until its queue empties.
        if (encounter.combat().hasPending(player)) return false;
        return switch (action) {
            case MOVE_UP    -> step(Direction.UP);
            case MOVE_DOWN  -> step(Direction.DOWN);
            case MOVE_LEFT  -> step(Direction.LEFT);
            case MOVE_RIGHT -> step(Direction.RIGHT);

            case ATTACK_BASIC -> encounter.tryCast(player, player.getBasicAttack());
            case GUARD -> false; // stays buffered: holdGuard reads it as a fresh press

            case SKILL_X -> tryFireSlot(SlotKey.X, loadHeld);
            case SKILL_Y -> tryFireSlot(SlotKey.Y, loadHeld);
            case SKILL_B -> tryFireSlot(SlotKey.B, loadHeld);
            default -> true;
        };
    }

    /** Buffered only while the player is committed; a step that is blocked or eaten by a status is spent. */
    private boolean step(Direction dir) {
        if (!player.canMove()) return false;
        encounter.tryMove(player, dir);
        return true;
    }

    public void fixedUpdate(InputFrame frame, float delta) {
        input(frame);
        encounter.tick(delta);
        if (!checkBattleOver()) handleSkillSelectOpen(frame);
    }

    @Override
    public void update(float delta) {
        battlefieldDecor.update(delta);
        encounter.collectCoveredTiles(battlefieldDecor::glow);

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
        int width = Gdx.graphics.getWidth();
        int height = Gdx.graphics.getHeight();
        if (width <= 0 || height <= 0) return;
        // VfxManager's input buffer has no depth attachment. Resolve the complete
        // battle into a depth-backed frame before handing its color to bloom.
        if (battleFrame == null || battleFrame.getWidth() != width || battleFrame.getHeight() != height) {
            if (battleFrame != null) battleFrame.dispose();
            battleFrame = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, true);
        }
        vfxManager.cleanUpBuffers();
        battleFrame.begin();
        screen.game.rendering.beginScene(width, height);
        Gdx.gl.glDepthMask(true);
        ScreenUtils.clear(Color.BLACK, true);

        // ── 3D cave pass ──────────────────────────────────────────────────
        environment.render(width, height);
        battlefieldDecor.render(environment.camera());
        panelSurfaces.render(environment.camera());
        screen.game.rendering.resolveScene(battleFrame.getFramebufferHandle());
        // Clear depth so 2D sprites always draw on top regardless of 3D depth
        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);

        // ── 2D battle pass ────────────────────────────────────────────────
        screen.game.viewport.apply();
        batch.setProjectionMatrix(screen.game.viewport.getCamera().combined);
        batch.begin();
        renderWorld();
        batch.end();

        battleFrame.end();
        vfxManager.useAsInput(battleFrame.getColorBufferTexture());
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
        if (battleFrame != null) battleFrame.dispose();
        battlefieldDecor.dispose();
        panelSurfaces.dispose();
    }

    /**
     * Holding block raises the guard as soon as the player is able. Only a press still in the
     * input buffer opens a parry window, and a guard held until the
     * meter ran out stays down until the button is released.
     */
    private void holdGuard(boolean held) {
        boolean guarding = player.getActionController().isGuarding();
        boolean fresh = buffered == GameAction.GUARD;
        if (!held) {
            if (fresh) buffered = null;
            guardSpent = false;
            encounter.dropGuard(player);
        } else {
            if (wasGuarding && !guarding && player.canStartAttack()) guardSpent = true;
            if (!guardSpent && encounter.raiseGuard(player, fresh) && fresh) buffered = null;
        }
        wasGuarding = player.getActionController().isGuarding();
    }

    private void handleReleaseSkills(InputFrame frame){
        if (!frame.isHeld(GameAction.TRIGGER_RIGHT) && player.getCaster().areSkillsLoaded()) {
            encounter.releaseLoadedSkills(player);
        }
    }

    /** False only when the gate refused; an empty slot spends the press. */
    private boolean tryFireSlot(SlotKey key, boolean loadHeld){
        // Checked *before* popping: a refused cast must not eat the staged card.
        // Cooldown is deliberately not re-checked — the card was filtered against
        // cooldowns when it was staged, which is why this uses cast, not tryCast.
        if (!player.canStartCast()) return false;

        ButtonSlot slot = player.getSlots().get(key);
        if (slot.isEmpty()) return true;

        Skill skill = slot.pop();

        if (loadHeld) {
            encounter.loadSkill(player, skill, key);
        } else {
            encounter.cast(player, skill);
        }
        return true;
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
