package com.silverignis.settings;

import com.silverignis.audio.AudioBus;
import com.silverignis.audio.AudioSettings;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SettingsSessionTest {
    @Test void discardRestoresExactValuesFromLatestApply() {
        var audio = new AudioSettings();
        var saves = new AtomicInteger();
        var session = new SettingsSession(() -> {
            saves.incrementAndGet();
            return true;
        });
        session.track(audio::masterVolume, audio::setMasterVolume);
        session.track(() -> audio.volume(AudioBus.UI), v -> audio.setVolume(AudioBus.UI, v));
        session.apply();
        assertEquals(0, saves.get());
        audio.setMasterVolume(0.37f);
        audio.setVolume(AudioBus.UI, 0f);
        assertTrue(session.dirty());
        session.apply();
        assertFalse(session.dirty());
        audio.setMasterVolume(1f);
        audio.setVolume(AudioBus.UI, 1f);
        session.discard();
        assertEquals(0.37f, audio.masterVolume());
        assertEquals(0f, audio.volume(AudioBus.UI));
        assertFalse(session.dirty());
        assertEquals(1, saves.get());
    }

    @Test void failedApplyPreservesEditsAndRollbackPoint() {
        var audio = new AudioSettings();
        var session = new SettingsSession(() -> false);
        session.track(audio::masterVolume, audio::setMasterVolume);
        audio.setMasterVolume(0.5f);
        assertFalse(session.apply());
        assertTrue(session.dirty());
        session.discard();
        assertEquals(1f, audio.masterVolume());
    }

    @Test void undoingAnEditClearsDirtyWithoutSaving() {
        var audio = new AudioSettings();
        var session = new SettingsSession(() -> fail("Unexpected save"));
        session.track(audio::masterVolume, audio::setMasterVolume);
        audio.setMasterVolume(0f);
        audio.setMasterVolume(1f);
        assertFalse(session.dirty());
    }
}
