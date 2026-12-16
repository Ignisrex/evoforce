package com.silverignis.ui.staging;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.silverignis.input.InputDevice;
import com.silverignis.input.InputPrompts;
import com.silverignis.systems.staging.StagingSession;
import com.silverignis.ui.components.Bezel;
import com.silverignis.ui.components.RoundedRectShader;

import static com.silverignis.ui.theme.UiTheme.*;

/** A single control strip for staging, its dialogs and the field preview. */
public final class StagingFooter extends Group {
    private static final float WIDTH = StagingLayout.WIDTH, HEIGHT = StagingLayout.FOOTER_HEIGHT;
    private final RoundedRectShader shader;
    private final Label.LabelStyle font;
    private final InputPrompts prompts;
    private final Group row = new Group();
    private InputDevice device;
    private StagingNavigator.Zone zone;
    private StagingNavigator.Modal modal;
    private int slot, revision = -1;
    private boolean tucked;
    private int depth;

    public StagingFooter(RoundedRectShader shader, Label.LabelStyle font, InputPrompts prompts) {
        this.shader = shader;
        this.font = font;
        this.prompts = prompts;
        setSize(WIDTH, HEIGHT);
        Bezel background = new Bezel(shader).fill(GLOSS).border(OUTLINE_V, BORDER_THIN);
        background.setBounds(-0.1f, -0.1f, WIDTH + 0.2f, HEIGHT + 0.1f);
        addActor(background);
        addActor(row);
    }

    public void reset() { revision = -1; }

    public void refresh(StagingSession session, StagingNavigator nav) {
        if (device == prompts.device() && zone == nav.zone() && modal == nav.modal() && tucked == nav.tucked()
            && depth == nav.depth() && slot == nav.slotIndex() && revision == session.revision()) return;
        device = prompts.device();
        zone = nav.zone();
        modal = nav.modal();
        tucked = nav.tucked();
        slot = nav.slotIndex();
        depth = nav.depth();
        revision = session.revision();
        var stack = session.stack(nav.slot());
        String tail = stack.isEmpty() ? null : stack.getLast().getDisplayName();
        var hints = StagingControls.hints(prompts, zone, modal, tucked, session.hand().size(),
            session.canUndoLast(), new StagingControls.StackFocus(tail, depth == 0, depth >= stack.size() - 1));
        row.clearChildren();
        float width = 0f;
        for (var hint : hints) {
            Label key = new Label(hint.keys(), font);
            key.setColor(CYAN_HI);
            key.setAlignment(Align.center);
            float w = key.getPrefWidth() + 0.17f;
            Bezel cap = new Bezel(shader).fill(CARD).border(CYAN_45, BORDER_THIN).radius(0.05f);
            cap.setBounds(width, 0.065f, w, HEIGHT - 0.13f);
            row.addActor(cap);
            key.setBounds(width, 0, w, HEIGHT);
            row.addActor(key);
            Label action = new Label(hint.action(), font);
            action.setColor(TEXT);
            action.setBounds(width + w + 0.09f, 0, action.getPrefWidth(), HEIGHT);
            row.addActor(action);
            width = action.getRight() + 0.30f;
        }
        width -= 0.30f;
        float scale = Math.min(1f, (WIDTH - 0.4f) / width);
        row.setScale(scale);
        row.setPosition((WIDTH - width * scale) / 2f, HEIGHT * (1f - scale) / 2f);
    }
}
