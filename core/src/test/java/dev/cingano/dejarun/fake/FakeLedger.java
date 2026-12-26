package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.stats.Ledger;
import dev.cingano.dejarun.stats.Results;
import dev.cingano.dejarun.stats.Standing;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;

/**
 * Results that a test writes down, and matches that stay unsaved until the test says so.
 */
public final class FakeLedger implements Ledger {

    public final Map<UUID, Results> results = new HashMap<>();
    public final List<Standing> standings = new ArrayList<>();
    public final Map<MatchEnded, CompletableFuture<Void>> recorded = new HashMap<>();

    @Override
    public Future<?> record(MatchEnded match) {
        return recorded.computeIfAbsent(match, unsaved -> new CompletableFuture<>());
    }

    @Override
    public Optional<Results> find(UUID player) {
        return Optional.ofNullable(results.get(player));
    }

    @Override
    public List<Standing> top(int size) {
        return standings.stream().limit(size).toList();
    }
}
