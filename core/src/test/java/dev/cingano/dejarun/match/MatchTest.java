package dev.cingano.dejarun.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.arena.Base;
import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.flag.FlagBody;
import dev.cingano.dejarun.api.ghost.Ghosts;
import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.contact.BoxContact;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.GameEvent;
import dev.cingano.dejarun.fake.FakeFlagRenderer;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.flag.RenderedFlagPlacer;
import dev.cingano.dejarun.ghost.PlayerRecorder;
import dev.cingano.dejarun.match.event.CountdownTicked;
import dev.cingano.dejarun.match.event.FlagTaken;
import dev.cingano.dejarun.match.event.GhostTouched;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.MatchStarted;
import dev.cingano.dejarun.match.event.PointScored;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.match.event.RoundClockTicked;
import dev.cingano.dejarun.match.event.RoundDrawn;
import dev.cingano.dejarun.match.event.RoundStarted;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MatchTest {

    private static final Position FIRST_BASE = new Position(0, 64, 0, -90, 0);
    private static final Position SECOND_BASE = new Position(30, 64, 0, 90, 0);
    private static final Position MIDDLE = new Position(15, 64, 0, 0, 0);
    private static final int COUNTDOWN = 20;
    private static final int PAUSE_AND_COUNTDOWN = 40;

    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final Events events = new Events();
    private final List<GameEvent> published = new ArrayList<>();
    private final List<SpawnedGhosts> spawned = new ArrayList<>();
    private final List<String> flags = new ArrayList<>();
    private final List<Match> ended = new ArrayList<>();
    private final Arena arena = new Arena(
            "corridor",
            "The Corridor",
            FakePlayer.WORLD,
            new Base(FIRST_BASE, 2),
            new Base(SECOND_BASE, 2));
    private Match match;

    @BeforeEach
    void begin() {
        for (Class<? extends GameEvent> type : List.of(
                MatchStarted.class,
                CountdownTicked.class,
                RoundStarted.class,
                RoundClockTicked.class,
                FlagTaken.class,
                GhostTouched.class,
                PointScored.class,
                RoundDrawn.class,
                MatchEnded.class)) {
            events.subscribe(type, published::add);
        }
        var setup = new MatchSetup(
                TestConfigs.game(),
                events,
                new PlayerRecorder(),
                this::spawn,
                new BoxContact(TestConfigs.game().contact()),
                new RenderedFlagPlacer(new FakeFlagRenderer(RecordedFlag::new)));
        match = Match.begin(arena, new Rivals(alice, bob), setup, ended::add);
    }

    @Test
    void playersGetReadyAndStartFromTheirBases() {
        assertTrue(alice.prepared);
        assertTrue(bob.prepared);
        assertEquals(FIRST_BASE, alice.position);
        assertEquals(SECOND_BASE, bob.position);
        assertEquals(new MatchStarted(new Rivals(alice, bob), "The Corridor", 2), published.getFirst());
    }

    @Test
    void runnerIsHeldAtTheBaseDuringTheCountdownButCanLookAround() {
        alice.position = new Position(1, 64, 0.5, 45, 10);

        match.tick();

        assertEquals(new Position(0, 64, 0, 45, 10), alice.position);
    }

    @Test
    void roundStartsAfterTheCountdown() {
        ticks(COUNTDOWN - 1);
        assertEquals(List.of(new CountdownTicked(new Rivals(alice, bob), 1, 1, 0)), of(CountdownTicked.class));
        assertEquals(List.of(), of(RoundStarted.class));

        match.tick();

        assertEquals(List.of(new RoundStarted(new Rivals(alice, bob), 1, 0)), of(RoundStarted.class));
    }

    @Test
    void clockCountsTheSecondsLeftOnceASecond() {
        ticks(COUNTDOWN);
        ticks(40);

        assertEquals(List.of(5, 4, 3), of(RoundClockTicked.class).stream().map(RoundClockTicked::seconds).toList());
    }

    @Test
    void runnerTakesTheFlagInTheBaseOfTheOpponent() {
        ticks(COUNTDOWN);

        moveAndTick(alice, SECOND_BASE);

        assertEquals(List.of(new FlagTaken(alice, bob)), of(FlagTaken.class));
        assertEquals(List.of("ORANGE carried by Alice"), flags);
    }

    @Test
    void bringingTheFlagHomeScoresAPoint() {
        ticks(COUNTDOWN);
        moveAndTick(alice, SECOND_BASE);

        moveAndTick(alice, new Position(1, 64, 1, 0, 0));

        assertEquals(List.of(new PointScored(alice, bob, 1, 0)), of(PointScored.class));
        assertEquals(List.of("ORANGE carried by Alice", "ORANGE at base"), flags);
    }

    @Test
    void comingHomeWithoutTheFlagScoresNothing() {
        ticks(COUNTDOWN);
        moveAndTick(alice, MIDDLE);

        moveAndTick(alice, FIRST_BASE);

        assertEquals(List.of(), of(PointScored.class));
    }

    @Test
    void afterAPointBothRunnersGoBackToTheirBases() {
        ticks(COUNTDOWN);
        bob.position = MIDDLE;

        aliceScores();

        assertEquals(FIRST_BASE, alice.position);
        assertEquals(SECOND_BASE, bob.position);
    }

    @Test
    void runsOfARoundBecomeTheGhostsOfTheOpponentInTheNextRound() {
        ticks(COUNTDOWN);
        bob.position = MIDDLE;

        aliceScores();

        SpawnedGhosts aliceGhosts = spawned.get(2);
        assertEquals(alice, aliceGhosts.viewer());
        assertEquals(Side.SECOND, aliceGhosts.runner());
        assertEquals(DyeColor.LIGHT_BLUE, aliceGhosts.flag());
        assertEquals(List.of(SECOND_BASE, MIDDLE, MIDDLE), positions(aliceGhosts.runs().getFirst()));
    }

    @Test
    void countdownTellsHowManyGhostsAreWaiting() {
        ticks(COUNTDOWN);
        aliceScores();

        ticks(PAUSE_AND_COUNTDOWN);

        assertEquals(new CountdownTicked(new Rivals(alice, bob), 2, 1, 1), of(CountdownTicked.class).getLast());
    }

    @Test
    void ghostsOfTheRoundAreRemovedWhenItEnds() {
        ticks(COUNTDOWN);

        aliceScores();

        assertTrue(spawned.get(0).removed);
        assertTrue(spawned.get(1).removed);
        assertFalse(spawned.get(2).removed);
    }

    @Test
    void touchingAGhostSendsTheRunnerHomeAndTheFlagBack() {
        ticks(COUNTDOWN);
        bob.position = MIDDLE;
        aliceScores();
        ticks(PAUSE_AND_COUNTDOWN);
        moveAndTick(alice, SECOND_BASE);

        moveAndTick(alice, MIDDLE);

        assertEquals(List.of(new GhostTouched(alice, bob, true)), of(GhostTouched.class));
        assertEquals(FIRST_BASE, alice.position);
        assertEquals("ORANGE at base", flags.getLast());
    }

    @Test
    void ghostsDoNotCountInsideABase() {
        ticks(COUNTDOWN);
        aliceScores();
        ticks(PAUSE_AND_COUNTDOWN);

        moveAndTick(alice, SECOND_BASE);

        assertEquals(List.of(), of(GhostTouched.class));
        assertEquals(new FlagTaken(alice, bob), of(FlagTaken.class).getLast());
    }

    @Test
    void roundEndsWithoutAPointWhenTheTimeIsUp() {
        ticks(COUNTDOWN);

        ticks(100);

        assertEquals(List.of(new RoundDrawn(new Rivals(alice, bob), true)), of(RoundDrawn.class));
        assertEquals(List.of(), of(PointScored.class));
    }

    @Test
    void deliveringInTheSameTickScoresNothing() {
        ticks(COUNTDOWN);
        alice.position = SECOND_BASE;
        bob.position = FIRST_BASE;
        match.tick();
        alice.position = FIRST_BASE;
        bob.position = SECOND_BASE;

        match.tick();

        assertEquals(List.of(new RoundDrawn(new Rivals(alice, bob), false)), of(RoundDrawn.class));
        assertEquals(List.of(), of(PointScored.class));
    }

    @Test
    void reachingThePointsToWinEndsTheMatch() {
        ticks(COUNTDOWN);
        aliceScores();
        ticks(PAUSE_AND_COUNTDOWN);

        aliceScores();

        assertEquals(List.of(new MatchEnded("corridor", alice, bob, 2, 0, false)), of(MatchEnded.class));
        assertEquals(List.of(match), ended);
        assertTrue(alice.restored);
        assertTrue(bob.restored);
        assertTrue(flags.containsAll(List.of("LIGHT_BLUE removed", "ORANGE removed")));
    }

    @Test
    void playerWhoLeavesLosesTheMatch() {
        ticks(COUNTDOWN);
        aliceScores();

        match.forfeit(alice);

        assertEquals(List.of(new MatchEnded("corridor", bob, alice, 0, 1, true)), of(MatchEnded.class));
        assertTrue(alice.restored);
        assertTrue(bob.restored);
    }

    @Test
    void cancelledMatchGivesThePlayersBackWithoutAWinner() {
        match.cancel();

        assertTrue(alice.restored);
        assertTrue(bob.restored);
        assertTrue(spawned.getFirst().removed);
        assertEquals(List.of(), of(MatchEnded.class));
        assertEquals(List.of(), ended);
    }

    private void aliceScores() {
        moveAndTick(alice, SECOND_BASE);
        moveAndTick(alice, FIRST_BASE);
    }

    private void moveAndTick(FakePlayer player, Position position) {
        player.position = position;
        match.tick();
    }

    private void ticks(int count) {
        for (var tick = 0; tick < count; tick++) {
            match.tick();
        }
    }

    private <E extends GameEvent> List<E> of(Class<E> type) {
        return published.stream().filter(type::isInstance).map(type::cast).toList();
    }

    private Ghosts spawn(World world, List<Run> runs, Side runner, Player viewer, DyeColor flag) {
        var ghosts = new SpawnedGhosts(List.copyOf(runs), runner, viewer, flag);
        spawned.add(ghosts);
        return ghosts;
    }

    private static List<Position> positions(Run run) {
        return run.steps().stream().map(Step::position).toList();
    }

    private static final class SpawnedGhosts implements Ghosts {

        private final List<Run> runs;
        private final Side runner;
        private final Player viewer;
        private final DyeColor flag;
        private boolean removed;

        SpawnedGhosts(List<Run> runs, Side runner, Player viewer, DyeColor flag) {
            this.runs = runs;
            this.runner = runner;
            this.viewer = viewer;
            this.flag = flag;
        }

        List<Run> runs() {
            return runs;
        }

        Side runner() {
            return runner;
        }

        Player viewer() {
            return viewer;
        }

        DyeColor flag() {
            return flag;
        }

        @Override
        public void show(int tick) {
        }

        @Override
        public void remove() {
            removed = true;
        }
    }

    private final class RecordedFlag implements FlagBody {

        private final DyeColor color;

        RecordedFlag(DyeColor color) {
            this.color = color;
        }

        @Override
        public void carry(Player carrier) {
            flags.add(color + " carried by " + carrier.name());
        }

        @Override
        public void standAtBase() {
            flags.add(color + " at base");
        }

        @Override
        public void remove() {
            flags.add(color + " removed");
        }
    }
}
