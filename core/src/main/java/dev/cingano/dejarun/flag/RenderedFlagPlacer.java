package dev.cingano.dejarun.flag;

import dev.cingano.dejarun.api.flag.Flag;
import dev.cingano.dejarun.api.flag.FlagPlacer;
import dev.cingano.dejarun.api.flag.FlagRenderer;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;

public final class RenderedFlagPlacer implements FlagPlacer {

    private final FlagRenderer renderer;

    public RenderedFlagPlacer(FlagRenderer renderer) {
        this.renderer = renderer;
    }

    @Override
    public Flag place(World world, Position base, DyeColor color) {
        return new RenderedFlag(renderer.place(world, base, color), color);
    }

    @Override
    public Flag preview(Player viewer, World world, Position base, DyeColor color) {
        return new RenderedFlag(renderer.preview(viewer, world, base, color), color);
    }
}
