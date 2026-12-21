package dev.cingano.dejarun.api.ghost;

import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;

/**
 * How a ghost appears in the world, to its viewer and to everyone else.
 */
public interface GhostRenderer {

    /**
     * Creates the body of a ghost at {@code position}, the first position of its run.
     */
    GhostBody spawn(World world, Position position, GhostLook look);
}
