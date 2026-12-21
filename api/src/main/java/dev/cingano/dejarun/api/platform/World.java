package dev.cingano.dejarun.api.platform;

import java.util.OptionalDouble;

/**
 * A world of the server. The game hands it to whoever spawns things there, and asks it only where the
 * ground is.
 */
public interface World {

    /**
     * The name of the world, as the server knows it.
     */
    String name();

    /**
     * The height of the top of the first solid block at or below the given point, where someone standing
     * there has their feet, or empty if there is only air down to the bottom of the world.
     */
    OptionalDouble floorBelow(double x, double y, double z);
}
