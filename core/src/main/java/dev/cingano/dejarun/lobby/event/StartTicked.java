package dev.cingano.dejarun.lobby.event;

import dev.cingano.dejarun.event.GameEvent;
import dev.cingano.dejarun.match.event.Rivals;

/**
 * A second of the countdown in the lobby, with {@code seconds} still to go before the match in {@code arena}, given
 * as players see its name.
 */
public record StartTicked(Rivals rivals, String arena, int seconds) implements GameEvent {
}
