package dev.cingano.dejarun.stats;

import dev.cingano.dejarun.match.event.MatchEnded;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Future;

/**
 * The results of every player, kept outside the game. Reading never waits: the results of who is not online may
 * not be there, and those of the last matches can take a moment to appear.
 */
public interface Ledger {

    /**
     * Adds {@code match} to the results of its players.
     *
     * @return done once there is nothing left to save
     */
    Future<?> record(MatchEnded match);

    /**
     * The results of the online player whose account has the id {@code player}, empty before their first match.
     */
    Optional<Results> find(UUID player);

    /**
     * The players with the most wins, at most {@code size}.
     */
    List<Standing> top(int size);
}
