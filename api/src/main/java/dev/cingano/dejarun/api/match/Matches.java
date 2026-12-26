package dev.cingano.dejarun.api.match;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.platform.Player;

/**
 * The matches being played on the server.
 */
public interface Matches {

    /**
     * Starts a match between {@code first} and {@code second} in {@code arena}, which has to be reserved and
     * stays so after the match, until it is released.
     */
    void play(Arena arena, Player first, Player second);

    /**
     * Whether {@code player} is playing a match.
     */
    boolean isPlaying(Player player);

    /**
     * Takes {@code player} out of the match they are playing, if any: their opponent wins it.
     */
    void leave(Player player);
}
