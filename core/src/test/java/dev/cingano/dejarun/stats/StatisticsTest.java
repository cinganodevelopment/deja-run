package dev.cingano.dejarun.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.fake.FakeConsole;
import dev.cingano.dejarun.fake.FakeDataFiles;
import dev.cingano.dejarun.fake.FakeMenus;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.fake.TestMessages;
import dev.cingano.dejarun.match.event.MatchEnded;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StatisticsTest {

    private final Events events = new Events();
    private final Commands commands = new Commands(TestMessages.create());
    private final FakeMenus menus = new FakeMenus();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final FakeConsole console = new FakeConsole();

    @BeforeEach
    void start() {
        var messages = TestMessages.create(Map.of(
                Message.MENU_STATS_TITLE, "{player}",
                Message.MENU_STATS_PLAYED, "partite {played}",
                Message.MENU_STATS_WON, "vinte {won}",
                Message.MENU_STATS_POINTS, "punti {points}",
                Message.MENU_LEADERBOARD_ENTRY, "{rank}. {player}"));
        var ledger = Ledger.load(new FakeDataFiles());
        new Statistics(events, commands, messages, ledger, 10, menus, TestConfigs.game().menu()).start();
    }

    @Test
    void playerSeesTheirResultsInAMenuWithTheirHead() {
        events.publish(new MatchEnded(alice, bob, 5, 2, false));

        commands.dispatch(alice, List.of("statistiche"));

        assertEquals("Alice", menus.last().title());
        assertEquals(List.of("MENU_STATS_PLAYER", "partite 1", "vinte 1", "punti 5"), menus.labels());
        assertEquals(new Icon.Head(alice.id()), menus.last().buttons().getFirst().icon());
    }

    @Test
    void resultsCannotBePressed() {
        events.publish(new MatchEnded(alice, bob, 5, 2, false));

        commands.dispatch(alice, List.of("statistiche", "bob"));

        assertTrue(menus.last().buttons().stream().map(Button::action).allMatch(Optional::isEmpty));
    }

    @Test
    void consoleSeesTheResultsInTheChat() {
        events.publish(new MatchEnded(alice, bob, 5, 2, false));

        commands.dispatch(console, List.of("statistiche", "Alice"));

        assertEquals(List.of("STATS_PLAYER"), console.received);
        assertTrue(menus.opened.isEmpty());
    }

    @Test
    void namesOfWhoPlayedAreSuggested() {
        events.publish(new MatchEnded(alice, bob, 5, 2, false));

        assertEquals(List.of("Alice", "Bob"), commands.complete(alice, List.of("statistiche", "")));
    }

    @Test
    void playerWithoutMatchesHasNoStatistics() {
        commands.dispatch(alice, List.of("statistiche", "Carol"));

        assertEquals(List.of("STATS_NONE"), alice.received);
        assertTrue(menus.opened.isEmpty());
    }

    @Test
    void leaderboardShowsTheHeadsOfTheBestPlayersInOrder() {
        events.publish(new MatchEnded(alice, bob, 5, 2, false));

        commands.dispatch(alice, List.of("classifica"));

        assertEquals(List.of("1. Alice", "2. Bob"), menus.labels());
        assertEquals(new Icon.Head(bob.id()), menus.last().buttons().getLast().icon());
    }

    @Test
    void headInTheLeaderboardOpensTheResultsOfItsPlayer() {
        events.publish(new MatchEnded(alice, bob, 5, 2, false));
        commands.dispatch(alice, List.of("classifica"));

        menus.press("2. Bob");

        assertEquals("Bob", menus.last().title());
    }

    @Test
    void consoleSeesTheLeaderboardInTheChat() {
        events.publish(new MatchEnded(alice, bob, 5, 2, false));

        commands.dispatch(console, List.of("classifica"));

        assertEquals(List.of("LEADERBOARD_HEADER", "LEADERBOARD_LINE", "LEADERBOARD_LINE"), console.received);
    }
}
