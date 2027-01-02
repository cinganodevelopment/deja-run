package dev.cingano.dejarun.console;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.fake.FakeConsole;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestArenas;
import dev.cingano.dejarun.fake.TestMessages;
import dev.cingano.dejarun.match.event.FlagTaken;
import dev.cingano.dejarun.match.event.GhostTouched;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.MatchStarted;
import dev.cingano.dejarun.match.event.PointScored;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.match.event.RoundDrawn;
import dev.cingano.dejarun.match.event.RoundStarted;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MatchLogTest {

    private static final Arena TUNNEL = TestArenas.corridor("tunnel");

    private final Events events = new Events();
    private final FakeConsole console = new FakeConsole();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final Rivals rivals = new Rivals(alice, bob);

    @BeforeEach
    void start() {
        var messages = TestMessages.create(Map.of(
                Message.LOG_MATCH_STARTED, "{first} vs {second} in {arena}",
                Message.LOG_ROUND_STARTED, "{first} vs {second}: round {round}, ghosts {ghosts}",
                Message.LOG_FLAG_TAKEN, "{player} took the flag of {opponent}",
                Message.LOG_GHOST_TOUCHED, "{player} touched {opponent}",
                Message.LOG_FLAG_LOST, "{player} touched {opponent} with the flag",
                Message.LOG_POINT_SCORED, "{player} scored against {opponent} {points}-{opponent-points}",
                Message.LOG_TIME_UP, "{first} vs {second}: time up",
                Message.LOG_TIE, "{first} vs {second}: tie",
                Message.LOG_PLAYER_LEFT, "{player} left {opponent}",
                Message.LOG_MATCH_WON, "{player} beat {opponent} {points}-{opponent-points} in {arena}, {seconds} s"));
        new MatchLog(events, messages, console).start();
    }

    @Test
    void matchIsToldFromTheStartToTheWinner() {
        events.publish(new MatchStarted(rivals, TUNNEL, 1));
        events.publish(new RoundStarted(rivals, 1, 0));
        events.publish(new FlagTaken(bob, alice));
        events.publish(new PointScored(bob, alice, 1, 0));
        events.publish(new MatchEnded(TUNNEL, bob, alice, 1, 0, 14, false));

        assertEquals(
                List.of(
                        "Alice vs Bob in tunnel",
                        "Alice vs Bob: round 1, ghosts 0",
                        "Bob took the flag of Alice",
                        "Bob scored against Alice 1-0",
                        "Bob beat Alice 1-0 in tunnel, 14 s"),
                console.received);
    }

    @Test
    void touchingAGhostTellsIfTheFlagWasLost() {
        events.publish(new GhostTouched(alice, bob, false));
        events.publish(new GhostTouched(alice, bob, true));

        assertEquals(List.of("Alice touched Bob", "Alice touched Bob with the flag"), console.received);
    }

    @Test
    void roundWithoutAPointTellsWhy() {
        events.publish(new RoundDrawn(rivals, true));
        events.publish(new RoundDrawn(rivals, false));

        assertEquals(List.of("Alice vs Bob: time up", "Alice vs Bob: tie"), console.received);
    }

    @Test
    void forfeitTellsWhoLeftBeforeTheWinner() {
        events.publish(new MatchEnded(TUNNEL, alice, bob, 0, 2, 40, true));

        assertEquals(List.of("Bob left Alice", "Alice beat Bob 0-2 in tunnel, 40 s"), console.received);
    }
}
