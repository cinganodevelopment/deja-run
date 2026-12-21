package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.event.GameEvent;

/**
 * {@code runner} touched a ghost of {@code opponent} and went back to their base, losing the flag of the
 * opponent if they were carrying it.
 */
public record GhostTouched(Player runner, Player opponent, boolean flagLost) implements GameEvent {
}
