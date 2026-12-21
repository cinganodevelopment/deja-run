package dev.cingano.dejarun;

import dev.cingano.dejarun.api.platform.Player;
import java.util.List;
import java.util.Optional;

/**
 * The players online on the server.
 */
public interface Players {

    /**
     * The online player with exactly this name, ignoring case.
     */
    Optional<Player> player(String name);

    /**
     * The names of the players online.
     */
    List<String> playerNames();
}
