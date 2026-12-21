package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.event.GameEvent;

/**
 * Published once a second while a round is running, with the score and the {@code seconds} left.
 */
public record RoundClockTicked(Rivals rivals, int firstPoints, int secondPoints, int seconds) implements GameEvent {
}
