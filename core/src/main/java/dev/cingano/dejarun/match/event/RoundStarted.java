package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.event.GameEvent;

/**
 * The start of {@code round}, with the number of {@code ghosts} each player has to avoid.
 */
public record RoundStarted(Rivals rivals, int round, int ghosts) implements GameEvent {
}
