package com.silverignis.audio;

import java.util.List;
import java.util.Map;

import static com.silverignis.audio.AudioBus.*;
import static com.silverignis.audio.SoundCue.*;

public final class SoundBank {
    private SoundBank() {}

    private static final String MANA_CHIME = "audio/cues/mana_full.ogg";
    private static final float MINOR_THIRD_DOWN = 0.8408964f;

    // Bus, linear gain, minimum interval in milliseconds, sample variations.
    private static final Map<SoundCue, SoundDefinition> SOUNDS = Map.ofEntries(
        Map.entry(MANA_READY, new SoundDefinition(GAMEPLAY, 0.52f, MINOR_THIRD_DOWN, 300, List.of(MANA_CHIME))),
        Map.entry(MANA_FULL, sound(GAMEPLAY, 0.76f, 300, MANA_CHIME)),
        Map.entry(HEALTH_LOW, sound(GAMEPLAY, 0.59f, 500, "audio/cues/health_low.ogg")),
        Map.entry(HEALTH_CRITICAL, sound(GAMEPLAY, 0.76f, 500, "audio/cues/health_critical.ogg")),
        Map.entry(GUARD_RAISE, sound(COMBAT, 0.31f, 130, "audio/cues/guard_raise.ogg")),
        Map.entry(GUARD_BLOCK, sound(COMBAT, 0.48f, 115, "audio/cues/guard_block_1.ogg", "audio/cues/guard_block_2.ogg")),
        Map.entry(GUARD_PARRY, sound(COMBAT, 0.79f, 165, "audio/cues/guard_parry.ogg")),
        Map.entry(GUARD_BREAK, sound(GAMEPLAY, 0.74f, 240, "audio/cues/guard_break.ogg")),
        Map.entry(UI_NAVIGATE, sound(UI, 0.24f, 45, "audio/cues/ui_navigate_1.ogg", "audio/cues/ui_navigate_2.ogg")),
        Map.entry(UI_CONFIRM, sound(UI, 0.49f, 90, "audio/cues/ui_confirm.ogg")),
        Map.entry(UI_CANCEL, sound(UI, 0.39f, 85, "audio/cues/ui_cancel.ogg")),
        Map.entry(UI_REJECT, sound(UI, 0.44f, 150, "audio/cues/ui_reject.ogg")),
        Map.entry(STAGE_OPEN, sound(UI, 0.43f, 120, "audio/cues/stage_open.ogg")),
        Map.entry(STAGE_NAVIGATE, sound(UI, 0.22f, 45, "audio/cues/stage_navigate.ogg")),
        Map.entry(STAGE_TAP, sound(UI, 0.13f, 0, "audio/cues/stage_tap.ogg")),
        Map.entry(STAGE_SELECT, sound(UI, 0.55f, 55, "audio/cues/stage_select.ogg")),
        Map.entry(STAGE_REMOVE, sound(UI, 0.42f, 55, "audio/cues/stage_remove.ogg")),
        Map.entry(STAGE_CONFIRM, sound(UI, 0.63f, 160, "audio/cues/stage_confirm.ogg")),
        Map.entry(STAGE_PASS, sound(UI, 0.46f, 160, "audio/cues/stage_pass.ogg")),
        Map.entry(FIELD_VIEW, sound(UI, 0.32f, 90, "audio/cues/field_view.ogg")),
        Map.entry(FIELD_RETURN, sound(UI, 0.32f, 90, "audio/cues/field_return.ogg")),
        Map.entry(BURST_LOAD, sound(COMBAT, 0.38f, 60, "audio/cues/burst_load.ogg")),
        Map.entry(BURST_RELEASE, sound(COMBAT, 0.52f, 150, "audio/cues/burst_release.ogg")),
        Map.entry(REWARD_NAVIGATE, sound(UI, 0.25f, 45, "audio/cues/reward_navigate.ogg")),
        Map.entry(REWARD_CLAIM, sound(UI, 0.55f, 90, "audio/cues/reward_claim.ogg")),
        Map.entry(REWARD_REVEAL, sound(UI, 0.50f, 0,
            "audio/cues/reward_1.ogg", "audio/cues/reward_2.ogg",
            "audio/cues/reward_3.ogg", "audio/cues/reward_4.ogg")),
        Map.entry(VICTORY, sound(GAMEPLAY, 0.65f, 500, "audio/cues/victory.ogg")),
        Map.entry(DEFEAT, sound(GAMEPLAY, 0.63f, 500, "audio/cues/defeat.ogg"))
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

    private static SoundDefinition sound(AudioBus bus, float volume, int intervalMs, String... paths) {
        return new SoundDefinition(bus, volume, 1f, intervalMs, List.of(paths));
    }
}
