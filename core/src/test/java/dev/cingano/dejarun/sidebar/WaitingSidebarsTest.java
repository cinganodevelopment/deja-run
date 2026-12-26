package dev.cingano.dejarun.sidebar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.sidebar.Sidebar;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestMessages;
import dev.cingano.dejarun.lobby.event.StartTicked;
import dev.cingano.dejarun.lobby.event.WaitingOver;
import dev.cingano.dejarun.lobby.event.WaitingTicked;
import dev.cingano.dejarun.lobby.event.WaitingTicked.Need;
import dev.cingano.dejarun.match.event.Rivals;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WaitingSidebarsTest {

    private final Events events = new Events();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final Map<Player, ShownSidebar> shown = new HashMap<>();
    private WaitingSidebars sidebars;

    @BeforeEach
    void start() {
        var messages = TestMessages.create(Map.of(
                Message.SIDEBAR_WAITING_LINES, "{player}\n{status}\n{matches} matches\nTo {points-to-win}",
                Message.SIDEBAR_STARTING_LINES, "{player} against {opponent}\n{arena} in {seconds} s"));
        sidebars = new WaitingSidebars(events, messages, this::show, 5);
        sidebars.start();
    }

    @Test
    void whoIsWaitingSeesWhatFor() {
        events.publish(new WaitingTicked(alice, Need.OPPONENT, 3));
        assertEquals("SIDEBAR_WAITING_TITLE", shown.get(alice).title);
        assertEquals(
                List.of("Alice", "SIDEBAR_WAITING_FOR_OPPONENT", "3 matches", "To 5"),
                shown.get(alice).lines);

        events.publish(new WaitingTicked(alice, Need.PARTY, 3));
        assertEquals("SIDEBAR_WAITING_FOR_PARTY", shown.get(alice).lines.get(1));

        events.publish(new WaitingTicked(alice, Need.ARENA, 4));
        assertEquals("SIDEBAR_WAITING_FOR_ARENA", shown.get(alice).lines.get(1));

        events.publish(new WaitingTicked(alice, Need.SETUP, 4));
        assertEquals("SIDEBAR_WAITING_FOR_SETUP", shown.get(alice).lines.get(1));
    }

    @Test
    void countdownShowsTheOpponentToBoth() {
        events.publish(new WaitingTicked(alice, Need.OPPONENT, 0));
        ShownSidebar waiting = shown.get(alice);

        events.publish(new StartTicked(new Rivals(alice, bob), "tunnel", 7));

        assertEquals("SIDEBAR_STARTING_TITLE", waiting.title);
        assertEquals(List.of("Alice against Bob", "tunnel in 7 s"), waiting.lines);
        assertEquals(List.of("Bob against Alice", "tunnel in 7 s"), shown.get(bob).lines);
    }

    @Test
    void sidebarGoesAwayWithTheWait() {
        events.publish(new WaitingTicked(alice, Need.OPPONENT, 0));
        events.publish(new WaitingTicked(bob, Need.OPPONENT, 0));

        events.publish(new WaitingOver(alice));

        assertTrue(shown.get(alice).removed);
        assertFalse(shown.get(bob).removed);
    }

    @Test
    void stoppingTakesEverySidebarAway() {
        events.publish(new WaitingTicked(alice, Need.OPPONENT, 0));

        sidebars.stop();

        assertTrue(shown.get(alice).removed);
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
