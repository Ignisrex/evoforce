package com.silverignis.audio;

import java.util.List;
import java.util.Map;

import static com.silverignis.audio.AudioBus.GAMEPLAY;
import static com.silverignis.audio.SoundCue.MANA_FULL;
import static com.silverignis.audio.SoundCue.MANA_READY;

public final class SoundBank {

    private SoundBank() {

    }

    private static final Map<SoundCue, SoundDefinition> SOUNDS =
        Map.ofEntries(
            //Mana
            Map.entry(MANA_READY,
                sound(GAMEPLAY,0.8f, "audio/cues/mana_ready.ogg")),

            Map.entry(MANA_FULL,
                sound(GAMEPLAY,0.9f, "audio/cues/mana_full.ogg"))
        );

    public static SoundDefinition get(SoundCue cue) {
        SoundDefinition definition = SOUNDS.get(cue);
        if (definition == null) {
            throw new IllegalArgumentException("No sound registered for " + cue);
        }
        return definition;
    }

    public static Map<SoundCue, SoundDefinition> all() {
        return SOUNDS;
    }

    private static SoundDefinition sound(AudioBus bus, float volume, String...paths) {
        return new SoundDefinition(bus, volume, List.of(paths));
    }
}
