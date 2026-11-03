package com.rendra.nexocustomoresx.managers;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;

import java.util.Locale;

/** Resolves legacy config sound names through the current Paper sound registry. */
public final class SoundResolver {
    private SoundResolver() {}

    public static Sound resolve(String configuredName, Sound fallback) {
        if (configuredName == null || configuredName.isBlank()) return fallback;
        String keyText = configuredName.trim().toLowerCase(Locale.ROOT);
        NamespacedKey key = NamespacedKey.fromString(keyText);
        if (key == null) key = NamespacedKey.minecraft(keyText);
        Sound sound = Registry.SOUNDS.get(key);
        return sound == null ? fallback : sound;
    }
}
