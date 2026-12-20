package com.silverignis.audio;

import com.badlogic.gdx.audio.Sound;
import com.silverignis.assets.GameAssets;

import java.util.List;
import java.util.Objects;
import java.util.Random;

public final class GameAudio implements AudioService {

    private final GameAssets assets;
    private final AudioSettings settings;
    private final Random random = new Random();

    public GameAudio(GameAssets assets, AudioSettings settings) {
        this.assets = Objects.requireNonNull(assets);
        this.settings = Objects.requireNonNull(settings);
    }

    @Override
    public void play(SoundCue cue) {
        SoundDefinition definition = SoundBank.get(cue);

        float volume = settings.effectiveVolume(definition);

        if (volume <= 0f) {
            return;
        }

        String path = selectPath(definition);
        Sound sound = assets.sound(path);

        sound.play(volume);
    }

    private String selectPath(SoundDefinition definition) {
        List<String> paths = definition.paths();

        if (paths.size() == 1) {
            return paths.getFirst();
        }

        return paths.get(random.nextInt(paths.size()));
    }
}
