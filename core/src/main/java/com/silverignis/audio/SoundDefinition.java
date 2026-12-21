package com.silverignis.audio;

import java.util.List;
import java.util.Objects;

public record SoundDefinition(
    AudioBus bus,
    float volume,
    float pitch,
    int intervalMs,
    int maxVoices,
    List<String> paths
) {

    public SoundDefinition {
        if (maxVoices < 1) {
            throw new IllegalArgumentException("A sound must allow at least one voice");
        }

        Objects.requireNonNull(bus, "Audio bus is required");

        if (!Float.isFinite(volume) || volume < 0f || volume > 1f) {
            throw new IllegalArgumentException("Volume must be between 0 and 1");
        }

        if (!Float.isFinite(pitch) || pitch < 0.5f || pitch > 2f) {
            throw new IllegalArgumentException("Pitch must be between 0.5 and 2");
        }
        if (intervalMs < 0) throw new IllegalArgumentException("Negative cue interval");
        paths = List.copyOf(paths);

        if (paths.isEmpty() || paths.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("At least one valid sound path is required");
        }
    }
}
