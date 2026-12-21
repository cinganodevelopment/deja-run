package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.api.flag.FlagBody;
import dev.cingano.dejarun.api.flag.FlagRenderer;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class FakeFlagRenderer implements FlagRenderer {

    public final List<Position> previews = new ArrayList<>();
    private final Function<DyeColor, FlagBody> bodies;

    public FakeFlagRenderer(Function<DyeColor, FlagBody> bodies) {
        this.bodies = bodies;
    }

    @Override
    public FlagBody place(World world, Position base, DyeColor color) {
        return bodies.apply(color);
    }

    @Override
    public FlagBody preview(Player viewer, World world, Position base, DyeColor color) {
        previews.add(base);
        return bodies.apply(color);
    }
}
