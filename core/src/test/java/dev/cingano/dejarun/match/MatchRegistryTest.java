package dev.cingano.dejarun.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.arena.Base;
import dev.cingano.dejarun.api.flag.FlagBody;
import dev.cingano.dejarun.api.ghost.Ghosts;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.contact.BoxContact;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.fake.FakeFlagRenderer;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.flag.RenderedFlagPlacer;
import dev.cingano.dejarun.ghost.PlayerRecorder;
import dev.cingano.dejarun.match.event.MatchEnded;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MatchRegistryTest {

    private static final Arena CORRIDOR = corridor("corridor", 0);
    private static final Arena TUNNEL = corridor("tunnel", 100);

    private final GameClock clock = new GameClock();
    private final Events events = new Events();
    private final List<MatchEnded> ended = new ArrayList<>();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final FakePlayer carol = new FakePlayer("Carol");
    private final MatchRegistry matches = new MatchRegistry(
            clock,
            events,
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
    void playersOfAMatchArePlaying() {
        matches.play(CORRIDOR, alice, bob);

        assertTrue(matches.isPlaying(alice));
        assertTrue(matches.isPlaying(bob));
        assertFalse(matches.isPlaying(carol));
    }

    @Test
    void matchesInDifferentArenasGoOnTogether() {
        var dave = new FakePlayer("Dave");
        matches.play(CORRIDOR, alice, bob);
        matches.play(TUNNEL, carol, dave);

        matches.leave(alice);

        assertFalse(matches.isPlaying(bob));
        assertTrue(matches.isPlaying(carol));
        assertTrue(matches.isPlaying(dave));
    }

    @Test
    void matchMovesOnWithTheClock() {
        matches.play(CORRIDOR, alice, bob);
        alice.position = new Position(5, 64, 0, 0, 0);

        clock.tick();

        assertEquals(new Position(0, 64, 0, 0, 0), alice.position);
    }

    @Test
    void playerWhoLeavesTheServerLosesTheMatch() {
        matches.play(CORRIDOR, alice, bob);

        events.publish(new PlayerLeft(bob));

        assertEquals(List.of(new MatchEnded(CORRIDOR, alice, bob, 0, 0, 0, true)), ended);
        assertFalse(matches.isPlaying(alice));
    }

    @Test
    void leavingGivesTheMatchToTheOpponent() {
        matches.play(CORRIDOR, alice, bob);

        matches.leave(alice);

        assertEquals(List.of(new MatchEnded(CORRIDOR, bob, alice, 0, 0, 0, true)), ended);
    }

    @Test
    void whoIsNotPlayingHasNoMatchToLeave() {
        matches.play(CORRIDOR, alice, bob);

        matches.leave(carol);

        assertEquals(List.of(), ended);
        assertTrue(matches.isPlaying(alice));
    }

    @Test
    void stopEndsEveryMatchAndGivesThePlayersBack() {
        matches.play(CORRIDOR, alice, bob);

        matches.stop();

        assertTrue(alice.restored);
        assertTrue(bob.restored);
        assertTrue(matches.isEmpty());
        assertEquals(List.of(), ended);
    }

    private static Arena corridor(String name, double z) {
        return new Arena(
                name,
                name,
                FakePlayer.WORLD,
                new Base(new Position(0, 64, z, 0, 0), 2),
                new Base(new Position(30, 64, z, 0, 0), 2));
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
