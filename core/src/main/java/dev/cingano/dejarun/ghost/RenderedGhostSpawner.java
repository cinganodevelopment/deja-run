package dev.cingano.dejarun.ghost;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.ghost.GhostLook;
import dev.cingano.dejarun.api.ghost.GhostRenderer;
import dev.cingano.dejarun.api.ghost.GhostSpawner;
import dev.cingano.dejarun.api.ghost.Ghosts;
import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.World;
import java.util.ArrayList;
import java.util.List;

public final class RenderedGhostSpawner implements GhostSpawner {

    private final GhostRenderer renderer;

    public RenderedGhostSpawner(GhostRenderer renderer) {
        this.renderer = renderer;
    }

    @Override
    public Ghosts spawn(World world, List<Run> runs, Side runner, Player viewer, DyeColor flag) {
        var ghosts = new ArrayList<Ghost>();
        for (var index = 0; index < runs.size(); index++) {
            Run run = runs.get(index);
            var look = new GhostLook(viewer, runner, runs.size() - 1 - index, flag);
            ghosts.add(new Ghost(run, renderer.spawn(world, run.steps().getFirst().position(), look)));
        }
        return new GhostGroup(ghosts);
    }
}
