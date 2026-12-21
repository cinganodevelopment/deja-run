package dev.cingano.dejarun.api.platform;

/**
 * A point in a world, with the direction someone standing there is looking.
 */
public record Position(double x, double y, double z, float yaw, float pitch) {

    /**
     * How far {@code other} is from this point, whatever the height.
     */
    public double horizontalDistance(Position other) {
        return Math.hypot(x - other.x, z - other.z);
    }
}
