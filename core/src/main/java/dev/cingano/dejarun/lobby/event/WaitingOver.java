package dev.cingano.dejarun.lobby.event;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.event.GameEvent;

/**
 * {@code player} no longer waits in the lobby, because their match starts or because they are leaving.
 */
public record WaitingOver(Player player) implements GameEvent {
}
