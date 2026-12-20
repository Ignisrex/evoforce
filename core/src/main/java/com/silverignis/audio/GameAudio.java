package com.silverignis.audio;

import com.badlogic.gdx.audio.Sound;
import com.silverignis.assets.GameAssets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.Function;
import java.util.function.LongSupplier;

public final class GameAudio implements AudioService {
    private record Voice(Sound sound, long id, long started) {}

    private final Function<String, Sound> lookup;
    private final AudioSettings settings;
    private final Random random = new Random();
    private final LongSupplier clock;
    private final List<String> rewardOrder = new ArrayList<>();
    private String lastReward;
    private final EnumMap<SoundCue, Voice> voices = new EnumMap<>(SoundCue.class);

    public GameAudio(GameAssets assets, AudioSettings settings) {
        this(assets::sound, settings, System::nanoTime);
    }

    GameAudio(Function<String, Sound> lookup, AudioSettings settings, LongSupplier clock) {
        this.lookup = Objects.requireNonNull(lookup);
        this.settings = Objects.requireNonNull(settings);
        this.clock = clock;
    }

    @Override
    public void play(SoundCue cue) {
        SoundDefinition definition = SoundBank.get(cue);
        float gain = settings.effectiveVolume(definition);
        // End battle voices even if the incoming screen's bus is muted.
        if (cue == SoundCue.VICTORY || cue == SoundCue.DEFEAT || cue == SoundCue.REWARD_REVEAL) {
            for (SoundCue active : SoundCue.values()) stop(active);
        }
        if (gain <= 0f) return;

        long now = clock.getAsLong();
        if (recent(cue, now, definition.intervalMs())) return;

        // Leave room for critical feedback during fast menu transitions and guard impacts.
        if (definition.bus() != AudioBus.GAMEPLAY &&
            (recent(SoundCue.HEALTH_CRITICAL, now, 450) || recent(SoundCue.GUARD_BREAK, now, 300))) {
            gain *= 0.45f;
        }
        if (cue == SoundCue.GUARD_PARRY || cue == SoundCue.GUARD_BREAK) {
            stop(SoundCue.GUARD_RAISE);
            stop(SoundCue.GUARD_BLOCK);
        }
        if (cue == SoundCue.HEALTH_CRITICAL) stop(SoundCue.HEALTH_LOW);
        if (cue == SoundCue.MANA_FULL) stop(SoundCue.MANA_READY);


        var paths = definition.paths();
        String path = cue == SoundCue.REWARD_REVEAL
            ? nextReward(paths) : paths.get(random.nextInt(paths.size()));
        Sound sound = lookup.apply(path);
        stop(cue);
        long id = sound.play(gain, definition.pitch(), 0f);
        if (id == -1) return;
        voices.put(cue, new Voice(sound, id, now));
        // The short attack follows the cursor's rate limit, even during rapid scrolling.
        if (cue == SoundCue.STAGE_NAVIGATE) play(SoundCue.STAGE_TAP);
    }

    private String nextReward(List<String> paths) {
        if (rewardOrder.isEmpty()) {
            rewardOrder.addAll(paths);
            Collections.shuffle(rewardOrder, random);
            int last = rewardOrder.size() - 1;
            if (last > 0 && rewardOrder.getLast().equals(lastReward)) {
                Collections.swap(rewardOrder, last, random.nextInt(last));
            }
        }
        lastReward = rewardOrder.removeLast();
        return lastReward;
    }

    private boolean recent(SoundCue cue, long now, int ms) {
        Voice voice = voices.get(cue);
        return voice != null && now - voice.started() < ms * 1_000_000L;
    }

    private void stop(SoundCue cue) {
        Voice voice = voices.remove(cue);
        if (voice != null) voice.sound().stop(voice.id());
    }
}
