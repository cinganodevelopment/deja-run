package dev.cingano.dejarun.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.fake.FakeLedger;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestArenas;
import dev.cingano.dejarun.match.event.MatchEnded;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ResultSaverTest {

    private final GameClock clock = new GameClock();
    private final Events events = new Events();
    private final FakeLedger ledger = new FakeLedger();
    private final ResultSaver saver = new ResultSaver(clock, events, ledger);
    private final List<ResultsSaved> saved = new ArrayList<>();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final MatchEnded north = new MatchEnded(TestArenas.corridor("north"), alice, bob, 5, 2, 60, false);
    private final MatchEnded south = new MatchEnded(TestArenas.corridor("south"), bob, alice, 5, 0, 60, true);

    @BeforeEach
    void start() {
        events.subscribe(ResultsSaved.class, saved::add);
        saver.start();
    }

    @Test
    void everyMatchGoesInTheLedger() {
        events.publish(north);
        events.publish(south);

        assertEquals(Set.of(north, south), ledger.recorded.keySet());
    }

    @Test
    void arenaIsAnnouncedOnceItsResultsAreSaved() {
        events.publish(north);
        events.publish(south);
        clock.tick();
        assertEquals(List.of(), saved);

        ledger.recorded.get(south).complete(null);
        clock.tick();
        clock.tick();

        assertEquals(List.of(new ResultsSaved("south")), saved);
    }

    @Test
    void isSavingUntilEveryResultIsSaved() {
        assertFalse(saver.isSaving());

        events.publish(north);
        clock.tick();
        assertTrue(saver.isSaving());
        ledger.recorded.get(north).complete(null);
        clock.tick();

        assertFalse(saver.isSaving());
    }
}
