package dev.cingano.dejarun.api.flag;

import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;

/**
 * How a flag appears in the world.
 */
public interface FlagRenderer {

    /**
     * Creates the body of a flag of {@code color}, standing on {@code base}.
     */
    FlagBody place(World world, Position base, DyeColor color);

    /**
     * Creates the body of a flag of {@code color}, standing on {@code base}, that only {@code viewer} sees,
     * as in the preview of an arena being prepared.
     */
    FlagBody preview(Player viewer, World world, Position base, DyeColor color);
}
