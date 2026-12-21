package dev.cingano.dejarun.api.arena;

import dev.cingano.dejarun.api.platform.Position;

/**
 * One end of the corridor: {@code spawn} is where its runner starts and where its flag stands, and the
 * base covers every point within {@code radius} blocks of it, whatever the height.
 */
public record Base(Position spawn, double radius) {

    /**
     * Whether {@code position} is inside the base.
     */
    public boolean contains(Position position) {
        double dx = position.x() - spawn.x();
        double dz = position.z() - spawn.z();
        return dx * dx + dz * dz <= radius * radius;
    }
}
