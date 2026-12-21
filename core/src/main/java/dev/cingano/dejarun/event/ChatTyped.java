package dev.cingano.dejarun.event;

import dev.cingano.dejarun.api.platform.Player;

/**
 * A player wrote {@code text} in the chat while the game was waiting for it. Nobody else saw it.
 */
public record ChatTyped(Player player, String text) implements GameEvent {
}
