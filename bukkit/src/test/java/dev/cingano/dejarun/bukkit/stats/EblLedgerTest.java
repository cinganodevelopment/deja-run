package dev.cingano.dejarun.bukkit.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.bukkit.stats.FakeStats.Database;
import dev.cingano.dejarun.config.GameConfig.LedgerSettings;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.stats.Results;
import dev.cingano.dejarun.stats.Standing;
import it.eblcraft.stats.api.LeaderboardEntry;
import it.eblcraft.stats.api.ServerRole;
import it.eblcraft.stats.api.StatDefinition;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class EblLedgerTest {

    private static final Logger LOGGER = Logger.getAnonymousLogger();
    private static final UUID ALICE = UUID.randomUUID();
    private static final UUID BOB = UUID.randomUUID();
    private static final UUID MATCH = UUID.randomUUID();
    private static final MatchEnded ALICE_WINS = new MatchEnded(
            new Arena("north", "north", null, null, null),
            player(ALICE, "Alice"),
            player(BOB, "Bob"),
            5,
            3,
            98,
            false);

    static {
        LOGGER.setUseParentHandlers(false);
    }

    private final List<Runnable> later = new ArrayList<>();
    private final AtomicInteger unsaved = new AtomicInteger();
    private FakeStats stats = new FakeStats(ServerRole.MINIGAME, "deja-run");

    @Test
    void gameIsRegisteredWithItsStatistics() {
        open();

        assertEquals("deja-run", stats.registered.gameSlug());
        assertEquals("Déjà Run", stats.registered.displayName());
        assertEquals("Steal the flag", stats.registered.description());
        assertEquals("CLOCK", stats.registered.iconMaterial());
        assertEquals(
                List.of("wins", "games_played", "points"),
                stats.registered.stats().stream().map(StatDefinition::statKey).toList());
    }

    @Test
    void matchCountsForBothPlayersAndTheWinOnlyForTheWinner() {
        Future<?> saved = open().record(ALICE_WINS);

        assertTrue(saved.isDone());
        assertEquals(
                Map.of(
                        FakeStats.key(ALICE, "games_played"), 1.0,
                        FakeStats.key(ALICE, "wins"), 1.0,
                        FakeStats.key(ALICE, "points"), 5.0,
                        FakeStats.key(BOB, "games_played"), 1.0,
                        FakeStats.key(BOB, "points"), 3.0),
                stats.saved);
        assertEquals(Map.of(ALICE, "Alice", BOB, "Bob"), stats.names);
        assertEquals(List.of(MATCH), stats.matches);
    }

    @Test
    void resultsAreCommittedAgainUntilTheDatabaseConfirmsThem() {
        EblLedger ledger = open();
        stats.database = Database.FAILING;

        Future<?> saved = ledger.record(ALICE_WINS);
        retry();
        assertFalse(saved.isDone());
        stats.database = Database.WORKING;
        retry();

        assertTrue(saved.isDone());
        assertEquals(List.of(MATCH), stats.matches);
        assertEquals(1.0, stats.saved.get(FakeStats.key(ALICE, "wins")));
        assertEquals(0, unsaved.get());
    }

    @Test
    void slowDatabaseIsWaitedForWithoutCommittingAgain() {
        EblLedger ledger = open();
        stats.database = Database.SLOW;

        Future<?> saved = ledger.record(ALICE_WINS);
        retry();
        retry();
        assertFalse(saved.isDone());
        assertEquals(1, stats.attempts.size());
        stats.attempts.getFirst().complete(true);

        assertTrue(saved.isDone());
    }

    @Test
    void nothingIsLeftToRetryOnceTheResultsAreSaved() {
        open().record(ALICE_WINS);

        retry();

        assertEquals(List.of(), later);
        assertEquals(1, stats.attempts.size());
    }

    @Test
    void reloadLeavesTheUnconfirmedResultsToTheSpool() {
        EblLedger ledger = open();
        stats.database = Database.FAILING;
        Future<?> saved = ledger.record(ALICE_WINS);

        stats = new FakeStats(ServerRole.MINIGAME, "deja-run");
        retry();

        assertTrue(saved.isDone());
        assertEquals(List.of(), stats.matches);
        assertEquals(1, unsaved.get());
    }

    @Test
    void resultsWaitForADatabaseWhenThereIsNone() {
        stats.database = Database.MISSING;
        Future<?> saved = open().record(ALICE_WINS);
        retry();
        assertFalse(saved.isDone());
        assertEquals(List.of(), stats.matches);

        stats = new FakeStats(ServerRole.MINIGAME, "deja-run");
        retry();
        retry();

        assertTrue(saved.isDone());
        assertEquals(List.of(MATCH), stats.matches);
    }

    @Test
    void onlyMinigamesSaveResults() {
        stats = new FakeStats(ServerRole.STAGING, "deja-run");

        Future<?> saved = open().record(ALICE_WINS);

        assertTrue(saved.isDone());
        assertNull(stats.registered);
        assertEquals(List.of(), stats.matches);
        assertEquals(1, unsaved.get());
    }

    @Test
    void serverWithoutAGameHasNoResults() {
        stats = new FakeStats(ServerRole.MINIGAME, null);
        EblLedger ledger = open();

        assertTrue(ledger.record(ALICE_WINS).isDone());
        assertEquals(Optional.empty(), ledger.find(ALICE));
        assertEquals(List.of(), ledger.top(10));
    }

    @Test
    void resultsOfAPlayerAreTheirSums() {
        EblLedger ledger = open();
        ledger.record(ALICE_WINS);
        ledger.record(ALICE_WINS);

        assertEquals(Optional.of(new Results(2, 2, 10)), ledger.find(ALICE));
        assertEquals(Optional.of(new Results(2, 0, 6)), ledger.find(BOB));
        assertEquals(Optional.empty(), ledger.find(UUID.randomUUID()));
    }

    @Test
    void leaderboardIsTheOneOfTheWins() {
        stats.top.add(new LeaderboardEntry(1, BOB, "Bob", 4, "4"));
        stats.top.add(new LeaderboardEntry(2, ALICE, "Alice", 3, "3"));

        EblLedger ledger = open();

        assertEquals(List.of(new Standing(BOB, "Bob", 4), new Standing(ALICE, "Alice", 3)), ledger.top(10));
        assertEquals(List.of(new Standing(BOB, "Bob", 4)), ledger.top(1));
    }

    private EblLedger open() {
        var settings = new LedgerSettings("Déjà Run", "Steal the flag", "CLOCK", "Played", "Won", "Points", 200);
        return EblLedger.open(
                () -> stats,
                settings,
                arena -> Optional.of(MATCH),
                unsaved::incrementAndGet,
                later::add,
                LOGGER);
    }

    private void retry() {
        List<Runnable> tasks = List.copyOf(later);
        later.clear();
        tasks.forEach(Runnable::run);
    }

    private static Player player(UUID id, String name) {
        Map<String, Object> answers = Map.of("id", id, "name", name);
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (proxy, method, args) -> answers.get(method.getName()));
    }
}
