package dev.cingano.dejarun.match;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.arena.Arenas;
import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.clock.Subscription;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.command.Permission;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.message.Messages;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The matches being played, one per arena, each moved on by the game clock.
 */
public final class MatchRegistry implements Matches, Feature {

    private final GameClock clock;
    private final Events events;
    private final Commands commands;
    private final Messages messages;
    private final Arenas arenas;
    private final MatchSetup setup;
    private final Map<UUID, Match> players = new HashMap<>();
    private final Map<Match, Subscription> matches = new HashMap<>();

    public MatchRegistry(
            GameClock clock,
            Events events,
            Commands commands,
            Messages messages,
            Arenas arenas,
            MatchSetup setup) {
        this.clock = clock;
        this.events = events;
        this.commands = commands;
        this.messages = messages;
        this.arenas = arenas;
        this.setup = setup;
    }

    @Override
    public void start() {
        commands.registerForPlayers("abbandona", Permission.PLAY, (player, args) -> abandon(player));
        events.subscribe(PlayerLeft.class, event -> leave(event.player()));
    }

    @Override
    public void stop() {
        for (Match match : List.copyOf(matches.keySet())) {
            match.cancel();
            ended(match);
        }
    }

    @Override
    public boolean play(Player first, Player second) {
        Optional<Arena> arena = arenas.reserve();
        if (arena.isEmpty()) {
            return false;
        }
        Match match = Match.begin(arena.get(), new Rivals(first, second), setup, this::ended);
        players.put(first.id(), match);
        players.put(second.id(), match);
        matches.put(match, clock.onTick(match::tick));
        return true;
    }

    @Override
    public boolean isPlaying(Player player) {
        return players.containsKey(player.id());
    }

    public boolean isEmpty() {
        return matches.isEmpty();
    }

    private void abandon(Player player) {
        if (isPlaying(player)) {
            leave(player);
        } else {
            messages.send(player, Message.MATCH_NOT_PLAYING);
        }
    }

    private void leave(Player player) {
        Match match = players.get(player.id());
        if (match != null) {
            match.forfeit(player);
        }
    }

    private void ended(Match match) {
        matches.remove(match).cancel();
        for (Player player : match.rivals().both()) {
            players.remove(player.id());
        }
        arenas.release(match.arena());
    }
}
