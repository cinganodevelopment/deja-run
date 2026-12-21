package dev.cingano.dejarun.api.platform;

/**
 * A burst of particles of one {@code type}, a Minecraft particle that needs no extra data, such as
 * {@code SMOKE}. The spreads say how far from the center the particles can appear on each axis, in blocks.
 */
public record Particles(String type, int count, double spreadX, double spreadY, double spreadZ, double speed) {
}
