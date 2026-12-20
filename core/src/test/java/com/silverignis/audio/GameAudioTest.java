package com.silverignis.audio;

import com.badlogic.gdx.audio.Sound;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static com.silverignis.audio.SoundCue.*;
import static org.junit.jupiter.api.Assertions.*;

class GameAudioTest {
    private long now;
    private final AudioSettings settings = new AudioSettings();
    private final List<Float> gains = new ArrayList<>();
    private final List<Long> stopped = new ArrayList<>();
    private final Sound sound = (Sound) Proxy.newProxyInstance(Sound.class.getClassLoader(),
        new Class<?>[]{Sound.class}, (proxy, method, args) -> switch (method.getName()) {
            case "play" -> {
                gains.add((Float) args[0]);
                yield (long) gains.size();
            }
            case "stop" -> {
                stopped.add((Long) args[0]);
                yield null;
            }
            default -> throw new AssertionError(method);
        });
    private final GameAudio audio = new GameAudio(path -> sound, settings, () -> now);

    @Test void rewardOffersShuffleWithoutRepeatingAcrossCycles() {
        List<String> heard = new ArrayList<>();
        var player = new GameAudio(path -> {
            heard.add(path);
            return sound;
        }, settings, () -> now);
        var recordings = SoundBank.get(REWARD_REVEAL).paths();
        for (int cycle = 0; cycle < 10; cycle++) {
            int start = heard.size();
            for (int i = 0; i < recordings.size(); i++) player.play(REWARD_REVEAL);
            assertEquals(recordings.size(), heard.size() - start);
            assertTrue(heard.subList(start, heard.size()).containsAll(recordings));
            if (start > 0) assertNotEquals(heard.get(start - 1), heard.get(start));
        }
    }

    @Test void rapidSkillNavigationLimitsBothLayersTogether() {
        audio.play(STAGE_NAVIGATE);
        audio.play(STAGE_NAVIGATE);
        assertEquals(List.of(SoundBank.get(STAGE_NAVIGATE).volume(),
            SoundBank.get(STAGE_TAP).volume()), gains);
    }

    @Test void everyCueHasSamples() {
        for (SoundCue cue : SoundCue.values()) assertFalse(SoundBank.get(cue).paths().isEmpty());
    }

    @Test void masterAndBusMultiplyAndZeroDoesNotStartAVoice() {
        settings.setMasterVolume(0.5f);
        settings.setVolume(AudioBus.UI, 0f);
        audio.play(UI_CONFIRM);
        settings.setVolume(AudioBus.UI, 0.4f);
        audio.play(UI_CONFIRM);
        assertEquals(List.of(0.2f * SoundBank.get(UI_CONFIRM).volume()), gains);
        assertThrows(IllegalArgumentException.class, () -> settings.setMasterVolume(Float.NaN));
    }

    @Test void blockBurstsAreLimitedAndParryClearsTheImpact() {
        audio.play(GUARD_BLOCK);
        now = SoundBank.get(GUARD_BLOCK).intervalMs() * 1_000_000L - 1;
        audio.play(GUARD_BLOCK);
        assertEquals(1, gains.size());
        now++;
        audio.play(GUARD_BLOCK);
        audio.play(GUARD_PARRY);
        assertEquals(3, gains.size());
        assertEquals(List.of(1L, 2L), stopped);
    }

    @Test void criticalHealthSoftensNewUiSoundsAndDefeatClearsVoices() {
        audio.play(HEALTH_CRITICAL);
        audio.play(UI_CONFIRM);
        assertEquals(0.45f * SoundBank.get(UI_CONFIRM).volume(), gains.get(1), 0.0001f);
        audio.play(DEFEAT);
        assertEquals(2, stopped.size());
    }
}
