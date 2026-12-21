package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.event.GameEvent;

public record MatchStarted(Rivals rivals, String arena, int pointsToWin) implements GameEvent {
}
