package dev.cingano.dejarun.event;

import dev.cingano.dejarun.api.platform.Player;

/**
 * A player used one of the tools of the game they hold in the hotbar, named by its id.
 */
public record ToolUsed(Player player, String tool) implements GameEvent {
}
