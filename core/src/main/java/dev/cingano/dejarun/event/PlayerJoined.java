package dev.cingano.dejarun.event;

import dev.cingano.dejarun.api.platform.Player;

public record PlayerJoined(Player player) implements GameEvent {
}
