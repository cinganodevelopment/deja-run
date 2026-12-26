package dev.cingano.dejarun.lobby;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.instance.Instance;
import dev.cingano.dejarun.match.event.Rivals;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The players without an opponent, in the order they get one. Those of the same party play against each other. As
 * long as someone of their party is still on the way they don't play against anyone else, but only for a while
 * after they arrived.
 */
final class WaitingLine {

    private final Instance instance;
    private final int partyTicks;
    private final SequencedMap<UUID, Player> line = new LinkedHashMap<>();
    // Everyone on the server, in the line or not, with the moment they arrived.
    private final Map<UUID, Integer> arrivals = new HashMap<>();
    private int now;

    WaitingLine(Instance instance, int partyTicks) {
        this.instance = instance;
        this.partyTicks = partyTicks;
    }

    void addLast(Player player) {
        arrivals.putIfAbsent(player.id(), now);
        line.putLast(player.id(), player);
    }

    void addFirst(Player player) {
        arrivals.putIfAbsent(player.id(), now);
        line.putFirst(player.id(), player);
    }

    void remove(Player player) {
        line.remove(player.id());
    }

    /**
     * Forgets {@code player}, who left the server.
     */
    void forget(Player player) {
        line.remove(player.id());
        arrivals.remove(player.id());
    }

    void clear() {
        line.clear();
        arrivals.clear();
    }

    void tick() {
        now++;
    }

    List<Player> players() {
        return List.copyOf(line.values());
    }

    /**
     * Whether {@code player} is keeping their place for someone of their party who has not arrived yet.
     */
    boolean isWaitingForParty(Player player) {
        return now - arrivals.get(player.id()) < partyTicks
                && !arrivals.keySet().containsAll(instance.party(player.id()));
    }

    /**
     * The matches that can be made with the players who are {@code ready}. They stay in the line until they are
     * removed. In each one, and among them, whoever came first is first.
     */
    List<Rivals> matches(Predicate<Player> ready) {
        List<Player> players = line.values().stream().filter(ready).toList();
        var matches = new ArrayList<Rivals>();
        var others = new ArrayList<Player>();
        for (Player player : players) {
            Optional<Player> friend = others.stream().filter(other -> areTogether(other, player)).findFirst();
            if (friend.isPresent()) {
                others.remove(friend.get());
                matches.add(new Rivals(friend.get(), player));
            } else {
                others.add(player);
            }
        }
        others.removeIf(this::isWaitingForParty);
        for (var index = 0; index + 1 < others.size(); index += 2) {
            matches.add(new Rivals(others.get(index), others.get(index + 1)));
        }
        matches.sort(Comparator.comparingInt(match -> players.indexOf(match.first())));
        return matches;
    }

    private boolean areTogether(Player player, Player other) {
        return instance.party(player.id()).contains(other.id()) && instance.party(other.id()).contains(player.id());
    }
}
