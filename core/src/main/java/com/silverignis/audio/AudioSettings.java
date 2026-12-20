package com.silverignis.audio;

import com.badlogic.gdx.Preferences;

import java.util.EnumMap;

public final class AudioSettings {

    public static final String PREFERENCES = "evoforce-audio";

    private float masterVolume = 1f;

    private final EnumMap<AudioBus, Float> busVolumes =
        new EnumMap<>(AudioBus.class);

    public AudioSettings() {
        for (AudioBus bus : AudioBus.values()) {
            busVolumes.put(bus, 1f);
        }
    }

    public void load(Preferences preferences) {
        setMasterVolume(preferences.getFloat("master", 1f));
        for (AudioBus bus : AudioBus.values()) {
            setVolume(bus, preferences.getFloat(bus.name(), 1f));
        }
    }

    public void save(Preferences preferences) {
        preferences.putFloat("master", masterVolume);
        busVolumes.forEach((bus, gain) -> preferences.putFloat(bus.name(), gain));
        preferences.flush();
    }

    public float masterVolume() {
        return masterVolume;
    }

    public void setMasterVolume(float volume) {
        masterVolume = validateVolume(volume);
    }

    public float volume(AudioBus bus) {
        return busVolumes.get(bus);
    }

    public void setVolume(AudioBus bus, float volume) {
        busVolumes.put(bus, validateVolume(volume));
    }

    public float effectiveVolume(SoundDefinition definition) {
        return masterVolume * volume(definition.bus()) * definition.volume();
    }

    private static float validateVolume(float volume) {
        if (!Float.isFinite(volume) || volume < 0f || volume > 1f) {
            throw new IllegalArgumentException("Volume must be between 0 and 1");
        }

        return volume;
    }
}
