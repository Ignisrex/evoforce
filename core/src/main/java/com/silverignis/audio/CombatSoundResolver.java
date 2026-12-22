package com.silverignis.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.silverignis.audio.SoundCue.HEALTH_CRITICAL;
import static com.silverignis.audio.SoundCue.MANA_FULL;

final class CombatSoundResolver {

    private final List<CombatSoundRequest> pending = new ArrayList<>();

    void enqueue(CombatSoundRequest request) {
        pending.add(request);
    }

    void resolve(Consumer<CombatSoundRequest> submit) {
        if (pending.isEmpty()) return;

        boolean deathPresented = false;
        boolean strikePresented = false;
        for (CombatSoundRequest request : pending) {
            switch (request.cue()) {
                case ENEMY_DEATH -> {
                    if (deathPresented) continue;
                    deathPresented = true;
                }
                case STRIKE_WARNING -> {
                    if (strikePresented) continue;
                    strikePresented = true;
                }
                default -> { }
            }
            if (shouldSuppress(request)) continue;

            submit.accept(request);
        }

        pending.clear();
    }

    private boolean shouldSuppress(CombatSoundRequest request) {
        return switch (request.cue()) {
            case MANA_READY -> supersededBy(request, MANA_FULL);
            case HEALTH_LOW -> supersededBy(request, HEALTH_CRITICAL);
            default -> false;
        };
    }

    private boolean supersededBy(CombatSoundRequest request, SoundCue replacement) {
        for (CombatSoundRequest other : pending) {
            if (other.cue() != replacement) continue;
            if (other.target() != request.target()) continue;
            if (other.tick() < request.tick()) continue;

            return true;
        }

        return false;
    }

    void clear() {
        pending.clear();
    }
}
