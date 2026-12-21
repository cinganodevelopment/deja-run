package dev.cingano.dejarun.event;

import dev.cingano.dejarun.api.platform.Player;

public record PlayerLeft(Player player) implements GameEvent {
}
