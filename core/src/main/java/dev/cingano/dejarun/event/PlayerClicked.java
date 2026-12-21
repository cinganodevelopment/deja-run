package dev.cingano.dejarun.event;

import dev.cingano.dejarun.api.platform.Player;

/**
 * A player clicked with either mouse button, at the air or at a menu. If they are pointing at a button of
 * their menu, they press it.
 */
public record PlayerClicked(Player player) implements GameEvent {
}
