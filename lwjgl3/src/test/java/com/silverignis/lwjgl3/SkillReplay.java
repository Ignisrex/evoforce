package com.silverignis.lwjgl3;

import com.silverignis.Main;
import com.silverignis.components.ActionController;
import com.silverignis.components.Caster;
import com.silverignis.components.Team;
import com.silverignis.entities.Battlefield;
import com.silverignis.entities.Enemy;
import com.silverignis.entities.GuardFx;
import com.silverignis.entities.Player;
import com.silverignis.particles.Channel;
import com.silverignis.particles.ParticleEngine;
import com.silverignis.registry.Monster;
import com.silverignis.render.RenderContext;
import com.silverignis.render.CharacterBillboard;
import com.silverignis.render.RenderLayer;
import com.silverignis.render.SceneRenderable;
import com.silverignis.skills.Skill;
import com.silverignis.skills.SkillTargeting;
import com.silverignis.skills.visuals.*;
import com.silverignis.systems.combat.Combatant;
import com.silverignis.systems.combat.ContactResult;
import com.silverignis.visuals.VisualScene;

import static com.silverignis.systems.FixedStepClock.DT;

/** Strike and beam rehearsal. No combat ticks, damage rolls, input or encounter progression. */
final class SkillReplay implements SceneRenderable {
    enum Outcome { HIT, MISS, BLOCK, PARRY, BREAK }

    private final Main game;
    final ParticleEngine particles = new ParticleEngine();
    private VisualScene scene;
    private SkillVisual visual;
    private VisualState state;
    private Player player;
    private Enemy enemy;
    private CharacterBillboard playerView, enemyView;
    private Combatant source, target;
    private GuardFx guard;

    Skill skill;
    Outcome outcome = Outcome.HIT;
    boolean extendedWindup;
    int frame = -1, dir = 1, col = 4, row = 1, hitstop;
    boolean showActors = true, showParticles = true, showGuard = true;

    SkillReplay(Main game) {
        this.game = game;
        skill = game.session.skills.get("flame_claw");
        hitstop = skill.getHit().hitstop();
        seek(contact());
    }

    int originCol() { return col - dir; }
    int targetRow() { return outcome == Outcome.MISS ? (row + 1) % Battlefield.ROWS : row; }


    void toggleWindup() {
        extendedWindup = !extendedWindup;
        reset();
    }

    int contact() { return beam() && extendedWindup ? 24 : skill.getFrames().startup(); }
    boolean beam() { return skill.getShape() == Skill.Shape.BEAM; }

    int stop() {
        if (beam()) return 0;
        return switch (outcome) {
            case HIT -> hitstop;
            case PARRY -> ActionController.PARRY_STOP;
            default -> 0;
        };
    }
    int recovery() { return contact() + stop() + skill.getFrames().active(); }
    int end() { return recovery() + skill.getFrames().recovery(); }
    int last() { return end() + 22; }
    String phase() {
        if (frame < contact()) return "Windup";
        if (frame < contact() + stop()) return "Hitstop";
        if (frame < recovery()) return "Active";
        if (frame < end()) return "Recovery";
        return "Tail";
    }

    void close() {
        if (visual != null) visual.cancel();
        if (scene != null) scene.close();
        particles.clear(Channel.COMBAT);
    }

    void rebuild() {
        int at = frame;
        reset();
        seek(at);
    }

    private void reset() {
        close();
        frame = -1;
        particles.seed(42);
        scene = new VisualScene();
        visual = SkillVisuals.create(skill.getId());
        state = new VisualState();
        state.dir = dir;
        state.row = row;
        state.element = skill.getElement();
        int origin = originCol();
        if (beam()) {
            var span = SkillTargeting.beam(origin, row, dir);
            state.nearCol = span.firstCol();
            state.farCol = span.lastCol();
            state.startupFrames = contact();
            state.activeFrames = skill.getFrames().active();
        } else {
            var strike = SkillTargeting.strike(skill.getShapeConfig(), origin, row, dir, false, x -> x == col);
            for (int i = 0; i < strike.hitTiles(); i++) state.hitTiles.add(strike.hitCol(i));
        }

        int targetRow = targetRow();
        var stats = game.session.playerProfile.getStats();
        player = new Player(dir > 0 ? origin : col, dir > 0 ? row : targetRow, Monster.BEASTKIN,
            game.monsterRegistry.getAnimSet(Monster.BEASTKIN, Team.PLAYER), new Caster(Team.PLAYER), stats);
        enemy = new Enemy(dir > 0 ? col : origin, dir > 0 ? targetRow : row, Monster.LICH,
            game.monsterRegistry.getAnimSet(Monster.LICH, Team.ENEMY), stats);
        playerView = new CharacterBillboard(game.characters, player);
        enemyView = new CharacterBillboard(game.characters, enemy);
        source = dir > 0 ? player : enemy;
        target = dir > 0 ? enemy : player;
        guard = new GuardFx(target);
        if (outcome == Outcome.BLOCK || outcome == Outcome.PARRY || outcome == Outcome.BREAK) {
            var controller = target.getActionController();
            controller.raiseGuard(outcome == Outcome.PARRY);
            if (outcome == Outcome.BREAK) {
                for (int i = contact(); i < ActionController.GUARD_HOLD_TICKS; i++) controller.advance();
            }
        }
        state.casterPos.set(Battlefield.floorX(origin), 0, depth());
        send(VisualEvent.Lifecycle.CAST);
        enter(Phase.WINDUP);
        source.getAnimController().showAction(skill.getPose().windup);
    }

    void seek(int requested) {
        int goal = Math.clamp(requested, 0, last());
        if (visual == null || goal < frame) reset();
        while (frame < goal) advance();
    }

    private void send(VisualEvent event) { visual.onEvent(event, state, particles); }

    private void enter(Phase phase) {
        state.phase = phase;
        state.phaseProgress = 0;
        send(new VisualEvent.Enter(phase));
    }

    private void connect() {
        enter(Phase.ACTIVE);
        source.getAnimController().showAction(skill.getPose().release);
        if (stop() > 0) source.getAnimController().skipToEnd();
        for (int i = 0; i < state.hitTiles.size; i++) {
            var point = new VisualEvent.Point(Battlefield.floorX(state.hitTiles.get(i)), 0, depth());
            state.impactPos.set(point.x(), 0, point.z());
            send(new VisualEvent.Impact(point));
        }
    }

    private void contactTarget() {
        if (outcome == Outcome.MISS || outcome == Outcome.BREAK) return;
        ContactResult result = switch (outcome) {
            case HIT -> {
                target.getAnimController().enterHurt();
                yield new ContactResult(ContactResult.Outcome.HIT, stop(), stop());
            }
            case PARRY -> {
                guard.parried();
                yield new ContactResult(ContactResult.Outcome.PARRY, stop(), stop());
            }
            case BLOCK -> {
                guard.blocked();
                yield ContactResult.BLOCK;
            }
            case MISS, BREAK -> throw new IllegalStateException();
        };
        var point = new VisualEvent.Point(Battlefield.floorX(col), 0, depth());
        send(new VisualEvent.Contact(point, result, () -> point));
    }

    private void advance() {
        frame++;
        scene.tick(DT);
        if (frame == contact()) {
            connect();
            contactTarget();
        }
        if (frame == recovery()) enter(Phase.RECOVERY);
        if (frame == end()) send(VisualEvent.Lifecycle.END);
        state.casterInHitstop = frame >= contact() && frame < contact() + stop();
        if (!visual.isDone()) {
            state.phaseProgress = switch (state.phase) {
                case WINDUP -> frame / (float) contact();
                case ACTIVE -> Math.max(0, frame - contact() - stop()) / (float) skill.getFrames().active();
                case RECOVERY -> (frame - recovery()) / (float) Math.max(1, end() - recovery());
            };
            state.elapsed += DT;
            visual.tick(DT, state);
            visual.transferTo(scene);
        }
        source.getAnimController().holdAction(frame < recovery() + skill.getFrames().recovery());
        source.getAnimController().update(DT, state.casterInHitstop);
        target.getAnimController().update(DT, state.casterInHitstop);
        if (outcome == Outcome.BREAK && frame > 0 && frame <= contact()) {
            target.getActionController().advance();
        }
        if (frame == recovery()) target.getActionController().dropGuard();
        guard.update(DT);
        particles.fixedUpdate(DT);
        particles.update(DT);
    }

    void submitWorld() {
        var renderer = game.worldRenderer;
        if (showActors) {
            playerView.submit(renderer, game.renderContext);
            enemyView.submit(renderer, game.renderContext);
            if (showGuard) guard.submit(renderer, game.renderContext);
        }
        scene.submit(renderer, game.renderContext);
        if (!visual.isDone()) visual.submit(renderer, game.renderContext, state, this);
    }

    @Override public float depth() { return Battlefield.floorZ(row); }
    @Override public RenderLayer layer() { return visual.layer(); }
    @Override public void render(RenderContext rc) { visual.render(rc, state); }
}
