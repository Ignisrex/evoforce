package com.silverignis.audio;

import com.silverignis.systems.combat.Combatant;

import java.util.Objects;

/** Source and target identify participants when applicable. They are not snapshots of combat state. */
public record CombatSoundRequest(
    SoundCue cue,
    long tick,
    Combatant source,
    Combatant target
) {

    public CombatSoundRequest {
        Objects.requireNonNull(cue, "Sound cue is required");
    }
}
