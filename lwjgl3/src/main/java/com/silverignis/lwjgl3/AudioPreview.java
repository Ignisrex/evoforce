package com.silverignis.lwjgl3;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import com.silverignis.audio.SoundBank;
import com.silverignis.audio.SoundCue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.silverignis.audio.SoundCue.*;

/** Developer-only entry point. No game session or installed source pack required. */
public final class AudioPreview extends ApplicationAdapter {
    private record Sample(String label, FileHandle file, float gain, SoundCue cue) {}
    private final List<Sample> bank = new ArrayList<>();
    private final List<Sample> pack = new ArrayList<>();
    private List<Sample> list = bank;
    private int index;
    private int bankIndex;
    private int packIndex;
    private Sound playing;
    private Sound tap;
    private SpriteBatch batch;
    private BitmapFont font;
    private float gain = 1f;
    private float pitch = 1f;
    private boolean repeat;
    private float delay;
    private SoundCue[] sequence;
    private int step;
    private String status = "Ready";

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Evoforce  /  Sound audition");
        config.setWindowedMode(900, 610);
        config.setResizable(false);
        config.setForegroundFPS(30);
        new Lwjgl3Application(new AudioPreview(), config);
    }

    @Override public void create() {
        batch = new SpriteBatch();
        font = new BitmapFont();
        for (SoundCue cue : SoundCue.values()) {
            var definition = SoundBank.get(cue);
            for (String path : definition.paths()) {
                bank.add(new Sample(cue + "   /   " + definition.bus(), Gdx.files.internal(path), definition.volume(), cue));
            }
        }
        collect(Gdx.files.local("../JRPG UI Sound Effects Pack [OGG]"));
        pack.sort(Comparator.comparing(s -> s.file().name()));
    }

    private void collect(FileHandle directory) {
        if (!directory.isDirectory()) return;
        for (FileHandle file : directory.list()) {
            if (file.name().startsWith(".") || file.name().equals("__MACOSX")) continue;
            if (file.isDirectory()) collect(file);
            else if (file.extension().equalsIgnoreCase("ogg")) {
                pack.add(new Sample(file.nameWithoutExtension(), file, 0.55f, null));
            }
        }
    }

    private void stop() {
        if (playing != null) playing.dispose();
        playing = null;
        if (tap != null) tap.dispose();
        tap = null;
        status = "Stopped";
    }

    private void play(Sample sample) {
        stop();
        try {
            playing = Gdx.audio.newSound(sample.file());
            float basePitch = sample.cue() == null ? 1f : SoundBank.get(sample.cue()).pitch();
            long id = playing.play(sample.gain() * gain, Math.clamp(basePitch * pitch, 0.5f, 2f), 0f);
            if (sample.cue() == STAGE_NAVIGATE) {
                var attack = SoundBank.get(STAGE_TAP);
                tap = Gdx.audio.newSound(Gdx.files.internal(attack.paths().getFirst()));
                tap.play(attack.volume() * gain, Math.clamp(attack.pitch() * pitch, 0.5f, 2f), 0f);
            }
            status = id == -1 ? "Playback unavailable" : sample.file().name();
            delay = 2.5f;
        } catch (RuntimeException ex) {
            status = "Cannot decode " + sample.file().name();
            Gdx.app.error("AudioPreview", status, ex);
        }
    }

    private void sequence(SoundCue... cues) {
        repeat = false;
        sequence = cues;
        step = 0;
        delay = 0;
    }

    private boolean key(int code) { return Gdx.input.isKeyJustPressed(code); }

    private void controls() {
        if (key(Keys.ESCAPE)) Gdx.app.exit();
        if (key(Keys.TAB) && !pack.isEmpty()) {
            if (list == bank) {
                bankIndex = index;
                index = packIndex;
                list = pack;
            } else {
                packIndex = index;
                index = bankIndex;
                list = bank;
            }
            sequence = null;
            play(list.get(index));
        }
        int move = key(Keys.UP) ? -1 : key(Keys.DOWN) ? 1 :
            key(Keys.PAGE_UP) ? -10 : key(Keys.PAGE_DOWN) ? 10 : 0;
        if (move != 0) index = Math.floorMod(index + move, list.size());
        if (key(Keys.LEFT)) gain = Math.max(0f, gain - 0.05f);
        if (key(Keys.RIGHT)) gain = Math.min(1f, gain + 0.05f);
        if (key(Keys.MINUS)) pitch = Math.max(0.5f, pitch - 0.05f);
        if (key(Keys.EQUALS)) pitch = Math.min(2f, pitch + 0.05f);
        if (key(Keys.R)) repeat = !repeat;
        if (move != 0 || key(Keys.SPACE) || key(Keys.LEFT) || key(Keys.RIGHT)
            || key(Keys.MINUS) || key(Keys.EQUALS) || key(Keys.R)) {
            sequence = null;
            play(list.get(index));
        }
        if (key(Keys.NUM_1)) sequence(MANA_READY, MANA_FULL);
        if (key(Keys.NUM_2)) sequence(STAGE_NAVIGATE, STAGE_NAVIGATE, STAGE_SELECT, STAGE_CONFIRM);
        if (key(Keys.NUM_3)) sequence(GUARD_RAISE, GUARD_BLOCK, GUARD_PARRY, GUARD_BREAK);
        if (key(Keys.NUM_4)) sequence(HEALTH_LOW, HEALTH_CRITICAL);
        if (key(Keys.S)) {
            repeat = false;
            sequence = null;
            stop();
        }
        delay -= Gdx.graphics.getDeltaTime();
        if (delay <= 0 && sequence != null) {
            SoundCue cue = sequence[step++];
            play(bank.stream().filter(s -> s.cue() == cue)
                .findFirst().orElseThrow());
            delay = cue == MANA_READY ? 2.5f : cue == HEALTH_LOW ? 1.5f : 0.6f;
            if (step == sequence.length) sequence = null;
        } else if (delay <= 0 && repeat) play(list.get(index));
    }

    private void line(String text, int y, boolean highlight) {
        if (highlight) font.setColor(0.35f, 0.93f, 1f, 1f);
        else font.setColor(0.78f, 0.83f, 0.91f, 1f);
        font.draw(batch, text, 30, y);
    }

    @Override public void render() {
        controls();
        ScreenUtils.clear(0.035f, 0.055f, 0.1f, 1f);
        batch.begin();
        line("EVOFORCE     /     " + (list == bank ? "CUE BANK" : "SOURCE PACK")
            + "     /     " + (index + 1) + " of " + list.size(), 578, true);
        int first = Math.clamp(index - 6, 0, Math.max(0, list.size() - 13));
        for (int i = first; i < Math.min(first + 13, list.size()); i++) {
            Sample s = list.get(i);
            line((i == index ? ">   " : "     ") + s.label()
                + (list == bank ? "     " + s.file().name() : ""), 532 - 25 * (i - first), i == index);
        }
        line("Last sample     " + status, 192, true);
        line("Gain " + Math.round(gain * 100) + "%     Pitch " + Math.round(pitch * 100)
            + "%     Repeat " + (repeat ? "on" : "off") + "     Selected base gain "
            + Math.round(list.get(index).gain() * 100) + "%", 165, false);
        line("Up/down or PgUp/PgDn   Browse      Space   Play      R   Repeat      S   Stop      Esc   Exit", 116, false);
        line("Left/right   Gain      -/=   Pitch      " + (pack.isEmpty() ? "Source pack unavailable" :
            "Tab   Compare bank and source pack"), 88, false);
        line("Sequences     1   Mana        2   Staging        3   Guard        4   Health", 48, true);
        batch.end();
    }

    @Override public void dispose() {
        stop();
        batch.dispose();
        font.dispose();
    }
}
