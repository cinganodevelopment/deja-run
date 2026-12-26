package dev.cingano.dejarun.lobby.event;

import dev.cingano.dejarun.event.GameEvent;
import dev.cingano.dejarun.match.event.Rivals;

/**
 * {@code rivals} are going to play in {@code arena}, given as players see its name.
 */
public record OpponentFound(Rivals rivals, String arena) implements GameEvent {
}
