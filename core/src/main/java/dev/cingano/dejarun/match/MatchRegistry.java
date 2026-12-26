package dev.cingano.dejarun.match;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.clock.Subscription;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.match.event.Rivals;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The matches being played, one per arena, each moved on by the game clock.
 */
public final class MatchRegistry implements Matches, Feature {

    private final GameClock clock;
    private final Events events;
    private final MatchSetup setup;
    private final Map<UUID, Match> players = new HashMap<>();
    private final Map<Match, Subscription> matches = new HashMap<>();

    public MatchRegistry(GameClock clock, Events events, MatchSetup setup) {
        this.clock = clock;
        this.events = events;
        this.setup = setup;
    }

    @Override
    public void start() {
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
    public void play(Arena arena, Player first, Player second) {
        Match match = Match.begin(arena, new Rivals(first, second), setup, this::ended);
        players.put(first.id(), match);
        players.put(second.id(), match);
        matches.put(match, clock.onTick(match::tick));
    }

    @Override
    public boolean isPlaying(Player player) {
        return players.containsKey(player.id());
    }

    @Override
    public void leave(Player player) {
        Match match = players.get(player.id());
        if (match != null) {
            match.forfeit(player);
        }
    }

    public boolean isEmpty() {
        return matches.isEmpty();
    }

    private void ended(Match match) {
        matches.remove(match).cancel();
        for (Player player : match.rivals().both()) {
            players.remove(player.id());
        }
    }
}
