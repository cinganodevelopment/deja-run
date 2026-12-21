package dev.cingano.dejarun.api.ghost;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;

/**
 * What decides how a ghost looks: the {@code viewer} who has to avoid it, the {@code runner} side whose run
 * it repeats, how many rounds ago that run was recorded ({@code age} 0 for the last round), and the color
 * of the {@code flag} it shows when its runner was carrying one.
 */
public record GhostLook(Player viewer, Side runner, int age, DyeColor flag) {
}
