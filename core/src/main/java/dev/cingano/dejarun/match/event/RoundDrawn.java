package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.event.GameEvent;

/**
 * A round that ended without a point: the time was up, or both players delivered in the same tick.
 */
public record RoundDrawn(Rivals rivals, boolean timeUp) implements GameEvent {
}
