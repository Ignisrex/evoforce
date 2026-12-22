package com.silverignis.audio;

import java.util.List;
import java.util.Map;

import static com.silverignis.audio.AudioBus.*;
import static com.silverignis.audio.SoundCue.*;

public final class SoundBank {
    private SoundBank() {}

    private static final String MANA_CHIME = "audio/cues/mana_full.ogg";
    private static final String CURSOR = "audio/cues/stage_navigate.ogg";
    private static final float MINOR_THIRD_DOWN = 0.8408964f;

    // Bus, linear gain, pitch, minimum interval in milliseconds, optional voice limit, sample variations.
    private static final Map<SoundCue, SoundDefinition> SOUNDS = Map.ofEntries(
        Map.entry(MANA_READY, sound(GAMEPLAY, 0.52f, MINOR_THIRD_DOWN, 300, MANA_CHIME)),
        Map.entry(MANA_FULL, sound(GAMEPLAY, 0.76f, 1f, 300, MANA_CHIME)),
        Map.entry(HEALTH_LOW, sound(GAMEPLAY, 0.59f, 1f, 500, "audio/cues/health_low.ogg")),
        Map.entry(HEALTH_CRITICAL, sound(GAMEPLAY, 0.76f, 1f, 500, "audio/cues/health_critical.ogg")),
        Map.entry(PLAYER_DAMAGED, sound(COMBAT, 0.25f, 1f, 65, 2,
            "audio/combat/damage/player_soft_kick_01v4.wav", "audio/combat/damage/player_soft_kick_01v5.wav",
            "audio/combat/damage/player_soft_kick_01v6.wav")),
        Map.entry(ENEMY_DAMAGED, sound(COMBAT, 0.20f, 2f, 45, 2,
            "audio/combat/damage/pew_punch_01.wav", "audio/combat/damage/pew_punch_02.wav",
            "audio/combat/damage/pew_punch_03.wav", "audio/combat/damage/pew_punch_04.wav")),
        Map.entry(PLAYER_DOT, sound(COMBAT, 0.16f, 1f, 140, "audio/combat/player_tick.wav")),
        Map.entry(ENEMY_DOT, sound(COMBAT, 0.12f, 1f, 140, "audio/combat/enemy_tick.wav")),
        Map.entry(ENEMY_DEATH, sound(COMBAT, 0.32f, 1f, 150, 2, "audio/combat/enemy_death.wav")),
        Map.entry(STRIKE_WARNING, sound(GAMEPLAY, 0.29f, 1f, 120, "audio/combat/strike_warning.wav")),
        Map.entry(COMBAT_RESUME, sound(COMBAT, 0.23f, 1f, 150, "audio/combat/resume.wav")),
        Map.entry(GUARD_RAISE, sound(COMBAT, 0.30f, 1f, 130, "audio/combat/guard/raise.wav")),
        Map.entry(GUARD_BLOCK, sound(COMBAT, 0.50f, 1f, 115,
            "audio/combat/guard/block_01.wav", "audio/combat/guard/block_02.wav",
            "audio/combat/guard/block_03.wav")),
        Map.entry(GUARD_PARRY, sound(COMBAT, 0.28f, 0.96f, 165, "audio/combat/guard/parry.wav")),
        Map.entry(GUARD_BREAK, sound(GAMEPLAY, 0.60f, 1f, 240, "audio/combat/guard/break.wav")),
        Map.entry(UI_NAVIGATE, sound(UI, 0.192f, 1f, 45, "audio/cues/ui_navigate_1.ogg", "audio/cues/ui_navigate_2.ogg")),
        Map.entry(UI_CONFIRM, sound(UI, 0.392f, 1f, 90, "audio/cues/ui_confirm.ogg")),
        Map.entry(UI_CANCEL, sound(UI, 0.312f, 1f, 85, "audio/cues/ui_cancel.ogg")),
        Map.entry(UI_REJECT, sound(UI, 0.44f, 1f, 150, "audio/cues/ui_reject.ogg")),
        Map.entry(STAGE_OPEN, sound(UI, 0.43f, 1f, 120, "audio/cues/stage_open.ogg")),
        Map.entry(STAGE_NAVIGATE, sound(UI, 0.176f, 1f, 45, CURSOR)),
        Map.entry(HAND_NAVIGATE, sound(UI, 0.14f, 1f, 45, CURSOR)),
        Map.entry(CARD_SLIDE, sound(UI, 0.14f, 1f, 0, 2,
            "audio/cues/card_1.wav", "audio/cues/card_2.wav", "audio/cues/card_3.wav")),
        Map.entry(STAGE_TAP, sound(UI, 0.104f, 1f, 0, "audio/cues/stage_tap.ogg")),
        Map.entry(STAGE_SELECT, sound(UI, 0.44f, 1f, 55, "audio/cues/stage_select.ogg")),
        Map.entry(STAGE_REMOVE, sound(UI, 0.42f, 1f, 55, "audio/cues/stage_remove.ogg")),
        Map.entry(STAGE_CONFIRM, sound(UI, 0.504f, 1f, 160, "audio/cues/stage_confirm.ogg")),
        Map.entry(STAGE_PASS, sound(UI, 0.368f, 1f, 160, "audio/cues/stage_pass.ogg")),
        Map.entry(FIELD_VIEW, sound(UI, 0.32f, 1f, 90, "audio/cues/field_view.ogg")),
        Map.entry(FIELD_RETURN, sound(UI, 0.32f, 1f, 90, "audio/cues/field_return.ogg")),
        Map.entry(BURST_LOAD, sound(COMBAT, 0.38f, 1f, 60, "audio/cues/burst_load.ogg")),
        Map.entry(BURST_RELEASE, sound(COMBAT, 0.52f, 1f, 150, "audio/cues/burst_release.ogg")),
        Map.entry(REWARD_NAVIGATE, sound(UI, 0.2f, 1f, 45, "audio/cues/reward_navigate.ogg")),
        Map.entry(REWARD_CLAIM, sound(UI, 0.44f, 1f, 90, "audio/cues/reward_claim.ogg")),
        Map.entry(REWARD_REVEAL, sound(UI, 0.50f, 1f, 0,
            "audio/cues/reward_1.ogg", "audio/cues/reward_2.ogg",
            "audio/cues/reward_3.ogg", "audio/cues/reward_4.ogg")),
        Map.entry(VICTORY, sound(GAMEPLAY, 0.65f, 1f, 500, "audio/cues/victory.ogg")),
        Map.entry(DEFEAT, sound(GAMEPLAY, 0.63f, 1f, 500, "audio/cues/defeat.ogg"))
    );

    private static final Map<SoundCue, List<SoundCue>> LAYERS = Map.of(
        STAGE_NAVIGATE, List.of(STAGE_TAP),
        HAND_NAVIGATE, List.of(CARD_SLIDE)
    );

    /** Changing focus zones changes the texture, but the cursor still has one voice and one clock. */
    static SoundCue voiceGroup(SoundCue cue) {
        return cue == HAND_NAVIGATE ? STAGE_NAVIGATE : cue;
    }

    public static List<SoundCue> layers(SoundCue cue) {
        return LAYERS.getOrDefault(cue, List.of());
    }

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

    private static SoundDefinition sound(AudioBus bus, float volume, float pitch, int intervalMs, String... paths) {
        return sound(bus, volume, pitch, intervalMs, 1, paths);
    }

    private static SoundDefinition sound(AudioBus bus, float volume, float pitch, int intervalMs, int maxVoices, String... paths) {
        return new SoundDefinition(bus, volume, pitch, intervalMs, maxVoices, List.of(paths));
    }
}
