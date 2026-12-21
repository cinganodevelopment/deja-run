package dev.cingano.dejarun.api.platform;

/**
 * A Minecraft sound by its key, such as {@code entity.experience_orb.pickup}, with its volume and pitch.
 */
public record Sound(String key, float volume, float pitch) {
}
