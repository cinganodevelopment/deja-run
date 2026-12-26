package dev.cingano.dejarun.lobby.event;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.event.GameEvent;

/**
 * Published when {@code player} starts waiting for a match and then once a second, with what the match still
 * {@code needs} and the number of {@code matches} being played.
 */
public record WaitingTicked(Player player, Need needs, int matches) implements GameEvent {

    /**
     * An {@code OPPONENT}, the rest of the {@code PARTY} the player came with, a free {@code ARENA}, or the end of
     * the {@code SETUP} of an arena.
     */
    public enum Need {
        OPPONENT,
        PARTY,
        ARENA,
        SETUP
    }
}
