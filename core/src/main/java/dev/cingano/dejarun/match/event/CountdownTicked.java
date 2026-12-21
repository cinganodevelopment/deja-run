package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.event.GameEvent;

/**
 * A second of the countdown before {@code round}, with {@code seconds} still to go and the {@code ghosts} each
 * player will have to avoid already waiting in the corridor.
 */
public record CountdownTicked(Rivals rivals, int round, int seconds, int ghosts) implements GameEvent {
}
