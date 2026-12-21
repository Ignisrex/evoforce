package com.silverignis.audio;

public interface AudioService {

    default void play(SoundCue cue) {
        play(cue, 1f, 1f);
    }

    void play(SoundCue cue, float volumeScale, float pitchScale);
}
