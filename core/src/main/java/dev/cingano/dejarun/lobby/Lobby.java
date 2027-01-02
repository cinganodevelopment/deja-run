package dev.cingano.dejarun.lobby;

import static dev.cingano.dejarun.clock.GameClock.TICKS_PER_SECOND;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.Players;
import dev.cingano.dejarun.api.arena.Arenas;
import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.clock.Subscription;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.command.Permission;
import dev.cingano.dejarun.config.GameConfig.LobbySettings;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerJoined;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.instance.Instance;
import dev.cingano.dejarun.lobby.event.OpponentFound;
import dev.cingano.dejarun.lobby.event.StartTicked;
import dev.cingano.dejarun.lobby.event.WaitingOver;
import dev.cingano.dejarun.lobby.event.WaitingTicked;
import dev.cingano.dejarun.lobby.event.WaitingTicked.Need;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.message.Messages;
import dev.cingano.dejarun.stats.ResultsSaved;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Where players arrive and wait. Whoever comes in plays against someone of their party, or else against the first
 * who was already waiting, in a free arena, after a countdown, and once the match is over both go back to the hub.
 * No match starts while someone is preparing an arena. When the instance is draining nobody finds an opponent any
 * more, and those waiting go to the hub. In a workspace nobody plays, and whoever comes in is left as they are.
 */
public final class Lobby implements Feature {

    private final GameClock clock;
    private final Events events;
    private final Commands commands;
    private final Messages messages;
    private final Matches matches;
    private final Players players;
    private final Instance instance;
    private final LobbySpawn spawn;
    private final Supplier<Set<UUID>> preparing;
    private final LobbySettings settings;
    private final int pointsToWin;
    private final Departures departures;
    private final Bookings bookings;
    private final WaitingLine line;
    private Subscription ticking;
    private int now;

    /**
     * {@code preparing} gives the accounts of who is preparing an arena.
     */
    public Lobby(
            GameClock clock,
            Events events,
            Commands commands,
            Messages messages,
            Arenas arenas,
            Matches matches,
            LobbySetup setup,
            Supplier<Set<UUID>> preparing) {
        this.clock = clock;
        this.events = events;
        this.commands = commands;
        this.messages = messages;
        this.matches = matches;
        this.players = setup.players();
        this.instance = setup.instance();
        this.spawn = setup.spawn();
        this.preparing = preparing;
        this.settings = setup.settings();
        this.pointsToWin = setup.pointsToWin();
        this.departures = new Departures(setup.toHub(), settings.hubTimeoutTicks());
        this.bookings = new Bookings(arenas, settings.countdownTicks());
        this.line = new WaitingLine(instance, settings.partyTicks());
    }

    @Override
    public void start() {
        commands.registerForPlayers("leave", Permission.PLAY, (player, args) -> leave(player));
        commands.registerForPlayers("lobby set", Permission.ADMIN, (admin, args) -> moveSpawn(admin));
        events.subscribe(PlayerJoined.class, event -> receive(event.player()));
        events.subscribe(PlayerLeft.class, event -> forget(event.player()));
        events.subscribe(MatchEnded.class, this::matchEnded);
        events.subscribe(ResultsSaved.class, event -> bookings.resultsSaved(event.arena()));
        ticking = clock.onTick(this::tick);
        for (String name : players.playerNames()) {
            players.player(name).ifPresent(this::enqueue);
        }
    }

    @Override
    public void stop() {
        ticking.cancel();
        line.clear();
        bookings.clear();
        departures.clear();
    }

    private void receive(Player player) {
        if (instance.isWorkspace()) {
            messages.send(player, Message.LOBBY_WORKSPACE);
            return;
        }
        player.prepareForMatch();
        spawn.receive(player);
        messages.send(player, Message.LOBBY_INSTRUCTIONS, Map.of("points", pointsToWin));
        enqueue(player);
    }

    private void enqueue(Player player) {
        if (instance.isWorkspace()) {
            return;
        }
        line.addLast(player);
        announceWaiting(player);
    }

    private void leave(Player player) {
        if (matches.isPlaying(player)) {
            matches.leave(player);
        } else {
            withdraw(player);
            departures.add(player, 0);
        }
    }

    private void forget(Player player) {
        // The end of the match puts its players on their way to the hub, so it has to come first.
        matches.leave(player);
        withdraw(player);
        line.forget(player);
        bookings.leave(player);
        departures.remove(player);
    }

    private void moveSpawn(Player admin) {
        spawn.set(admin);
        messages.send(admin, Message.LOBBY_SET);
    }

    private void matchEnded(MatchEnded event) {
        bookings.matchEnded(event.winner());
        instance.matchEnded(event);
        int seconds = settings.hubDelayTicks() / TICKS_PER_SECOND;
        for (Player player : List.of(event.winner(), event.loser())) {
            departures.add(player, settings.hubDelayTicks());
            messages.send(player, Message.HUB_SOON, Map.of("seconds", seconds));
        }
    }

    private void tick() {
        boolean paused = isPaused();
        if (paused) {
            stopCountdowns();
        }
        for (Booking booking : bookings.starting()) {
            countDown(booking);
        }
        for (Player player : departures.tick()) {
            bookings.leave(player);
            messages.send(player, Message.HUB_UNREACHABLE);
            enqueue(player);
        }
        bookings.releaseOver();
        if (instance.isDraining()) {
            evacuate();
        } else if (!paused) {
            pair();
        }
        line.tick();
        now++;
        if (now % TICKS_PER_SECOND == 0) {
            line.players().forEach(this::announceWaiting);
        }
        instance.report(bookings.statuses(line.players().size(), paused || instance.isDraining()));
    }

    private boolean isPaused() {
        return !preparing.get().isEmpty();
    }

    /**
     * Sends the players of every countdown back to the front of the line, in the order they came.
     */
    private void stopCountdowns() {
        for (Booking booking : bookings.starting().reversed()) {
            bookings.cancel(booking.rivals().first());
            for (Player player : booking.rivals().both().reversed()) {
                line.addFirst(player);
                announceWaiting(player);
            }
        }
    }

    private void countDown(Booking booking) {
        if (booking.ticksLeft() == 0) {
            play(booking);
            return;
        }
        if (booking.ticksLeft() % TICKS_PER_SECOND == 0) {
            int seconds = booking.ticksLeft() / TICKS_PER_SECOND;
            events.publish(new StartTicked(booking.rivals(), booking.arena().displayName(), seconds));
        }
        booking.tick();
    }

    private void play(Booking booking) {
        Rivals rivals = booking.rivals();
        for (Player player : rivals.both()) {
            events.publish(new WaitingOver(player));
        }
        booking.matchStarted();
        matches.play(booking.arena(), rivals.first(), rivals.second());
    }

    /**
     * Gives an arena to every two players ready to play against each other, as long as there are free ones.
     */
    private void pair() {
        for (Rivals rivals : line.matches()) {
            Optional<Booking> booking = bookings.book(rivals);
            if (booking.isEmpty()) {
                return;
            }
            rivals.both().forEach(line::remove);
            events.publish(new OpponentFound(rivals, booking.get().arena().displayName()));
        }
    }

    private void evacuate() {
        for (Player player : line.players()) {
            withdraw(player);
            messages.send(player, Message.HUB_CLOSING);
            departures.add(player, 0);
        }
    }

    /**
     * Takes {@code player} out of the line or of the countdown. In the second case their opponent goes back to
     * the front of the line.
     */
    private void withdraw(Player player) {
        line.remove(player);
        events.publish(new WaitingOver(player));
        bookings.cancel(player).ifPresent(opponent -> waitAgain(opponent, player));
    }

    private void waitAgain(Player player, Player leaver) {
        messages.send(player, Message.LOBBY_OPPONENT_LEFT, Map.of("player", leaver.name()));
        line.addFirst(player);
        announceWaiting(player);
    }

    private void announceWaiting(Player player) {
        if (preparing.get().contains(player.id())) {
            events.publish(new WaitingOver(player));
        } else {
            events.publish(new WaitingTicked(player, need(player), bookings.playing()));
        }
    }

    private Need need(Player player) {
        if (isPaused()) {
            return Need.SETUP;
        }
        if (!bookings.hasRoom()) {
            return Need.ARENA;
        }
        return line.isWaitingForParty(player) ? Need.PARTY : Need.OPPONENT;
    }
}
