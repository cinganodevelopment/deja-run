package dev.cingano.dejarun.api.flag;

import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;

/**
 * Puts flags in their bases: the flags of a match, or those of an arena being prepared.
 */
public interface FlagPlacer {

    /**
     * Places a flag of {@code color} on {@code base}, the point where a base stands.
     */
    Flag place(World world, Position base, DyeColor color);

    /**
     * Places a flag of {@code color} on {@code base} that only {@code viewer} sees.
     */
    Flag preview(Player viewer, World world, Position base, DyeColor color);
}
