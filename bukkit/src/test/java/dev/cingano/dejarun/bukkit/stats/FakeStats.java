package dev.cingano.dejarun.bukkit.stats;

import it.eblcraft.stats.api.GameDescriptor;
import it.eblcraft.stats.api.LeaderboardEntry;
import it.eblcraft.stats.api.ServerRole;
import it.eblcraft.stats.api.StatAggregation;
import it.eblcraft.stats.api.StatBatchBuilder;
import it.eblcraft.stats.api.StatDefinition;
import it.eblcraft.stats.api.StatsManager;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * EBLStatsAPI without a server: its database is a map, and works, fails or takes its time as a test says.
 */
final class FakeStats implements StatsManager {

    enum Database {
        WORKING, FAILING, SLOW, MISSING
    }

    final Map<String, Double> saved = new HashMap<>();
    final Map<UUID, String> names = new HashMap<>();
    final List<LeaderboardEntry> top = new ArrayList<>();
    final List<UUID> matches = new ArrayList<>();
    final List<CompletableFuture<Boolean>> attempts = new ArrayList<>();
    Database database = Database.WORKING;
    GameDescriptor registered;
    private final ServerRole role;
    private final String game;

    FakeStats(ServerRole role, String game) {
        this.role = role;
        this.game = game;
    }

    static String key(UUID player, String stat) {
        return player + " " + stat;
    }

    @Override
    public ServerRole getServerRole() {
        return role;
    }

    @Override
    public Optional<String> getBoundGameSlug() {
        return Optional.ofNullable(game);
    }

    @Override
    public CompletableFuture<Void> registerGame(GameDescriptor descriptor) {
        if (database != Database.MISSING) {
            registered = descriptor;
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public Optional<GameDescriptor> getGame(String gameSlug) {
        return Optional.ofNullable(registered).filter(descriptor -> descriptor.gameSlug().equals(gameSlug));
    }

    @Override
    public StatBatchBuilder batch(UUID matchId) {
        matches.add(matchId);
        return new Batch();
    }

    @Override
    public StatBatchBuilder batch() {
        throw new UnsupportedOperationException();
    }

    @Override
    public Optional<Double> getPlayerStat(UUID playerUuid, String gameSlug, String statKey) {
        return Optional.ofNullable(saved.get(key(playerUuid, statKey)));
    }

    @Override
    public Optional<Double> getPlayerStat(UUID playerUuid, String gameSlug, String subgame, String statKey) {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<LeaderboardEntry> getTop(String gameSlug, String statKey, int limit) {
        return statKey.equals("wins") ? top.stream().limit(limit).toList() : List.of();
    }

    @Override
    public List<LeaderboardEntry> getTop(String gameSlug, String subgame, String statKey, int limit) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Optional<String> getDefaultGameSlug() {
        throw new UnsupportedOperationException();
    }

    @Override
    public Optional<Integer> getPlayerRank(UUID playerUuid, String gameSlug, String statKey) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Optional<Integer> getPlayerRank(UUID playerUuid, String gameSlug, String subgame, String statKey) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Collection<GameDescriptor> getRegisteredGames() {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<StatDefinition> getDefinitions(String gameSlug) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<Void> refreshNow() {
        throw new UnsupportedOperationException();
    }

    private final class Batch implements StatBatchBuilder {

        private final Map<String, Double> added = new HashMap<>();
        private boolean applied;

        @Override
        public StatBatchBuilder playerName(UUID playerUuid, String username) {
            names.put(playerUuid, username);
            return this;
        }

        @Override
        public StatBatchBuilder add(UUID playerUuid, String statKey, double delta) {
            added.merge(key(playerUuid, statKey), delta, Double::sum);
            return this;
        }

        @Override
        public StatBatchBuilder add(UUID playerUuid, String subgame, String statKey, double delta) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletableFuture<Boolean> commitAsync() {
            var attempt = new CompletableFuture<Boolean>();
            attempts.add(attempt);
            if (database == Database.WORKING) {
                if (!applied) {
                    added.forEach((key, delta) -> saved.merge(key, delta, Double::sum));
                    applied = true;
                }
                attempt.complete(true);
            } else if (database != Database.SLOW) {
                attempt.complete(false);
            }
            return attempt;
        }

        @Override
        public StatBatchBuilder max(UUID playerUuid, String statKey, double value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public StatBatchBuilder max(UUID playerUuid, String subgame, String statKey, double value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public StatBatchBuilder min(UUID playerUuid, String statKey, double value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public StatBatchBuilder min(UUID playerUuid, String subgame, String statKey, double value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public StatBatchBuilder set(UUID playerUuid, String statKey, double value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public StatBatchBuilder set(UUID playerUuid, String subgame, String statKey, double value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public StatBatchBuilder apply(
                UUID playerUuid,
                String subgame,
                String statKey,
                StatAggregation operation,
                double value) {
            throw new UnsupportedOperationException();
        }
    }
}
