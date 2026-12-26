package dev.cingano.dejarun.api.arena;

import dev.cingano.dejarun.api.platform.World;

/**
 * A corridor in {@code world} with a base at each end, where one match at a time is played. {@code name} tells it
 * apart from the others, and players see it as {@code displayName}, with its colors.
 */
public record Arena(String name, String displayName, World world, Base first, Base second) {
}
