package dev.cingano.dejarun.api.ghost;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.World;
import java.util.List;

/**
 * Turns the runs of earlier rounds into ghosts for a new round.
 */
public interface GhostSpawner {

    /**
     * Spawns the ghosts of {@code runs}, oldest first, which the {@code runner} side ran, for {@code viewer},
     * the player who has to avoid them. {@code flag} is the color of the viewer's flag, the one the runner
     * was after.
     */
    Ghosts spawn(World world, List<Run> runs, Side runner, Player viewer, DyeColor flag);
}
