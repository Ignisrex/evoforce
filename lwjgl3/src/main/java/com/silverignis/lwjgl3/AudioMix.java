package com.silverignis.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.silverignis.Main;
import com.silverignis.screens.GameScreen;

/** Launch the regular game with optional test music throughout battle and planning. */
public final class AudioMix extends Main {
    private MixMusic music;

    public AudioMix() {
        super(new DesktopRenderTools());
    }

    public static void main(String[] args) {
        if (StartupHelper.startNewJvmIfRequired()) return;
        new Lwjgl3Application(new AudioMix(), Lwjgl3Launcher.getDefaultConfiguration());
    }

    @Override public void create() {
        super.create();
        music = new MixMusic(true);
    }

    @Override public void render() {
        super.render();
        music.update(audioSettings, getScreen() instanceof GameScreen);
    }

    @Override public void dispose() {
        music.dispose();
        super.dispose();
    }
}
