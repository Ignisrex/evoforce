package com.silverignis.screens.state;

import com.silverignis.audio.BattleAudioController;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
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
import com.silverignis.input.InputFrame;
import com.silverignis.particles.Anchor;
import com.silverignis.particles.Channel;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.particles.Vfx;
import com.silverignis.input.GameAction;
import com.silverignis.render.RenderContext;
import com.silverignis.render.CharacterBillboard;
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
import com.silverignis.systems.combat.event.DamageEvent;
import com.silverignis.systems.combat.status.visuals.StatusFx;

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

    private final CombatInputBuffer presses = new CombatInputBuffer(this::perform);
    private final BattleAudioController audio;
    private boolean wasGuarding;
    private boolean guardSpent;
    private float breakShake;
    private static final float BREAK_SHAKE_TIME = 0.12f;

    private final WorldRenderer worldRenderer;
    private final ParticleEngine particles;
    private final RenderContext renderContext;
    private final List<CharacterBillboard> characters = new ArrayList<>();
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
        System.out.println("[Battle] Loading crystal cave");
        environment.loadCrystalCave();
        System.out.println("[Battle] Loading panels and effects");
        this.battlefieldDecor = new BattlefieldDecor(battlefield);
        this.panelSurfaces = new PanelSurfaces(battlefield, screen.game.assets, screen.game.particles);

        this.renderContext = screen.game.renderContext;
        characters.add(new CharacterBillboard(screen.game.characters, player));
        for (Enemy enemy : enemies) characters.add(new CharacterBillboard(screen.game.characters, enemy));

        audio = new BattleAudioController(screen.game.audio);
        audio.attach(encounter);
        addCombatantFx(player);
        for (Enemy e : enemies) addCombatantFx(e);

        vfxManager = screen.game.vfxManager;
    }

    private void addCombatantFx(Combatant combatant) {
        encounter.listen(Trigger.ON_DAMAGE_TAKEN, combatant, ev -> StatusFx.damage((DamageEvent) ev.payload, particles));
        encounter.listen(Trigger.ON_GRAVITY_CONSUMED, combatant,
            ev -> Vfx.gravityStreaks().play(particles, Anchor.follow(combatant), Channel.COMBAT));
        encounter.listen(Trigger.ON_SAP_TICK, combatant,
            ev -> Vfx.sapTick().play(particles, Anchor.follow(combatant), Channel.COMBAT));
        GuardFx fx = new GuardFx(combatant);
        encounter.listen(Trigger.ON_BLOCK, combatant, ev -> fx.blocked());
        encounter.listen(Trigger.ON_PARRY, combatant, ev -> fx.parried());
        guardFx.add(fx);
    }

    public Player      getPlayer()  { return player; }
    public List<Enemy> getEnemies() { return enemies; }

    @Override
    public void onEnter() { audio.beginCombat(encounter); }

    @Override
    public void onExit() { presses.clear(); }


    @Override
    public void input(InputFrame frame) {
        presses.accept(frame, player.getActionController().inHitstop());
        holdGuard(frame.isHeld(GameAction.GUARD));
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

            case EXECUTE_BURST -> executeBurst();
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
        audio.beginTick(frame.tick());

        if (encounter.turns().inCombat()) input(frame);
        encounter.tick(delta);

        if (checkBattleOver()) return;
        particles.fixedUpdate(delta);

        // Capture the final tick's feedback before planning filters readiness cues.
        if (encounter.turns().inCombat()) {
            audio.tick(encounter);
            handleSkillSelectOpen(frame);
        }
    }

    @Override
    public void update(float delta) {
        battlefieldDecor.update(delta);
        encounter.collectCoveredTiles(battlefieldDecor::glow);
        encounter.collectEnemyWarnings(battlefieldDecor::warn);

        particles.update(delta);
        player.updateManaPulse(encounter.mana(), delta);
        player.statusFx().update(delta, particles);
        for (Enemy e : enemies) e.statusFx().update(delta, particles);
        breakShake = Math.max(0f, breakShake - delta);
        for (GuardFx fx : guardFx) {
            switch (fx.update(delta)) {
                case RAISED -> Vfx.guardGather().play(particles, fx.anchor(), Channel.COMBAT);
                case BROKEN -> breakShake = BREAK_SHAKE_TIME;
                case NONE -> { }
            }
        }
        environment.update(delta);
        audio.present(encounter);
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
            audio.defeat();
            screen.game.setScreen(new GameOverScreen(screen.game, GameOverScreen.Result.LOST));
            return true;
        }

        screen.game.session.playerProfile.progressPlayer();
        List<RewardOffer> offers = RewardScreen.offersFor(screen.game.session);
        audio.victory(!offers.isEmpty());
        screen.game.setScreen(offers.isEmpty() ? new OverworldScreen(screen.game)
                                               : new RewardScreen(screen.game, offers));
        return true;
    }

    @Override
    public void render(SpriteBatch batch) {
        renderScene(batch, particles, this::submitWorld);
    }

    /** Share the arena, scene target and postprocessing with desktop visual tools. */
    public void renderScene(SpriteBatch batch, ParticleEngine effects, Runnable submitWorld) {
        var viewport = screen.game.viewport;
        int width = viewport.getScreenWidth();
        int height = viewport.getScreenHeight();
        int x = viewport.getScreenX();
        int y = viewport.getScreenY();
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
        renderContext.sprites.beginFrame();
        submitWorld.run();
        renderContext.sprites.upload();
        // Ground markings bypass arena depth but stay beneath character silhouettes.
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        batch.setProjectionMatrix(screen.game.viewport.getCamera().combined);
        batch.begin();
        battlefieldDecor.renderWarnings(renderContext, screen.game.generated.pixel());
        worldRenderer.flushGround(renderContext);
        batch.end();

        var particleBatch = screen.game.particleBatch;
        particleBatch.collect(effects, environment.camera());
        worldRenderer.flushMeshes(environment.camera(), particleBatch);
        screen.game.rendering.resolveScene(battleFrame.getFramebufferHandle());
        // Legacy sprites bypass depth on both single-sample and resolved targets.
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);

        // ── 2D battle pass ────────────────────────────────────────────────
        Gdx.gl.glViewport(0, 0, width, height);
        batch.begin();
        worldRenderer.flush(renderContext);
        batch.end();

        battleFrame.end();
        vfxManager.useAsInput(battleFrame.getColorBufferTexture());
        vfxManager.applyEffects();
        ScreenUtils.clear(Color.BLACK);
        // Offset only the resolved battlefield. Overscan keeps the edges covered.
        if (breakShake > 0f) {
            float remaining = breakShake / BREAK_SHAKE_TIME;
            int pad = Math.round(height * 0.005f * remaining);
            int dx = Math.round(pad * com.badlogic.gdx.math.MathUtils.cos(remaining * 19f));
            int dy = Math.round(pad * 0.5f * com.badlogic.gdx.math.MathUtils.sin(remaining * 12f));
            Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
            Gdx.gl.glScissor(x, y, width, height);
            vfxManager.renderToScreen(x + dx - pad, y + dy - pad, width + pad * 2, height + pad * 2);
            Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
        } else {
            vfxManager.renderToScreen(x, y, width, height);
        }
        viewport.apply();
    }

    private void submitWorld() {
        for (CharacterBillboard actor : characters) actor.submit(worldRenderer, renderContext);
        for (GuardFx fx : guardFx) fx.submit(worldRenderer, renderContext);
        encounter.combat().submitRenderables(worldRenderer, renderContext);
    }

    public void dispose() {
        encounter.combat().closeVisuals();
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
        boolean fresh = presses.freshGuard();
        if (!held) {
            if (fresh) presses.clear();
            guardSpent = false;
            encounter.dropGuard(player);
        } else {
            if (wasGuarding && !guarding && player.canStartAttack()) guardSpent = true;
            if (!guardSpent && encounter.raiseGuard(player, fresh)) {
                audio.guardRaised();
                if (fresh) presses.clear();
            }
        }
        wasGuarding = player.getActionController().isGuarding();
    }

    private boolean executeBurst() {
        if (!player.getCaster().areSkillsLoaded()) return true;
        if (!player.canStartCast()) return false;
        encounter.releaseLoadedSkills(player);
        audio.burstReleased();
        return true;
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
            audio.burstLoaded();
        } else {
            encounter.cast(player, skill);
        }
        return true;
    }

    private void handleSkillSelectOpen(InputFrame frame) {
        boolean open = frame.pressed(GameAction.MENU_OPEN) || frame.isHeld(GameAction.MENU_OPEN);
        if (open && encounter.tryBeginPlanning()) {
            audio.enterPlanning();
            screen.setState(screen.skillSelectState);
        }
    }

}
