package com.silverignis.audio;

import com.badlogic.gdx.audio.Sound;
import com.silverignis.assets.GameAssets;

import java.util.*;
import java.util.function.Function;
import java.util.function.LongSupplier;

public final class GameAudio implements AudioService {
    private record Voice(Sound sound, long id, long started) {}

    private final Function<String, Sound> lookup;
    private final Function<SoundCue, SoundDefinition> definitions;
    private final AudioSettings settings;
    private final Random random = new Random();
    private final LongSupplier clock;
    private final List<String> rewardOrder = new ArrayList<>();
    private String lastReward;
    private final EnumMap<SoundCue, ArrayDeque<Voice>> voices = new EnumMap<>(SoundCue.class);

    public GameAudio(GameAssets assets, AudioSettings settings) {
        this(assets::sound, settings, System::nanoTime);
    }

    GameAudio(Function<String, Sound> lookup, AudioSettings settings, LongSupplier clock) {
        this(lookup, settings, clock, SoundBank::get);
    }

    GameAudio(Function<String, Sound> lookup, AudioSettings settings, LongSupplier clock,
              Function<SoundCue, SoundDefinition> definitions) {
        this.definitions = Objects.requireNonNull(definitions);
        this.lookup = Objects.requireNonNull(lookup);
        this.settings = Objects.requireNonNull(settings);
        this.clock = clock;
    }

    @Override
    public void play(SoundCue cue, float volumeScale, float pitchScale) {
        if (!playVoice(cue, volumeScale, pitchScale)) return;

        for (SoundCue layer : SoundBank.layers(cue)) {
            playVoice(layer, volumeScale, pitchScale);
        }
    }

    private boolean playVoice(SoundCue cue, float volumeScale, float pitchScale) {
        if (!Float.isFinite(volumeScale) || volumeScale < 0f)
            throw new IllegalArgumentException("Invalid volume scale");

        if (!Float.isFinite(pitchScale) || pitchScale <= 0f)
            throw new IllegalArgumentException("Invalid pitch scale");

        SoundDefinition definition = definitions.apply(cue);
        float gain = settings.effectiveVolume(definition) * volumeScale;
        float pitch = Math.clamp(definition.pitch() * pitchScale, 0.5f, 2f);

        // End battle voices even if the incoming screen's bus is muted.
        if (cue == SoundCue.VICTORY || cue == SoundCue.DEFEAT || cue == SoundCue.REWARD_REVEAL) {
            for (SoundCue active : SoundCue.values()) stop(active);
        }
        if (gain <= 0f) return false;

        long now = clock.getAsLong();
        if (recent(cue, now, definition.intervalMs())) return false;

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

        ArrayDeque<Voice> queue = voices.computeIfAbsent(
            cue,
            key -> new ArrayDeque<>()
        );

        while (queue.size() >= definition.maxVoices()) {
            Voice oldest = queue.removeFirst();
            oldest.sound().stop(oldest.id());
        }

        long id = sound.play(Math.min(gain, 1f), pitch, 0f);

        if (id == -1) return false;

        queue.addLast(new Voice(sound, id, now));
        return true;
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
        ArrayDeque<Voice> queue = voices.get(cue);
        if (queue == null || queue.isEmpty()) return false;

        Voice latest = queue.getLast();
        return now - latest.started() < ms * 1_000_000L;
    }

    private void stop(SoundCue cue) {
        ArrayDeque<Voice> queue = voices.get(cue);

        if (queue == null) return;

        for (Voice voice : queue) {
            voice.sound().stop(voice.id());
        }

        queue.clear();
    }
}
