package com.silverignis.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.Disposable;
import com.silverignis.audio.AudioBus;
import com.silverignis.audio.AudioSettings;

/** Desktop mix checks only. This stream lives outside the packaged asset library. */
final class MixMusic implements Disposable {
    private final Music stream;
    private float level = 0.25f;
    private boolean enabled;

    MixMusic(boolean enabled) {
        this.enabled = enabled;
        stream = Gdx.audio.newMusic(Gdx.files.local("../build/audio-preview/crystal-cave.wav"));
        stream.setLooping(true);
    }

    void update(AudioSettings settings, boolean inBattle) {
        if (Gdx.input.isKeyJustPressed(Keys.M)) enabled = !enabled;
        if (Gdx.input.isKeyJustPressed(Keys.LEFT_BRACKET)) level = Math.max(0f, level - 0.05f);
        if (Gdx.input.isKeyJustPressed(Keys.RIGHT_BRACKET)) level = Math.min(1f, level + 0.05f);
        stream.setVolume(level * settings.masterVolume() * settings.volume(AudioBus.MUSIC));
        if (enabled && inBattle) {
            if (!stream.isPlaying()) stream.play();
        } else if (stream.isPlaying()) {
            stream.pause();
        }
    }

    String status() {
        return enabled ? Math.round(level * 100) + "%" : "off";
    }

    @Override public void dispose() { stream.dispose(); }
}
