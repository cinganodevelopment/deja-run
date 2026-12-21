package dev.cingano.dejarun.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.config.StatsConfig.PlayerStats;
import dev.cingano.dejarun.fake.FakeDataFiles;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.stats.Ledger.Line;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LedgerTest {

    private final FakeDataFiles files = new FakeDataFiles();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final FakePlayer carol = new FakePlayer("Carol");

    @Test
    void matchCountsForBothPlayers() {
        var ledger = Ledger.load(files);

        ledger.record(new MatchEnded(alice, bob, 5, 3, false));

        assertEquals(Optional.of(new Line(alice.id(), new PlayerStats("Alice", 1, 1, 5))), ledger.find(alice.id()));
        assertEquals(Optional.of(new Line(bob.id(), new PlayerStats("Bob", 1, 0, 3))), ledger.find(bob.id()));
    }

    @Test
    void namesAreThoseOfEveryPlayerWhoPlayed() {
        var ledger = Ledger.load(files);

        ledger.record(new MatchEnded(alice, bob, 5, 3, false));

        assertEquals(Set.of("Alice", "Bob"), Set.copyOf(ledger.names()));
    }

    @Test
    void resultsAreSavedAndReadBack() {
        Ledger.load(files).record(new MatchEnded(alice, bob, 5, 3, false));

        Optional<Line> bobs = Ledger.load(files).find("bob");

        assertEquals(Optional.of(new Line(bob.id(), new PlayerStats("Bob", 1, 0, 3))), bobs);
    }

    @Test
    void leaderboardRanksByWinsThenPoints() {
        var ledger = Ledger.load(files);
        ledger.record(new MatchEnded(alice, bob, 5, 4, false));
        ledger.record(new MatchEnded(carol, bob, 5, 0, false));
        ledger.record(new MatchEnded(carol, alice, 5, 1, false));

        List<String> names = ledger.top(2).stream().map(line -> line.stats().name()).toList();

        assertEquals(List.of("Carol", "Alice"), names);
    }
}
