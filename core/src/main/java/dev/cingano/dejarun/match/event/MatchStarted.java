package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.event.GameEvent;

/**
 * The beginning of a match in {@code arena}, given as players see its name.
 */
public record MatchStarted(Rivals rivals, String arena, int pointsToWin) implements GameEvent {
}
