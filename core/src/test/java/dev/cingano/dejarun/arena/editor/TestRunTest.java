package dev.cingano.dejarun.arena.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.flag.Flag;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.Title;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.fake.FakePlayer;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TestRunTest {

    private static final Position FIRST = new Position(0.5, 64, 0.5, -90, 0);
    private static final Position SECOND = new Position(30.5, 64, 0.5, 90, 0);
    private static final Position MIDDLE = new Position(15.5, 64, 0.5, 90, 0);
    private static final int COUNTDOWN = 20;
    private static final int MAX_ROUND = 100;

    private final EditorFixture fixture = new EditorFixture(Map.of(
            Message.TEST_RUN_FINISHED_TITLE, "{seconds}.{tenths}",
            Message.TEST_RUN_ON_TIME, "{min}-{max}"));
    private final FakePlayer admin = new FakePlayer("Admin");
    private final Flag flag = fixture.setup.flags().preview(admin, FakePlayer.WORLD, SECOND, DyeColor.ORANGE);
    private TestRun run;

    @BeforeEach
    void start() {
        var arena = ArenaConfig.empty("world").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND);
        run = TestRun.start(admin, FakePlayer.WORLD, arena, flag, fixture.setup);
    }

    @Test
    void administratorWaitsInTheFirstBase() {
        assertEquals(List.of(FIRST), admin.teleports);
    }

    @Test
    void countdownKeepsTheAdministratorInTheFirstBase() {
        admin.position = MIDDLE;

        run.tick();

        assertEquals(FIRST.x(), admin.position.x());
        assertEquals(FIRST.z(), admin.position.z());
    }

    @Test
    void countdownEndsWithTheStart() {
        ticks(COUNTDOWN);

        assertEquals(List.of("TEST_RUN_COUNTDOWN_TITLE", "TEST_RUN_GO_TITLE"), titles());
    }

    @Test
    void flagIsTakenInTheSecondBase() {
        ticks(COUNTDOWN);
        admin.position = SECOND;

        run.tick();

        assertTrue(flag.isCarried());
        assertEquals(List.of("ORANGE carried by Admin"), fixture.flags);
    }

    @Test
    void clockRunsAboveTheHotbar() {
        ticks(COUNTDOWN);
        admin.position = MIDDLE;

        run.tick();

        assertEquals(List.of("TEST_RUN_CLOCK"), admin.actionBars);
    }

    @Test
    void runBackWithTheFlagIsTimedAgainstTheExpectedRound() {
        ticks(COUNTDOWN);

        race(58);

        Title finished = admin.titles.getLast();
        assertEquals("3.0", finished.title());
        assertEquals("2-4", finished.subtitle());
        assertFalse(flag.isCarried());
    }

    @Test
    void runShorterThanExpectedIsTooFast() {
        ticks(COUNTDOWN);

        race(0);

        assertEquals("0.1", admin.titles.getLast().title());
        assertEquals("TEST_RUN_FAST", admin.titles.getLast().subtitle());
    }

    @Test
    void runLongerThanExpectedIsTooSlow() {
        ticks(COUNTDOWN);

        race(88);

        assertEquals("4.5", admin.titles.getLast().title());
        assertEquals("TEST_RUN_SLOW", admin.titles.getLast().subtitle());
    }

    @Test
    void finishedRunIsShownAgainAsAGhost() {
        ticks(COUNTDOWN);
        race(10);

        var over = false;
        while (!over) {
            over = run.tick();
        }

        int steps = fixture.replay.runs.getFirst().steps().size();
        assertEquals(steps, fixture.replay.shown.size());
        assertEquals(steps, fixture.replay.shown.getLast());
        assertTrue(fixture.replay.removed);
    }

    @Test
    void runEndsWhenARoundWould() {
        ticks(COUNTDOWN);
        admin.position = SECOND;
        run.tick();
        admin.position = MIDDLE;

        for (var tick = 2; tick < MAX_ROUND; tick++) {
            assertFalse(run.tick());
        }

        assertTrue(run.tick());
        assertFalse(flag.isCarried());
        assertEquals("TEST_RUN_TIME_UP", admin.received.getLast());
    }

    @Test
    void stoppedRunPutsTheFlagBack() {
        ticks(COUNTDOWN);
        admin.position = SECOND;
        run.tick();

        run.stop();

        assertFalse(flag.isCarried());
    }

    @Test
    void stoppedRunTakesTheGhostAway() {
        ticks(COUNTDOWN);
        race(0);

        run.stop();

        assertTrue(fixture.replay.removed);
    }

    /**
     * Takes the flag, spends {@code ticksAway} ticks in the corridor and brings the flag home, in
     * {@code ticksAway + 2} ticks.
     */
    private void race(int ticksAway) {
        admin.position = SECOND;
        run.tick();
        admin.position = MIDDLE;
        ticks(ticksAway);
        admin.position = FIRST;
        run.tick();
    }

    private void ticks(int count) {
        for (var tick = 0; tick < count; tick++) {
            run.tick();
        }
    }

    private List<String> titles() {
        return admin.titles.stream().map(Title::title).toList();
    }
}
