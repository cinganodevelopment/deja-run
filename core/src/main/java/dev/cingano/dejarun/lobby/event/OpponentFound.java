package dev.cingano.dejarun.lobby.event;

import dev.cingano.dejarun.event.GameEvent;
import dev.cingano.dejarun.match.event.Rivals;

public record OpponentFound(Rivals rivals, String arena) implements GameEvent {
}
