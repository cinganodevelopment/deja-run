package dev.cingano.dejarun.lobby.event;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.event.GameEvent;

/**
 * Published when {@code player} starts waiting for an opponent and then once a second, with the number of
 * {@code matches} being played. Without an {@code arenaFree} they wait for one of those to end.
 */
public record WaitingTicked(Player player, int matches, boolean arenaFree) implements GameEvent {
}
