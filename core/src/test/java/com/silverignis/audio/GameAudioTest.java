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
    private boolean failPlayback;
    private final AudioSettings settings = new AudioSettings();
    private final List<Float> gains = new ArrayList<>();
    private final List<Float> pitches = new ArrayList<>();
    private final List<Long> stopped = new ArrayList<>();
    private final Sound sound = (Sound) Proxy.newProxyInstance(Sound.class.getClassLoader(),
        new Class<?>[]{Sound.class}, (proxy, method, args) -> switch (method.getName()) {
            case "play" -> {
                if (failPlayback) yield -1L;
                gains.add((Float) args[0]);
                pitches.add((Float) args[1]);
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

    @Test void crossingHandBoundarySharesTheNavigationClockAndBeepVoice() {
        audio.play(HAND_NAVIGATE);
        audio.play(STAGE_NAVIGATE);
        assertEquals(2, gains.size());
        now = 45_000_000L;
        audio.play(STAGE_NAVIGATE);
        audio.play(HAND_NAVIGATE);
        assertEquals(4, gains.size());
        assertEquals(List.of(1L), stopped);
    }

    @Test void handFocusShufflesCardFrictionAndHonorsCursorInterval() {
        List<String> slides = new ArrayList<>();
        var variants = SoundBank.get(CARD_SLIDE).paths();
        var player = new GameAudio(path -> {
            if (variants.contains(path)) slides.add(path);
            return sound;
        }, settings, () -> now);
        for (int i = 0; i < 9; i++) {
            player.play(HAND_NAVIGATE);
            player.play(HAND_NAVIGATE);
            now += 45_000_000;
        }
        assertEquals(9, slides.size());
        assertEquals(18, gains.size());
        for (int i = 1; i < slides.size(); i++) assertNotEquals(slides.get(i - 1), slides.get(i));
        assertTrue(slides.subList(0, 3).containsAll(variants));
    }

    @Test void failedPrimarySkipsLayersAndAllowsImmediateRetry() {
        List<String> requested = new ArrayList<>();
        var player = new GameAudio(path -> {
            requested.add(path);
            return sound;
        }, settings, () -> now);
        failPlayback = true;
        player.play(STAGE_NAVIGATE);
        assertEquals(1, requested.size());

        failPlayback = false;
        player.play(STAGE_NAVIGATE);
        assertEquals(3, requested.size());
        assertTrue(SoundBank.get(STAGE_TAP).paths().contains(requested.getLast()));
        assertTrue(stopped.isEmpty());
    }

    @Test void layerKeepsItsOwnCooldownWithoutBlockingThePrimary() {
        var tap = new SoundDefinition(AudioBus.UI, 0.1f, 1f, 500, 1, List.of("tap"));
        var player = new GameAudio(path -> sound, settings, () -> now,
            cue -> cue == STAGE_TAP ? tap : SoundBank.get(cue));
        player.play(STAGE_TAP);
        player.play(STAGE_NAVIGATE);
        assertEquals(List.of(tap.volume(), SoundBank.get(STAGE_NAVIGATE).volume()), gains);
        assertTrue(stopped.isEmpty());
    }

    @Test void rapidSkillNavigationLimitsBothLayersTogether() {
        audio.play(STAGE_NAVIGATE);
        audio.play(STAGE_NAVIGATE);
        assertEquals(List.of(SoundBank.get(STAGE_NAVIGATE).volume(),
            SoundBank.get(STAGE_TAP).volume()), gains);
    }

    @Test void scalesCombineWithMixAndOnlyAffectOnePlay() {
        var cue = SoundBank.get(MANA_READY);
        settings.setMasterVolume(0.5f);
        settings.setVolume(cue.bus(), 0.5f);
        audio.play(MANA_READY, 1.5f, 0.9f);
        now = cue.intervalMs() * 1_000_000L;
        audio.play(MANA_READY);
        assertEquals(List.of(cue.volume() * 0.25f * 1.5f, cue.volume() * 0.25f), gains);
        assertEquals(List.of(cue.pitch() * 0.9f, cue.pitch()), pitches);
    }

    @Test void finalVolumeAndPitchStayWithinPlaybackLimits() {
        audio.play(GUARD_BLOCK, 100f, 0.1f);
        audio.play(UI_CONFIRM, 100f, 10f);
        assertEquals(List.of(1f, 1f), gains);
        assertEquals(List.of(0.5f, 2f), pitches);
    }

    @Test void criticalHealthDucksScaledGainBeforeClamping() {
        audio.play(HEALTH_CRITICAL);
        audio.play(UI_CONFIRM, 1.5f / SoundBank.get(UI_CONFIRM).volume(), 1f);
        assertEquals(1.5f * 0.45f, gains.get(1), 0.0001f);
    }

    @Test void silentNavigationLeavesBothLayersReadyForScaledPlayback() {
        audio.play(STAGE_NAVIGATE, 0f, 1f);
        assertTrue(gains.isEmpty());
        audio.play(STAGE_NAVIGATE, 0.5f, 0.9f);
        audio.play(STAGE_NAVIGATE);
        var cursor = SoundBank.get(STAGE_NAVIGATE);
        var tap = SoundBank.get(STAGE_TAP);
        assertEquals(List.of(cursor.volume() * 0.5f, tap.volume() * 0.5f), gains);
        assertEquals(List.of(cursor.pitch() * 0.9f, tap.pitch() * 0.9f), pitches);
    }

    @Test void invalidScalesAreRejectedBeforeStoppingExistingVoices() {
        audio.play(GUARD_BLOCK);
        for (float invalid : new float[]{-1f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> audio.play(DEFEAT, invalid, 1f));
            assertThrows(IllegalArgumentException.class, () -> audio.play(DEFEAT, 1f, invalid));
        }
        assertThrows(IllegalArgumentException.class, () -> audio.play(DEFEAT, 1f, 0f));
        assertTrue(stopped.isEmpty());
        assertEquals(1, gains.size());
    }

    @Test void simultaneousDamageUsesIndependentCooldownsAndKeepsRapidComboRhythm() {
        audio.play(PLAYER_DAMAGED);
        audio.play(ENEMY_DAMAGED);
        audio.play(ENEMY_DAMAGED);
        assertEquals(2, gains.size());
        now = 45_000_000L;
        audio.play(ENEMY_DAMAGED);
        audio.play(PLAYER_DAMAGED);
        assertEquals(3, gains.size());
        now = 65_000_000L;
        audio.play(PLAYER_DAMAGED);
        assertEquals(4, gains.size());
        assertTrue(stopped.isEmpty());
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

    @Test void voiceLimitMustBePositive() {
        assertThrows(IllegalArgumentException.class,
            () -> new SoundDefinition(AudioBus.COMBAT, 1f, 1f, 0, 0, List.of("block")));
    }

    private GameAudio twoVoicePlayer() {
        var block = new SoundDefinition(AudioBus.COMBAT, 1f, 1f, 100, 2, List.of("block"));
        return new GameAudio(path -> sound, settings, () -> now,
            cue -> cue == GUARD_BLOCK ? block : SoundBank.get(cue));
    }

    @Test void cooldownUsesNewestVoiceAndOnlyAcceptedPlaysEvictTheOldest() {
        var player = twoVoicePlayer();
        player.play(GUARD_BLOCK);
        now = 100_000_000L;
        player.play(GUARD_BLOCK);
        now = 199_999_999L;
        player.play(GUARD_BLOCK);
        assertEquals(2, gains.size());
        assertTrue(stopped.isEmpty());

        now++;
        player.play(GUARD_BLOCK);
        assertEquals(3, gains.size());
        assertEquals(List.of(1L), stopped);
    }

    @Test void parryStopsEveryBlockVoiceAndClearsTheirCooldown() {
        var player = twoVoicePlayer();
        player.play(GUARD_BLOCK);
        now = 100_000_000L;
        player.play(GUARD_BLOCK);
        player.play(GUARD_PARRY);
        assertEquals(List.of(1L, 2L), stopped);

        player.play(GUARD_BLOCK);
        assertEquals(4, gains.size());
        assertEquals(List.of(1L, 2L), stopped);
    }

    @Test void blockBurstsAreLimitedAndParryClearsTheImpact() {
        audio.play(GUARD_BLOCK);
        now = SoundBank.get(GUARD_BLOCK).intervalMs() * 1_000_000L - 1;
        audio.play(GUARD_BLOCK);
        assertEquals(1, gains.size());
        now++;
        audio.play(GUARD_BLOCK);
        audio.play(GUARD_PARRY);
        assertEquals(SoundBank.get(GUARD_PARRY).volume(), gains.get(2));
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
