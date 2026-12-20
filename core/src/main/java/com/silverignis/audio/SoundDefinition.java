package com.silverignis.audio;

import java.util.List;
import java.util.Objects;

public record SoundDefinition (
    AudioBus bus,
    float volume,
    List<String> paths
) {

    public SoundDefinition {
        Objects.requireNonNull(bus, "Audio bus is required");

        if (!Float.isFinite(volume) || volume < 0f || volume > 1f) {
            throw new IllegalArgumentException("Volume must be between 0 and 1");
        }

        paths = List.copyOf(paths);

        if (paths.isEmpty() || paths.stream().anyMatch(String::isBlank)){
            throw new IllegalArgumentException("At least one valid sound path is required");
        }
    }
}
