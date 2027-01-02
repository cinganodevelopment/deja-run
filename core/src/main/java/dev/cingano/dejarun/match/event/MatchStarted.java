package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.event.GameEvent;

public record MatchStarted(Rivals rivals, Arena arena, int pointsToWin) implements GameEvent {
}
