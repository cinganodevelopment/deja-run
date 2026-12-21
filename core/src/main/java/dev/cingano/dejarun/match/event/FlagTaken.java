package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.event.GameEvent;

/**
 * {@code runner} took the flag from the base of {@code opponent}.
 */
public record FlagTaken(Player runner, Player opponent) implements GameEvent {
}
