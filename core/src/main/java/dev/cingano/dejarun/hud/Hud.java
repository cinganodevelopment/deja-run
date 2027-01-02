package dev.cingano.dejarun.hud;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Sound;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.config.SoundCue;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.lobby.event.OpponentFound;
import dev.cingano.dejarun.lobby.event.StartTicked;
import dev.cingano.dejarun.lobby.event.WaitingTicked;
import dev.cingano.dejarun.match.event.CountdownTicked;
import dev.cingano.dejarun.match.event.FlagTaken;
import dev.cingano.dejarun.match.event.GhostTouched;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.MatchStarted;
import dev.cingano.dejarun.match.event.PointScored;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.match.event.RoundClockTicked;
import dev.cingano.dejarun.match.event.RoundDrawn;
import dev.cingano.dejarun.match.event.RoundStarted;
import dev.cingano.dejarun.message.Messages;
import java.util.Map;

/**
 * Tells the players what is happening in the lobby and in their match: titles, the score above the hotbar,
 * chat messages and sounds.
 */
public final class Hud implements Feature {

    private final Events events;
    private final Messages messages;
    private final Map<SoundCue, Sound> sounds;

    public Hud(Events events, Messages messages, Map<SoundCue, Sound> sounds) {
        this.events = events;
        this.messages = messages;
        this.sounds = Map.copyOf(sounds);
    }

    @Override
    public void start() {
        events.subscribe(WaitingTicked.class, this::waitingTicked);
        events.subscribe(OpponentFound.class, this::opponentFound);
        events.subscribe(StartTicked.class, this::startTicked);
        events.subscribe(MatchStarted.class, this::matchStarted);
        events.subscribe(CountdownTicked.class, this::countdownTicked);
        events.subscribe(RoundStarted.class, this::roundStarted);
        events.subscribe(RoundClockTicked.class, this::clockTicked);
        events.subscribe(FlagTaken.class, this::flagTaken);
        events.subscribe(GhostTouched.class, this::ghostTouched);
        events.subscribe(PointScored.class, this::pointScored);
        events.subscribe(RoundDrawn.class, this::roundDrawn);
        events.subscribe(MatchEnded.class, this::matchEnded);
    }

    @Override
    public void stop() {
    }

    private void waitingTicked(WaitingTicked event) {
        Message waiting = switch (event.needs()) {
            case OPPONENT -> Message.LOBBY_WAITING;
            case PARTY -> Message.LOBBY_WAITING_FOR_PARTY;
            case ARENA -> Message.LOBBY_NO_ARENA;
            case SETUP -> Message.LOBBY_ARENA_SETUP;
        };
        messages.actionBar(event.player(), waiting, Map.of());
    }

    private void opponentFound(OpponentFound event) {
        Rivals rivals = event.rivals();
        introduce(rivals.first(), rivals.second(), event.arena());
        introduce(rivals.second(), rivals.first(), event.arena());
    }

    private void startTicked(StartTicked event) {
        for (Player player : event.rivals().both()) {
            messages.actionBar(player, Message.LOBBY_STARTING, Map.of("seconds", event.seconds()));
        }
    }

    private void matchStarted(MatchStarted event) {
        Rivals rivals = event.rivals();
        welcome(rivals.first(), rivals.second(), event);
        welcome(rivals.second(), rivals.first(), event);
    }

    private void countdownTicked(CountdownTicked event) {
        var values = Map.of("round", event.round(), "seconds", event.seconds());
        for (Player player : event.rivals().both()) {
            announce(player, Message.COUNTDOWN_TITLE, Message.COUNTDOWN_SUBTITLE, SoundCue.COUNTDOWN, values);
        }
    }

    private void roundStarted(RoundStarted event) {
        var values = Map.of("round", event.round(), "ghosts", event.ghosts());
        for (Player player : event.rivals().both()) {
            announce(player, Message.GO_TITLE, Message.GO_SUBTITLE, SoundCue.ROUND_START, values);
        }
    }

    private void clockTicked(RoundClockTicked event) {
        Rivals rivals = event.rivals();
        var values = Map.of(
                "first", rivals.first().name(),
                "second", rivals.second().name(),
                "first-points", event.firstPoints(),
                "second-points", event.secondPoints(),
                "seconds", event.seconds());
        for (Player player : rivals.both()) {
            messages.actionBar(player, Message.SCORE, values);
        }
    }

    private void flagTaken(FlagTaken event) {
        messages.subtitle(event.runner(), Message.FLAG_TAKEN, Map.of());
        event.runner().playSound(sounds.get(SoundCue.FLAG_TAKEN));
        messages.send(event.opponent(), Message.FLAG_STOLEN, Map.of("player", event.runner().name()));
        event.opponent().playSound(sounds.get(SoundCue.FLAG_STOLEN));
    }

    private void ghostTouched(GhostTouched event) {
        messages.subtitle(event.runner(), Message.GHOST_TOUCHED, Map.of());
        event.runner().playSound(sounds.get(SoundCue.GHOST_TOUCHED));
        if (event.flagLost()) {
            messages.send(event.opponent(), Message.FLAG_RETURNED, Map.of("player", event.runner().name()));
        }
    }

    private void pointScored(PointScored event) {
        announce(
                event.scorer(),
                Message.POINT_SCORED_TITLE,
                Message.POINT_SCORED_SUBTITLE,
                SoundCue.POINT_SCORED,
                scoreAgainst(event.opponent(), event.scorerPoints(), event.opponentPoints()));
        announce(
                event.opponent(),
                Message.POINT_LOST_TITLE,
                Message.POINT_LOST_SUBTITLE,
                SoundCue.POINT_LOST,
                scoreAgainst(event.scorer(), event.opponentPoints(), event.scorerPoints()));
    }

    private void roundDrawn(RoundDrawn event) {
        Message title = event.timeUp() ? Message.TIME_UP_TITLE : Message.TIE_TITLE;
        Message subtitle = event.timeUp() ? Message.TIME_UP_SUBTITLE : Message.TIE_SUBTITLE;
        for (Player player : event.rivals().both()) {
            announce(player, title, subtitle, SoundCue.ROUND_DRAWN, Map.of());
        }
    }

    private void matchEnded(MatchEnded event) {
        announce(
                event.winner(),
                Message.MATCH_WON_TITLE,
                Message.MATCH_WON_SUBTITLE,
                SoundCue.MATCH_WON,
                scoreAgainst(event.loser(), event.winnerPoints(), event.loserPoints()));
        if (event.forfeit()) {
            messages.send(event.winner(), Message.MATCH_OPPONENT_LEFT, Map.of("player", event.loser().name()));
        }
        announce(
                event.loser(),
                Message.MATCH_LOST_TITLE,
                Message.MATCH_LOST_SUBTITLE,
                SoundCue.MATCH_LOST,
                scoreAgainst(event.winner(), event.loserPoints(), event.winnerPoints()));
    }

    private void introduce(Player player, Player opponent, String arena) {
        var values = Map.of("player", opponent.name(), "arena", arena);
        announce(
                player,
                Message.LOBBY_OPPONENT_FOUND_TITLE,
                Message.LOBBY_OPPONENT_FOUND_SUBTITLE,
                SoundCue.OPPONENT_FOUND,
                values);
    }

    private void welcome(Player player, Player opponent, MatchStarted event) {
        var values = Map.of(
                "player", opponent.name(),
                "arena", event.arena().displayName(),
                "points", event.pointsToWin());
        messages.send(player, Message.MATCH_STARTED, values);
    }

    private void announce(Player player, Message title, Message subtitle, SoundCue sound, Map<String, ?> values) {
        messages.title(player, title, subtitle, values);
        player.playSound(sounds.get(sound));
    }

    private static Map<String, Object> scoreAgainst(Player opponent, int points, int opponentPoints) {
        return Map.of("player", opponent.name(), "points", points, "opponent-points", opponentPoints);
    }
}
