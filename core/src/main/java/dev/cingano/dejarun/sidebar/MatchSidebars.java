package dev.cingano.dejarun.sidebar;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.sidebar.Sidebar;
import dev.cingano.dejarun.api.sidebar.SidebarRenderer;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.match.event.CountdownTicked;
import dev.cingano.dejarun.match.event.FlagTaken;
import dev.cingano.dejarun.match.event.GhostTouched;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.MatchStarted;
import dev.cingano.dejarun.match.event.PointScored;
import dev.cingano.dejarun.match.event.RoundClockTicked;
import dev.cingano.dejarun.match.event.RoundDrawn;
import dev.cingano.dejarun.message.Messages;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shows each player of a match a sidebar with the state of the match, updated whenever something changes. The
 * countdown, the round and the pause after it each have their own title and lines in {@code messages.yml}.
 */
public final class MatchSidebars implements Feature {

    private final Events events;
    private final Messages messages;
    private final SidebarRenderer renderer;
    private final int roundSeconds;
    private final Map<UUID, MatchStatus> matches = new HashMap<>();
    private final Map<UUID, Sidebar> sidebars = new HashMap<>();

    /**
     * {@code roundSeconds} is how long a round lasts at most, the time left shown during the countdown.
     */
    public MatchSidebars(Events events, Messages messages, SidebarRenderer renderer, int roundSeconds) {
        this.events = events;
        this.messages = messages;
        this.renderer = renderer;
        this.roundSeconds = roundSeconds;
    }

    @Override
    public void start() {
        events.subscribe(MatchStarted.class, this::matchStarted);
        events.subscribe(CountdownTicked.class, this::countdownTicked);
        events.subscribe(RoundClockTicked.class, this::clockTicked);
        events.subscribe(FlagTaken.class, this::flagTaken);
        events.subscribe(GhostTouched.class, this::ghostTouched);
        events.subscribe(PointScored.class, this::pointScored);
        events.subscribe(RoundDrawn.class, this::roundDrawn);
        events.subscribe(MatchEnded.class, this::matchEnded);
    }

    @Override
    public void stop() {
        for (Sidebar sidebar : sidebars.values()) {
            sidebar.remove();
        }
        sidebars.clear();
        matches.clear();
    }

    private void matchStarted(MatchStarted event) {
        var status = new MatchStatus(event.rivals(), event.arena().displayName(), event.pointsToWin());
        for (Player player : event.rivals().both()) {
            matches.put(player.id(), status);
            sidebars.put(player.id(), renderer.show(player));
        }
        refresh(status);
    }

    private void countdownTicked(CountdownTicked event) {
        MatchStatus status = matches.get(event.rivals().first().id());
        status.countdown(event.round(), event.ghosts(), roundSeconds);
        refresh(status);
    }

    private void clockTicked(RoundClockTicked event) {
        MatchStatus status = matches.get(event.rivals().first().id());
        status.clock(event.seconds());
        refresh(status);
    }

    private void flagTaken(FlagTaken event) {
        MatchStatus status = matches.get(event.runner().id());
        status.flagTaken(event.runner());
        refresh(status);
    }

    private void ghostTouched(GhostTouched event) {
        MatchStatus status = matches.get(event.runner().id());
        status.flagLost(event.runner());
        refresh(status);
    }

    private void pointScored(PointScored event) {
        MatchStatus status = matches.get(event.scorer().id());
        status.scored(event.scorer(), event.scorerPoints(), event.opponentPoints());
        refresh(status);
    }

    private void roundDrawn(RoundDrawn event) {
        MatchStatus status = matches.get(event.rivals().first().id());
        status.roundOver();
        refresh(status);
    }

    private void matchEnded(MatchEnded event) {
        for (Player player : List.of(event.winner(), event.loser())) {
            matches.remove(player.id());
            sidebars.remove(player.id()).remove();
        }
    }

    private void refresh(MatchStatus status) {
        for (Player player : status.rivals().both()) {
            Map<String, Object> values = values(status, player);
            sidebars.get(player.id()).update(
                    messages.format(status.phase().title(), values),
                    messages.lines(status.phase().lines(), values));
        }
    }

    private Map<String, Object> values(MatchStatus status, Player viewer) {
        Map<String, Object> match = status.values(viewer);
        var values = new HashMap<>(match);
        for (Map.Entry<String, Message> text : status.texts(viewer).entrySet()) {
            values.put(text.getKey(), messages.format(text.getValue(), match));
        }
        return values;
    }
}
