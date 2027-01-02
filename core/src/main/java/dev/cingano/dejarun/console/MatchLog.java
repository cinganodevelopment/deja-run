package dev.cingano.dejarun.console;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.platform.CommandSender;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.match.event.FlagTaken;
import dev.cingano.dejarun.match.event.GhostTouched;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.MatchStarted;
import dev.cingano.dejarun.match.event.PointScored;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.match.event.RoundDrawn;
import dev.cingano.dejarun.match.event.RoundStarted;
import dev.cingano.dejarun.message.Messages;
import java.util.Map;

/**
 * Writes in the console what happens in every match, for administrators to follow it live.
 */
public final class MatchLog implements Feature {

    private final Events events;
    private final Messages messages;
    private final CommandSender console;

    public MatchLog(Events events, Messages messages, CommandSender console) {
        this.events = events;
        this.messages = messages;
        this.console = console;
    }

    @Override
    public void start() {
        events.subscribe(MatchStarted.class, this::matchStarted);
        events.subscribe(RoundStarted.class, this::roundStarted);
        events.subscribe(FlagTaken.class, this::flagTaken);
        events.subscribe(GhostTouched.class, this::ghostTouched);
        events.subscribe(PointScored.class, this::pointScored);
        events.subscribe(RoundDrawn.class, this::roundDrawn);
        events.subscribe(MatchEnded.class, this::matchEnded);
    }

    @Override
    public void stop() {
    }

    private void matchStarted(MatchStarted event) {
        Rivals rivals = event.rivals();
        messages.send(console, Message.LOG_MATCH_STARTED, Map.of(
                "first", rivals.first().name(),
                "second", rivals.second().name(),
                "arena", event.arena().name()));
    }

    private void roundStarted(RoundStarted event) {
        Rivals rivals = event.rivals();
        messages.send(console, Message.LOG_ROUND_STARTED, Map.of(
                "first", rivals.first().name(),
                "second", rivals.second().name(),
                "round", event.round(),
                "ghosts", event.ghosts()));
    }

    private void flagTaken(FlagTaken event) {
        messages.send(console, Message.LOG_FLAG_TAKEN, names(event.runner(), event.opponent()));
    }

    private void ghostTouched(GhostTouched event) {
        Message touched = event.flagLost() ? Message.LOG_FLAG_LOST : Message.LOG_GHOST_TOUCHED;
        messages.send(console, touched, names(event.runner(), event.opponent()));
    }

    private void pointScored(PointScored event) {
        messages.send(console, Message.LOG_POINT_SCORED, Map.of(
                "player", event.scorer().name(),
                "opponent", event.opponent().name(),
                "points", event.scorerPoints(),
                "opponent-points", event.opponentPoints()));
    }

    private void roundDrawn(RoundDrawn event) {
        Rivals rivals = event.rivals();
        messages.send(console, event.timeUp() ? Message.LOG_TIME_UP : Message.LOG_TIE, Map.of(
                "first", rivals.first().name(),
                "second", rivals.second().name()));
    }

    private void matchEnded(MatchEnded event) {
        if (event.forfeit()) {
            messages.send(console, Message.LOG_PLAYER_LEFT, names(event.loser(), event.winner()));
        }
        messages.send(console, Message.LOG_MATCH_WON, Map.of(
                "player", event.winner().name(),
                "opponent", event.loser().name(),
                "points", event.winnerPoints(),
                "opponent-points", event.loserPoints(),
                "arena", event.arena().name(),
                "seconds", event.seconds()));
    }

    private static Map<String, String> names(Player player, Player opponent) {
        return Map.of("player", player.name(), "opponent", opponent.name());
    }
}
