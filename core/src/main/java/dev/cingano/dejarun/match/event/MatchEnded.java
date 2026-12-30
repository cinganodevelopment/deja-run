package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.event.GameEvent;

/**
 * The end of a match with a winner, {@code seconds} after it began. {@code forfeit} tells that the loser left the
 * match or the server.
 */
public record MatchEnded(
        Arena arena,
        Player winner,
        Player loser,
        int winnerPoints,
        int loserPoints,
        int seconds,
        boolean forfeit) implements GameEvent {
}
