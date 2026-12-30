package dev.cingano.dejarun.instance;

import dev.cingano.dejarun.match.event.MatchEnded;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The server the game runs on, as one of the instances that a manager outside the game opens, fills with
 * players and closes.
 */
public interface Instance {

    /**
     * Whether the instance is where the worlds and the arenas are made, to be copied to those where people play.
     */
    boolean isWorkspace();

    /**
     * Whether the manager is emptying the instance to close it: nobody else comes in and no new match starts,
     * while those already started go on to their end.
     */
    boolean isDraining();

    /**
     * The accounts that come to play together with {@code player}, who is one of them, whether they are already
     * here or still on their way. Whoever comes alone is a party of one.
     */
    Set<UUID> party(UUID player);

    /**
     * Tells the manager what the arenas are being used for, by their name. An arena not in {@code arenas} is
     * closed. Called on every tick, whether something changed or not.
     */
    void report(Map<String, ArenaStatus> arenas);

    /**
     * Gives the manager the result of {@code match}, for the rest of the network to know. A match that ends
     * without a winner has none.
     */
    void matchEnded(MatchEnded match);
}
