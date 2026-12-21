package dev.cingano.dejarun.api.match;

import dev.cingano.dejarun.api.platform.Player;

/**
 * The matches being played on the server.
 */
public interface Matches {

    /**
     * Starts a match between {@code first} and {@code second} in a free arena.
     *
     * @return false if every arena is taken, and no match starts
     */
    boolean play(Player first, Player second);

    /**
     * Whether {@code player} is playing a match.
     */
    boolean isPlaying(Player player);
}
