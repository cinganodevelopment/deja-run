package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.Rivals;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Matches that never move on by themselves: they end when a test says who won, or when a player leaves.
 */
public final class FakeMatches implements Matches {

    public final Map<String, Rivals> playing = new LinkedHashMap<>();
    private final Map<String, Arena> arenas = new HashMap<>();
    private final Events events;

    public FakeMatches(Events events) {
        this.events = events;
    }

    @Override
    public void play(Arena arena, Player first, Player second) {
        arenas.put(arena.name(), arena);
        playing.put(arena.name(), new Rivals(first, second));
    }

    @Override
    public boolean isPlaying(Player player) {
        return arena(player).isPresent();
    }

    @Override
    public void leave(Player player) {
        for (Rivals rivals : playing.values()) {
            if (rivals.both().contains(player)) {
                end(rivals.first().equals(player) ? rivals.second() : rivals.first(), player, true);
                return;
            }
        }
    }

    public void win(Player winner, Player loser) {
        end(winner, loser, false);
    }

    private void end(Player winner, Player loser, boolean forfeit) {
        String arena = arena(winner).orElseThrow();
        playing.remove(arena);
        events.publish(new MatchEnded(arenas.get(arena), winner, loser, 2, 0, 60, forfeit));
    }

    private Optional<String> arena(Player player) {
        return playing.keySet().stream().filter(arena -> playing.get(arena).both().contains(player)).findFirst();
    }
}
