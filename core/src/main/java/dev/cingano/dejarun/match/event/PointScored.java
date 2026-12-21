package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.event.GameEvent;

public record PointScored(Player scorer, Player opponent, int scorerPoints, int opponentPoints) implements GameEvent {
}
