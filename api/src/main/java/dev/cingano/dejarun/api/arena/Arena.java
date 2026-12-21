package dev.cingano.dejarun.api.arena;

import dev.cingano.dejarun.api.platform.World;

/**
 * A corridor in {@code world} with a base at each end, where one match at a time is played.
 */
public record Arena(String name, World world, Base first, Base second) {
}
