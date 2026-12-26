package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import java.util.OptionalDouble;

public record FakeWorld(String name, OptionalDouble floor) implements World {

    public static final double GROUND = 64;

    public FakeWorld(String name) {
        this(name, OptionalDouble.of(GROUND));
    }

    @Override
    public Position spawn() {
        return new Position(8, GROUND, 8, 0, 0);
    }

    @Override
    public OptionalDouble floorBelow(double x, double y, double z) {
        return floor;
    }
}
