package dev.cingano.dejarun.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.arena.Arenas;
import dev.cingano.dejarun.api.arena.Base;
import dev.cingano.dejarun.api.flag.FlagBody;
import dev.cingano.dejarun.api.ghost.Ghosts;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.contact.BoxContact;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.fake.FakeFlagRenderer;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.fake.TestMessages;
import dev.cingano.dejarun.flag.RenderedFlagPlacer;
import dev.cingano.dejarun.ghost.PlayerRecorder;
import dev.cingano.dejarun.match.event.MatchEnded;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MatchRegistryTest {

    private final GameClock clock = new GameClock();
    private final Events events = new Events();
    private final Commands commands = new Commands(TestMessages.create());
    private final OneArena arenas = new OneArena();
    private final List<MatchEnded> ended = new ArrayList<>();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final FakePlayer carol = new FakePlayer("Carol");
    private final MatchRegistry matches = new MatchRegistry(
            clock,
            events,
            commands,
            TestMessages.create(),
            arenas,
            new MatchSetup(
                    TestConfigs.game(),
                    events,
                    new PlayerRecorder(),
                    (world, runs, runner, viewer, flag) -> new NoGhosts(),
                    new BoxContact(TestConfigs.game().contact()),
                    new RenderedFlagPlacer(new FakeFlagRenderer(color -> new NoFlag()))));

    @BeforeEach
    void start() {
        matches.start();
        events.subscribe(MatchEnded.class, ended::add);
    }

    @Test
    void matchTakesAnArenaAndItsPlayers() {
        assertTrue(matches.play(alice, bob));

        assertTrue(matches.isPlaying(alice));
        assertTrue(matches.isPlaying(bob));
        assertFalse(matches.isPlaying(carol));
        assertTrue(arenas.taken);
    }

    @Test
    void noMatchStartsWithoutAFreeArena() {
        matches.play(alice, bob);

        assertFalse(matches.play(carol, new FakePlayer("Dave")));
        assertFalse(matches.isPlaying(carol));
    }

    @Test
    void matchMovesOnWithTheClock() {
        matches.play(alice, bob);
        alice.position = new Position(5, 64, 0, 0, 0);

        clock.tick();

        assertEquals(new Position(0, 64, 0, 0, 0), alice.position);
    }

    @Test
    void playerWhoLeavesTheServerLosesTheMatch() {
        matches.play(alice, bob);

        events.publish(new PlayerLeft(bob));

        assertEquals(List.of(new MatchEnded(alice, bob, 0, 0, true)), ended);
        assertFalse(matches.isPlaying(alice));
        assertFalse(arenas.taken);
    }

    @Test
    void abandonGivesTheMatchToTheOpponent() {
        matches.play(alice, bob);

        commands.dispatch(alice, List.of("abbandona"));

        assertEquals(List.of(new MatchEnded(bob, alice, 0, 0, true)), ended);
    }

    @Test
    void playerNotInAMatchCannotAbandon() {
        commands.dispatch(carol, List.of("abbandona"));

        assertEquals(List.of("MATCH_NOT_PLAYING"), carol.received);
    }

    @Test
    void stopEndsEveryMatchAndGivesThePlayersBack() {
        matches.play(alice, bob);

        matches.stop();

        assertTrue(alice.restored);
        assertTrue(bob.restored);
        assertTrue(matches.isEmpty());
        assertFalse(arenas.taken);
        assertEquals(List.of(), ended);
    }

    private static final class OneArena implements Arenas {

        private final Arena arena = new Arena(
                "corridoio",
                FakePlayer.WORLD,
                new Base(new Position(0, 64, 0, 0, 0), 2),
                new Base(new Position(30, 64, 0, 0, 0), 2));
        private boolean taken;

        @Override
        public Optional<Arena> reserve() {
            if (taken) {
                return Optional.empty();
            }
            taken = true;
            return Optional.of(arena);
        }

        @Override
        public void release(Arena released) {
            taken = false;
        }
    }

    private static final class NoGhosts implements Ghosts {

        @Override
        public void show(int tick) {
        }

        @Override
        public void remove() {
        }
    }

    private static final class NoFlag implements FlagBody {

        @Override
        public void carry(Player carrier) {
        }

        @Override
        public void standAtBase() {
        }

        @Override
        public void remove() {
        }
    }
}
