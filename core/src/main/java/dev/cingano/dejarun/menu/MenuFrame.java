package dev.cingano.dejarun.menu;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import java.util.Optional;

/**
 * The upright plane a menu stands on, across the way its viewer was looking when they opened it, with its
 * middle at {@code x}, {@code y}, {@code z}. {@code forwardX} and {@code forwardZ} say which way the viewer was
 * looking, as a horizontal direction of length 1. A point of the plane is told by how far it is to the right
 * of the middle, as the viewer sees it, and how far up.
 */
record MenuFrame(World world, double x, double y, double z, double forwardX, double forwardZ) {

    /**
     * The plane {@code distance} blocks in front of the eyes of {@code viewer}, at their height, whichever way
     * they look up or down.
     */
    static MenuFrame before(Player viewer, double distance) {
        Position eyes = viewer.eyes();
        double yaw = Math.toRadians(eyes.yaw());
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        return new MenuFrame(
                viewer.world(),
                eyes.x() + forwardX * distance,
                eyes.y(),
                eyes.z() + forwardZ * distance,
                forwardX,
                forwardZ);
    }

    Position at(Point point) {
        return new Position(x - forwardZ * point.right(), y + point.up(), z + forwardX * point.right(), 0, 0);
    }

    /**
     * Where the line of sight from {@code eyes} meets the plane, or empty if it never does because the eyes
     * look away from it.
     */
    Optional<Point> pointed(Position eyes) {
        double yaw = Math.toRadians(eyes.yaw());
        double pitch = Math.toRadians(eyes.pitch());
        double lookX = -Math.sin(yaw) * Math.cos(pitch);
        double lookY = -Math.sin(pitch);
        double lookZ = Math.cos(yaw) * Math.cos(pitch);
        double towards = lookX * forwardX + lookZ * forwardZ;
        double ahead = (x - eyes.x()) * forwardX + (z - eyes.z()) * forwardZ;
        if (towards <= 0 || ahead < 0) {
            return Optional.empty();
        }
        double reach = ahead / towards;
        double offsetX = eyes.x() + lookX * reach - x;
        double offsetZ = eyes.z() + lookZ * reach - z;
        return Optional.of(new Point(offsetZ * forwardX - offsetX * forwardZ, eyes.y() + lookY * reach - y));
    }

    /**
     * A point of the plane, {@code right} blocks to the right of its middle, as the viewer sees it, and
     * {@code up} blocks above it. Negative values go left and down.
     */
    record Point(double right, double up) {
    }
}
