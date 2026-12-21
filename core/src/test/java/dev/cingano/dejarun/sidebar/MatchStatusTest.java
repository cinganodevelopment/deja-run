package dev.cingano.dejarun.sidebar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.match.event.Rivals;
import java.util.List;
import org.junit.jupiter.api.Test;

class MatchStatusTest {

    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final MatchStatus status = new MatchStatus(new Rivals(alice, bob), "tunnel", 5);

    @Test
    void eachPlayerSeesTheScoreFromTheirSide() {
        status.scored(bob, 2, 1);

        assertEquals(1, status.values(alice).get("points"));
        assertEquals(2, status.values(alice).get("opponent-points"));
        assertEquals("Bob", status.values(alice).get("opponent"));
        assertEquals(2, status.values(bob).get("points"));
        assertEquals("Alice", status.values(bob).get("opponent"));
    }

    @Test
    void firstAndSecondAreTheSameForBothPlayers() {
        status.scored(bob, 2, 1);

        for (FakePlayer viewer : List.of(alice, bob)) {
            assertEquals("Alice", status.values(viewer).get("first"));
            assertEquals(1, status.values(viewer).get("first-points"));
            assertEquals(2, status.values(viewer).get("second-points"));
        }
    }

    @Test
    void eachPlayerHasTheColorOfTheirSide() {
        assertEquals(Message.SIDEBAR_FIRST_COLOR, status.texts(alice).get("color"));
        assertEquals(Message.SIDEBAR_SECOND_COLOR, status.texts(alice).get("opponent-color"));
        assertEquals(Message.SIDEBAR_SECOND_COLOR, status.texts(bob).get("color"));
    }

    @Test
    void carrierHasToBringTheFlagHomeWhileTheOpponentSeesTheirFlagStolen() {
        status.flagTaken(alice);

        assertEquals(Message.SIDEBAR_GOAL_BRING, status.texts(alice).get("goal"));
        assertEquals(Message.SIDEBAR_FLAG_HOME, status.texts(alice).get("flag"));
        assertEquals(Message.SIDEBAR_GOAL_TAKE, status.texts(bob).get("goal"));
        assertEquals(Message.SIDEBAR_FLAG_STOLEN, status.texts(bob).get("flag"));
    }

    @Test
    void flagLostOnAGhostIsBackHome() {
        status.flagTaken(alice);

        status.flagLost(alice);

        assertEquals(Message.SIDEBAR_GOAL_TAKE, status.texts(alice).get("goal"));
        assertEquals(Message.SIDEBAR_FLAG_HOME, status.texts(bob).get("flag"));
    }

    @Test
    void matchGoesFromCountdownToRoundToPause() {
        assertEquals(Phase.COUNTDOWN, status.phase());

        status.clock(30);
        assertEquals(Phase.ROUND, status.phase());

        status.scored(alice, 1, 0);
        assertEquals(Phase.PAUSE, status.phase());

        status.countdown(2, 1, 30);
        assertEquals(Phase.COUNTDOWN, status.phase());
    }

    @Test
    void countdownShowsTheNewRoundWithItsWholeTimeAndTheFlagsAtHome() {
        status.flagTaken(alice);
        status.clock(4);

        status.countdown(3, 2, 30);

        assertEquals(3, status.values(bob).get("round"));
        assertEquals(2, status.values(bob).get("ghosts"));
        assertEquals(30, status.values(bob).get("seconds"));
        assertEquals(Message.SIDEBAR_FLAG_HOME, status.texts(bob).get("flag"));
    }
}
