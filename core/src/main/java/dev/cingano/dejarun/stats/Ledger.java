package dev.cingano.dejarun.stats;

import dev.cingano.dejarun.DataFiles;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.config.StatsConfig;
import dev.cingano.dejarun.config.StatsConfig.PlayerStats;
import dev.cingano.dejarun.match.event.MatchEnded;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The results of every player, kept in the statistics file and saved after each match.
 */
public final class Ledger {

    private static final Comparator<Line> RANKING = Comparator.comparingInt((Line line) -> line.stats().won())
            .thenComparingInt(line -> line.stats().points())
            .reversed();

    private final DataFiles files;
    private final Map<UUID, PlayerStats> players;

    private Ledger(DataFiles files, Map<UUID, PlayerStats> players) {
        this.files = files;
        this.players = players;
    }

    public static Ledger load(DataFiles files) {
        return new Ledger(files, new HashMap<>(StatsConfig.from(files.load(StatsConfig.FILE)).players()));
    }

    public void record(MatchEnded match) {
        add(match.winner(), true, match.winnerPoints());
        add(match.loser(), false, match.loserPoints());
        files.save(StatsConfig.FILE, new StatsConfig(players).values());
    }

    public Optional<Line> find(UUID id) {
        return Optional.ofNullable(players.get(id)).map(stats -> new Line(id, stats));
    }

    /**
     * The results of the player who last played with {@code name}, ignoring case.
     */
    public Optional<Line> find(String name) {
        for (Map.Entry<UUID, PlayerStats> player : players.entrySet()) {
            if (player.getValue().name().equalsIgnoreCase(name)) {
                return Optional.of(new Line(player.getKey(), player.getValue()));
            }
        }
        return Optional.empty();
    }

    /**
     * The names the players last played with.
     */
    public List<String> names() {
        return players.values().stream().map(PlayerStats::name).toList();
    }

    /**
     * The {@code size} players with the most wins, ties broken by points.
     */
    public List<Line> top(int size) {
        return players.entrySet().stream()
                .map(player -> new Line(player.getKey(), player.getValue()))
                .sorted(RANKING)
                .limit(size)
                .toList();
    }

    private void add(Player player, boolean won, int points) {
        PlayerStats before = players.getOrDefault(player.id(), new PlayerStats(player.name(), 0, 0, 0));
        players.put(player.id(), before.afterMatch(player.name(), won, points));
    }

    /**
     * The results of the player whose account has the id {@code id}.
     */
    public record Line(UUID id, PlayerStats stats) {
    }
}
