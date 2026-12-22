package com.silverignis.ui.settings;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.silverignis.input.InputDevice;
import com.silverignis.input.InputFrame;
import com.silverignis.settings.SettingsSession;

import java.util.List;

import static com.silverignis.input.GameAction.*;
import static com.silverignis.ui.settings.SettingsStyle.*;

/** Mount on a 1600x900 stage. The host owns the stage, skin and return action. */
public final class SettingsView extends Group {
    private final SettingsStyle style;
    private final List<SettingsTab> tabs;
    private final SettingsSession session;
    private final Runnable close;
    private final SettingsNavigation navigation = new SettingsNavigation();
    private final Table content = new Table();
    private final ScrollPane scroll = new ScrollPane(content);
    private final int[] selection;
    private int tab;
    private boolean gamepad;
    private Dialog dialog;

    public SettingsView(SettingsStyle style, List<SettingsTab> tabs, SettingsSession session, Runnable close) {
        this.style = style;
        this.tabs = List.copyOf(tabs);
        this.session = session;
        this.close = close;
        selection = new int[tabs.size()];
        setSize(1600, 900);
        scroll.setBounds(140, 306, 1320, 388);
        scroll.setScrollingDisabled(true, false);
        scroll.setFlickScroll(false);
        scroll.setSmoothScrolling(false);
        addActor(scroll);
        for (int i = 0; i < tabs.size(); i++) {
            int index = i;
            addActor(button(90 + i * 260, 754, 254, () -> showTab(index)));
            var rows = tabs.get(i).rows();
            for (int j = 0; j < rows.size(); j++) {
                var row = rows.get(j);
                row.bind(session);
                int position = j;
                row.actor().addListener(new InputListener() {
                    @Override public boolean mouseMoved(InputEvent event, float x, float y) {
                        select(position, false);
                        return true;
                    }

                    @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                        select(position, false);
                        return false;
                    }
                });
            }
        }
        addActor(button(90, 65, 205, this::back));
        addActor(button(332, 65, 344, this::defaults));
        addActor(button(1170, 65, 340, this::apply));
        showTab(0);
    }

    private Actor button(int x, int y, int width, Runnable action) {
        Actor target = new Actor();
        target.setBounds(x, y, width, 64);
        target.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                action.run();
            }
        });
        return target;
    }

    @Override protected void setStage(Stage stage) {
        super.setStage(stage);
        if (stage != null) stage.setScrollFocus(scroll);
    }

    private List<SettingsTab.Row> rows() { return tabs.get(tab).rows(); }

    private void showTab(int index) {
        tab = Math.floorMod(index, tabs.size());
        content.clearChildren();
        content.top();
        for (var row : rows()) content.add(row.actor()).growX().height(ROW_HEIGHT).row();
        select(selection[tab], true);
    }

    private void select(int index, boolean reveal) {
        rows().get(selection[tab]).focus(false);
        selection[tab] = Math.floorMod(index, rows().size());
        var row = rows().get(selection[tab]);
        row.focus(true);
        if (reveal) {
            scroll.validate();
            scroll.scrollTo(0, row.actor().getY(), 0, ROW_HEIGHT);
            scroll.updateVisualScroll();
        }
    }

    private boolean apply() {
        if (session.apply()) return true;
        prompt("Window mode unavailable", new String[]{"OK"}, choice -> {});
        return false;
    }

    private void back() {
        if (!session.dirty()) close.run();
        else prompt("Unsaved changes", new String[]{"Save", "Discard", "Cancel"}, choice -> {
            if (choice == 0 && !apply()) return;
            if (choice == 1) session.discard();
            close.run();
        });
    }

    private void defaults() {
        prompt("Restore " + tabs.get(tab).title() + " defaults?", new String[]{"Restore", "Cancel"},
            choice -> rows().forEach(SettingsTab.Row::reset));
    }

    private void prompt(String title, String[] choices, java.util.function.IntConsumer action) {
        getStage().cancelTouchFocus();
        getStage().setScrollFocus(null);
        dialog = new Dialog(title, choices, action);
        addActor(dialog);
    }

    public void input(InputFrame frame, InputDevice device, float delta) {
        gamepad = device == InputDevice.GAMEPAD;
        boolean left = frame.pressed(MOVE_LEFT) || Gdx.input.isKeyJustPressed(Keys.LEFT);
        boolean right = frame.pressed(MOVE_RIGHT) || Gdx.input.isKeyJustPressed(Keys.RIGHT);
        boolean cancel = frame.pressed(SKILL_SELECT_CANCEL) || gamepad && frame.pressed(SKILL_B);
        if (dialog != null) {
            if (cancel) dialog.dismiss();
            else if (left) dialog.move(-1);
            else if (right) dialog.move(1);
            else if (frame.pressed(SKILL_SELECT_CONFIRM)) dialog.choose(dialog.selected);
            return;
        }
        if (cancel) back();
        else if (frame.pressed(gamepad ? SKILL_Y : EXECUTE_BURST)) defaults();
        else if (frame.pressed(SKILL_SELECT_CONFIRM)) apply();
        else if (frame.pressed(MOVE_UP) || Gdx.input.isKeyJustPressed(Keys.UP)) select(selection[tab] - 1, true);
        else if (frame.pressed(MOVE_DOWN) || Gdx.input.isKeyJustPressed(Keys.DOWN)) select(selection[tab] + 1, true);
        else if (frame.pressed(gamepad ? GUARD : MENU_OPEN)) showTab(tab - 1);
        else if (frame.pressed(LOAD_MODIFIER)) showTab(tab + 1);
        else {
            int steps = navigation.adjustment(left, right,
                frame.isHeld(MOVE_LEFT) || Gdx.input.isKeyPressed(Keys.LEFT),
                frame.isHeld(MOVE_RIGHT) || Gdx.input.isKeyPressed(Keys.RIGHT), delta);
            var row = rows().get(selection[tab]);
            if (steps != 0 && (left || right || row.repeats())) row.adjust(steps);
        }
    }

    @Override public void draw(Batch batch, float alpha) {
        style.box(batch, INK, 0, 0, 1600, 900);
        style.diamond(batch, GOLD, 105, 855, 11);
        style.text(batch, style.title, TEXT, "SETTINGS", 135, 856, 0);
        style.text(batch, style.small, MUTED, gamepad ? "[LB / RB] Tabs" : "[Q / E] Tabs", 1260, 785, 250);
        style.box(batch, EDGE, 90, 170, 1420, 586);
        style.box(batch, PANEL, 92, 172, 1416, 582);
        for (int i = 0; i < tabs.size(); i++) {
            int x = 90 + i * 260;
            style.box(batch, i == tab ? EDGE : LINE, x, 756, 254, 58);
            style.box(batch, i == tab ? PANEL : INK, x + 2, i == tab ? 752 : 756, 250, i == tab ? 60 : 56);
            style.text(batch, style.small, i == tab ? GOLD : MUTED, tabs.get(i).title(), x, 785, 254);
        }
        style.text(batch, style.small, GOLD, tabs.get(tab).section(), 152, 715, 0);
        style.box(batch, LINE, 290, 714, 1154, 2);
        style.box(batch, LINE, 152, 276, 1292, 2);
        style.diamond(batch, TEAL, 166, 224, 6);
        style.text(batch, style.body, MUTED, rows().get(selection[tab]).description(), 196, 224, 0);
        style.text(batch, style.small, TEXT, gamepad ? "[B] Back" : "[ESC] Back", 90, 97, 205);
        style.text(batch, style.small, TEXT, (gamepad ? "[Y]" : "[R]") + " Restore Defaults", 332, 97, 344);
        style.box(batch, session.dirty() ? TEAL : LINE, 1170, 65, 340, 64);
        style.text(batch, style.small, session.dirty() ? INK : MUTED,
            (gamepad ? "[A]" : "[ENTER]") + " Apply Changes", 1170, 97, 340);
        super.draw(batch, alpha);
    }

    private final class Dialog extends Group {
        private final String title;
        private final String[] choices;
        private final java.util.function.IntConsumer action;
        private int selected;

        Dialog(String title, String[] choices, java.util.function.IntConsumer action) {
            this.title = title;
            this.choices = choices;
            this.action = action;
            selected = choices.length - 1;
            setBounds(0, 0, 1600, 900);
            for (int i = 0; i < choices.length; i++) {
                int index = i;
                addActor(button(left(i), 362, 220, () -> choose(index)));
            }
        }

        int left(int i) { return 810 - 120 * choices.length + i * 240; }
        void move(int direction) { selected = Math.floorMod(selected + direction, choices.length); }

        void dismiss() {
            getStage().setScrollFocus(scroll);
            remove();
            dialog = null;
        }

        void choose(int index) {
            dismiss();
            if (index != choices.length - 1) action.accept(index);
        }

        @Override public void draw(Batch batch, float alpha) {
            style.box(batch, com.badlogic.gdx.graphics.Color.valueOf("030915cf"), 0, 0, 1600, 900);
            style.box(batch, EDGE, 390, 310, 820, 280);
            style.box(batch, PANEL, 392, 312, 816, 276);
            style.text(batch, style.body, TEXT, title, 390, 505, 820);
            for (int i = 0; i < choices.length; i++) {
                style.box(batch, i == selected ? GOLD : LINE, left(i), 362, 220, 64);
                style.text(batch, style.small, i == selected ? INK : TEXT, choices[i], left(i), 394, 220);
            }
            super.draw(batch, alpha);
        }
    }
}
