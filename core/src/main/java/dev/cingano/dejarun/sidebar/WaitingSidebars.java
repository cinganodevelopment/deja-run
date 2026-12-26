package dev.cingano.dejarun.sidebar;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.sidebar.Sidebar;
import dev.cingano.dejarun.api.sidebar.SidebarRenderer;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.lobby.event.StartTicked;
import dev.cingano.dejarun.lobby.event.WaitingOver;
import dev.cingano.dejarun.lobby.event.WaitingTicked;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.message.Messages;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Shows a sidebar to each player who waits in the lobby: one while they have no opponent, another during the
 * countdown before the match, both with their title and lines in {@code messages.yml}.
 */
public final class WaitingSidebars implements Feature {

    private final Events events;
    private final Messages messages;
    private final SidebarRenderer renderer;
    private final int pointsToWin;
    private final Map<UUID, Sidebar> sidebars = new HashMap<>();

    public WaitingSidebars(Events events, Messages messages, SidebarRenderer renderer, int pointsToWin) {
        this.events = events;
        this.messages = messages;
        this.renderer = renderer;
        this.pointsToWin = pointsToWin;
    }

    @Override
    public void start() {
        events.subscribe(WaitingTicked.class, this::waitingTicked);
        events.subscribe(StartTicked.class, this::startTicked);
        events.subscribe(WaitingOver.class, event -> remove(event.player()));
    }

    @Override
    public void stop() {
        for (Sidebar sidebar : sidebars.values()) {
            sidebar.remove();
        }
        sidebars.clear();
    }

    private void waitingTicked(WaitingTicked event) {
        Message status = switch (event.needs()) {
            case OPPONENT -> Message.SIDEBAR_WAITING_FOR_OPPONENT;
            case PARTY -> Message.SIDEBAR_WAITING_FOR_PARTY;
            case ARENA -> Message.SIDEBAR_WAITING_FOR_ARENA;
            case SETUP -> Message.SIDEBAR_WAITING_FOR_SETUP;
        };
        var values = Map.of(
                "player", event.player().name(),
                "matches", event.matches(),
                "points-to-win", pointsToWin,
                "status", messages.format(status, Map.of()));
        show(event.player(), Message.SIDEBAR_WAITING_TITLE, Message.SIDEBAR_WAITING_LINES, values);
    }

    private void startTicked(StartTicked event) {
        Rivals rivals = event.rivals();
        starting(rivals.first(), rivals.second(), event);
        starting(rivals.second(), rivals.first(), event);
    }

    private void starting(Player player, Player opponent, StartTicked event) {
        var values = Map.of(
                "player", player.name(),
                "opponent", opponent.name(),
                "arena", event.arena(),
                "seconds", event.seconds(),
                "points-to-win", pointsToWin);
        show(player, Message.SIDEBAR_STARTING_TITLE, Message.SIDEBAR_STARTING_LINES, values);
    }

    private void show(Player player, Message title, Message lines, Map<String, ?> values) {
        Sidebar sidebar = sidebars.computeIfAbsent(player.id(), id -> renderer.show(player));
        sidebar.update(messages.format(title, values), messages.lines(lines, values));
    }

    private void remove(Player player) {
        Sidebar sidebar = sidebars.remove(player.id());
        if (sidebar != null) {
            sidebar.remove();
        }
    }
}
