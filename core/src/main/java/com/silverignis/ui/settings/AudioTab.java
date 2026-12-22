package com.silverignis.ui.settings;

import com.silverignis.audio.AudioBus;
import com.silverignis.audio.AudioService;
import com.silverignis.audio.AudioSettings;
import com.silverignis.audio.SoundCue;

import java.util.List;

public final class AudioTab {
    public static SettingsTab create(SettingsStyle style, AudioSettings audio, AudioService sound) {
        return new SettingsTab("Audio", SettingsStyle.Icon.SOUND, "VOLUME", List.of(
            new SettingsSlider(style, SettingsStyle.Icon.SOUND, "Master Volume", "Adjusts all game sounds together.",
                audio::masterVolume, audio::setMasterVolume, () -> sound.play(SoundCue.UI_NAVIGATE)),
            new SettingsSlider(style, SettingsStyle.Icon.PULSE, "Gameplay Volume", "Mana chimes, health warnings and guard breaks.",
                () -> audio.volume(AudioBus.GAMEPLAY), v -> audio.setVolume(AudioBus.GAMEPLAY, v),
                () -> sound.play(SoundCue.MANA_READY)),
            new SettingsSlider(style, SettingsStyle.Icon.SWORDS, "Combat Volume", "Attacks, blocks, parries and impacts.",
                () -> audio.volume(AudioBus.COMBAT), v -> audio.setVolume(AudioBus.COMBAT, v),
                () -> sound.play(SoundCue.GUARD_BLOCK)),
            new SettingsSlider(style, SettingsStyle.Icon.POINTER, "Interface Volume", "Menu navigation, selections and confirmations.",
                () -> audio.volume(AudioBus.UI), v -> audio.setVolume(AudioBus.UI, v),
                () -> sound.play(SoundCue.UI_NAVIGATE))
        ));
    }
}
