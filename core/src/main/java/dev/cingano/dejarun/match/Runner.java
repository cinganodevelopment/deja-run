package dev.cingano.dejarun.match;

import dev.cingano.dejarun.api.arena.Base;
import dev.cingano.dejarun.api.flag.Flag;
import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.SavedState;
import dev.cingano.dejarun.api.platform.World;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A player in a match, with their base and flag, the flag they have to take, their runs and their points.
 */
final class Runner {

    private final Player player;
    private final World world;
    private final Base base;
    private final Flag flag;
    private final Flag target;
    private final SavedState saved;
    private final List<Run> runs = new ArrayList<>();
    private int points;

    private Runner(Player player, World world, Base base, Flag flag, Flag target, SavedState saved) {
        this.player = player;
        this.world = world;
        this.base = base;
        this.flag = flag;
        this.target = target;
        this.saved = saved;
    }

    static Runner enter(Player player, World world, Base base, Flag flag, Flag target) {
        return new Runner(player, world, base, flag, target, player.prepareForMatch());
    }

    Player player() {
        return player;
    }

    World world() {
        return world;
    }

    Base base() {
        return base;
    }

    Flag flag() {
        return flag;
    }

    Flag target() {
        return target;
    }

    /**
     * The runs of every round so far, oldest first: the ghosts the opponent has to avoid.
     */
    List<Run> runs() {
        return Collections.unmodifiableList(runs);
    }

    int points() {
        return points;
    }

    void addRun(Run run) {
        runs.add(run);
    }

    void scorePoint() {
        points++;
    }

    void sendHome() {
        player.teleport(world, base.spawn());
    }

    /**
     * Puts the runner back on the spawn of their base if they moved away from it, leaving them free to look
     * around and jump.
     */
    void holdAtHome() {
        Position position = player.position();
        Position spawn = base.spawn();
        if (position.x() != spawn.x() || position.z() != spawn.z()) {
            player.teleport(world, new Position(spawn.x(), spawn.y(), spawn.z(), position.yaw(), position.pitch()));
        }
    }

    void leave() {
        saved.restore();
    }
}
