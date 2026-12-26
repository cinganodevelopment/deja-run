package dev.cingano.dejarun.instance;

import java.util.Map;

/**
 * The server the game runs on, as one of the instances that a manager outside the game opens, fills with
 * players and closes.
 */
public interface Instance {

    /**
     * Whether the manager is emptying the instance to close it: nobody else comes in and no new match starts,
     * while those already started go on to their end.
     */
    boolean isDraining();

    /**
     * Tells the manager what the arenas are being used for, by their name. An arena not in {@code arenas} is
     * closed. Called on every tick, whether something changed or not.
     */
    void report(Map<String, ArenaStatus> arenas);
}
