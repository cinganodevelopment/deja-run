package dev.cingano.dejarun.lobby;

import dev.cingano.dejarun.DataFiles;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.config.LobbyConfig;
import java.util.Optional;
import java.util.function.Function;

/**
 * The point of the lobby where players arrive, kept in its own file. Until an administrator sets it, players
 * arrive at the spawn of the world.
 */
public final class LobbySpawn {

    private final DataFiles files;
    private final Function<String, Optional<World>> worlds;
    private Optional<LobbyConfig> lobby;

    private LobbySpawn(DataFiles files, Function<String, Optional<World>> worlds, Optional<LobbyConfig> lobby) {
        this.files = files;
        this.worlds = worlds;
        this.lobby = lobby;
    }

    public static LobbySpawn load(DataFiles files, Function<String, Optional<World>> worlds) {
        return new LobbySpawn(files, worlds, LobbyConfig.from(files.load(LobbyConfig.FILE)));
    }

    /**
     * Makes players arrive where {@code admin} is standing, looking the same way.
     */
    void set(Player admin) {
        var moved = new LobbyConfig(admin.world().name(), admin.position());
        files.save(LobbyConfig.FILE, moved.values());
        lobby = Optional.of(moved);
    }

    void receive(Player player) {
        Optional<World> world = lobby.flatMap(config -> worlds.apply(config.world()));
        if (world.isPresent()) {
            player.teleport(world.get(), lobby.orElseThrow().spawn());
        } else {
            player.teleport(player.world(), player.world().spawn());
        }
    }
}
