package dev.cingano.dejarun.sidebar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.sidebar.Sidebar;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestArenas;
import dev.cingano.dejarun.fake.TestMessages;
import dev.cingano.dejarun.match.event.CountdownTicked;
import dev.cingano.dejarun.match.event.FlagTaken;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.MatchStarted;
import dev.cingano.dejarun.match.event.PointScored;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.match.event.RoundClockTicked;
import dev.cingano.dejarun.match.event.RoundDrawn;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MatchSidebarsTest {

    private static final String LINES =
            "{color}{player} {points}-{opponent-points}\nRound {round}, {seconds} s\n{flag}";

    private final Events events = new Events();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final Rivals rivals = new Rivals(alice, bob);
    private final Map<Player, ShownSidebar> shown = new HashMap<>();
    private MatchSidebars sidebars;

    @BeforeEach
    void startMatch() {
        var messages = TestMessages.create(Map.of(
                Message.SIDEBAR_COUNTDOWN_TITLE, "Starting in {arena}",
                Message.SIDEBAR_COUNTDOWN_LINES, LINES,
                Message.SIDEBAR_ROUND_TITLE, "Running in {arena}",
                Message.SIDEBAR_ROUND_LINES, LINES,
                Message.SIDEBAR_PAUSE_TITLE, "Pause in {arena}",
                Message.SIDEBAR_PAUSE_LINES, LINES,
                Message.SIDEBAR_FIRST_COLOR, "[blue]",
                Message.SIDEBAR_SECOND_COLOR, "[orange]",
                Message.SIDEBAR_FLAG_STOLEN, "taken by {opponent}"));
        sidebars = new MatchSidebars(events, messages, this::show, 30);
        sidebars.start();
        events.publish(new MatchStarted(rivals, TestArenas.corridor("tunnel"), 5));
    }

    @Test
    void bothPlayersGetASidebarOfTheirOwnWhenTheMatchStarts() {
        assertEquals("Starting in tunnel", shown.get(alice).title);
        assertEquals("[blue]Alice 0-0", shown.get(alice).lines.getFirst());
        assertEquals("[orange]Bob 0-0", shown.get(bob).lines.getFirst());
    }

    @Test
    void sidebarFollowsTheRoundAndItsClock() {
        events.publish(new CountdownTicked(rivals, 2, 3, 1));
        assertEquals("Round 2, 30 s", shown.get(alice).lines.get(1));

        events.publish(new RoundClockTicked(rivals, 1, 0, 17));
        assertEquals("Round 2, 17 s", shown.get(alice).lines.get(1));
    }

    @Test
    void countdownRoundAndPauseEachHaveTheirOwnSidebar() {
        events.publish(new CountdownTicked(rivals, 1, 1, 0));
        assertEquals("Starting in tunnel", shown.get(bob).title);

        events.publish(new RoundClockTicked(rivals, 0, 0, 30));
        assertEquals("Running in tunnel", shown.get(bob).title);

        events.publish(new RoundDrawn(rivals, true));
        assertEquals("Pause in tunnel", shown.get(bob).title);

        events.publish(new CountdownTicked(rivals, 2, 1, 1));
        assertEquals("Starting in tunnel", shown.get(bob).title);
    }

    @Test
    void textsCanTellWhoDidWhat() {
        events.publish(new FlagTaken(alice, bob));

        assertEquals("taken by Alice", shown.get(bob).lines.get(2));
        assertEquals("SIDEBAR_FLAG_HOME", shown.get(alice).lines.get(2));
    }

    @Test
    void pointChangesTheScoreOfBoth() {
        events.publish(new PointScored(bob, alice, 1, 0));

        assertEquals("[blue]Alice 0-1", shown.get(alice).lines.getFirst());
        assertEquals("[orange]Bob 1-0", shown.get(bob).lines.getFirst());
    }

    @Test
    void sidebarsGoAwayWhenTheMatchEnds() {
        events.publish(new MatchEnded(TestArenas.corridor("tunnel"), bob, alice, 5, 3, 60, false));

        assertTrue(shown.get(alice).removed);
        assertTrue(shown.get(bob).removed);
    }

    @Test
    void stoppingTakesEverySidebarAway() {
        sidebars.stop();

        assertTrue(shown.get(alice).removed);
        assertTrue(shown.get(bob).removed);
    }

    private Sidebar show(Player viewer) {
        var sidebar = new ShownSidebar();
        shown.put(viewer, sidebar);
        return sidebar;
    }

    private static final class ShownSidebar implements Sidebar {

        private String title;
        private List<String> lines;
        private boolean removed;

        @Override
        public void update(String newTitle, List<String> newLines) {
            title = newTitle;
            lines = newLines;
        }

        @Override
        public void remove() {
            removed = true;
        }
    }
}
