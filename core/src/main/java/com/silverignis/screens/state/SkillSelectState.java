package com.silverignis.screens.state;

import com.silverignis.audio.SoundCue;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.silverignis.input.InputEvent;
import com.silverignis.input.InputFrame;
import com.silverignis.screens.GameScreen;
import com.silverignis.skills.slots.SlotKey;
import com.silverignis.systems.staging.StagingRules.Failure;
import com.silverignis.systems.staging.StagingSession;
import com.silverignis.ui.SkillSelectOverlay;
import com.silverignis.ui.staging.StagingNavigator;
import com.silverignis.ui.staging.EffectSubject;

import java.util.List;

public final class SkillSelectState implements GameScreenState {
    private final GameScreen screen;
    private final SkillSelectOverlay overlay;
    private StagingSession session;
    private StagingNavigator navigation;
    private List<EffectSubject> subjects;

    public SkillSelectState(GameScreen screen) {
        this.screen = screen;
        var species = screen.encounter.player().getSpecies();
        overlay = new SkillSelectOverlay(screen.game.generated, screen.game.viewport, screen.game.batch,
            screen.prompts, screen.game.assets, species);
    }

    @Override
    public void onEnter() {
        session = screen.encounter.staging();
        subjects = EffectSubject.capture(screen.encounter);
        navigation = new StagingNavigator(key -> session.stack(key).size(), subjects.size());
        overlay.onShow(screen.encounter);
        screen.game.audio.play(SoundCue.STAGE_OPEN);
    }

    @Override
    public void onExit() {
        session = null;
        navigation = null;
        subjects = null;
    }

    @Override
    public void input(InputFrame frame) {
        for (InputEvent event : frame.events()) {
            if (session.state() != StagingSession.State.OPEN) return;
            if (event.type() != InputEvent.Type.PRESSED) continue;
            int inspectionCount = navigation.modal() == StagingNavigator.Modal.EFFECTS
                ? subjects.get(navigation.subjectIndex()).effects().size() : screen.playState.getPlayer().getCaster().getTraits().all().size();
            Focus before = focus();
            switch (navigation.press(event.action(), session.hand().size(), inspectionCount)) {
                case ASSIGN_X -> assign(SlotKey.X);
                case ASSIGN_Y -> assign(SlotKey.Y);
                case ASSIGN_B -> assign(SlotKey.B);
                case UNDO_LAST -> undoFeedback(session.undoLast());
                case UNDO_SLOT -> undoFeedback(session.undoSlot(navigation.slot()));
                case COMMIT -> {
                    if (session.commit()) {
                        screen.game.audio.play(SoundCue.STAGE_CONFIRM);
                        overlay.confirmFlourish(session);
                        exit();
                    }
                }
                case CANCEL -> {
                    if (session.cancel()) {
                        screen.game.audio.play(SoundCue.STAGE_PASS);
                        exit();
                    }
                }
                case NONE -> navigationFeedback(before);
            }
        }
    }

    private record Focus(StagingNavigator.Zone zone, StagingNavigator.Modal modal, int hand,
                         int slot, int depth, int subject, int inspection, boolean right, boolean tucked) {}

    private Focus focus() {
        return new Focus(navigation.zone(), navigation.modal(), navigation.handIndex(),
            navigation.slotIndex(), navigation.depth(), navigation.subjectIndex(),
            navigation.inspectionIndex(), navigation.rightChoice(), navigation.tucked());
    }

    private void navigationFeedback(Focus before) {
        Focus after = focus();
        if (before.equals(after)) return;
        if (before.tucked() != after.tucked()) {
            screen.game.audio.play(after.tucked() ? SoundCue.FIELD_VIEW : SoundCue.FIELD_RETURN);
        } else if (before.modal() != after.modal()) {
            screen.game.audio.play(after.modal() == StagingNavigator.Modal.NONE
                ? SoundCue.UI_CANCEL : SoundCue.UI_CONFIRM);
        } else if (before.hand() != after.hand()) {
            screen.game.audio.play(SoundCue.HAND_NAVIGATE);
        } else {
            screen.game.audio.play(SoundCue.STAGE_NAVIGATE);
        }
    }

    private void undoFeedback(boolean removed) {
        screen.game.audio.play(removed ? SoundCue.STAGE_REMOVE : SoundCue.UI_REJECT);
    }

    private void assign(SlotKey key) {
        int index = navigation.handIndex();
        Failure failure = session.assign(index, key);
        screen.game.audio.play(failure == Failure.NONE ? SoundCue.STAGE_SELECT : SoundCue.UI_REJECT);
        switch (failure) {
            case NONE -> navigation.clampHand(session.hand().size());
            case CAPACITY_REACHED, INSUFFICIENT_MANA, DEBT_LIMIT_EXCEEDED ->
                overlay.reject(session.hand().get(index));
            default -> {}
        }
    }

    private void exit() {
        overlay.onHide(() -> {
            screen.encounter.beginCombat();
            screen.setState(screen.playState);
        });
    }

    @Override
    public void update(float delta) {
        if (session.state() == StagingSession.State.OPEN) {
            var player = screen.playState.getPlayer();
            overlay.refresh(session, navigation, player.getCaster().getTraits().all(), subjects);
        }
        overlay.act(delta);
    }

    @Override
    public void render(SpriteBatch batch) {
        screen.playState.render(batch);
        overlay.draw();
    }

    public void dispose() { overlay.dispose(); }
    public boolean isTucked() { return navigation != null && navigation.tucked(); }
}
