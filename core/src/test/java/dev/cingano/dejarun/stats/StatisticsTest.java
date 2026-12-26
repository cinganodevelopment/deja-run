package dev.cingano.dejarun.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.fake.FakeConsole;
import dev.cingano.dejarun.fake.FakeLedger;
import dev.cingano.dejarun.fake.FakeMenus;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.FakePlayers;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.fake.TestMessages;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StatisticsTest {

    private final Commands commands = new Commands(TestMessages.create());
    private final FakeMenus menus = new FakeMenus();
    private final FakeLedger ledger = new FakeLedger();
    private final FakePlayers players = new FakePlayers();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final FakeConsole console = new FakeConsole();
    private final UUID carol = UUID.randomUUID();

    @BeforeEach
    void start() {
        var messages = TestMessages.create(Map.of(
                Message.MENU_STATS_TITLE, "{player}",
                Message.MENU_STATS_PLAYED, "played {played}",
                Message.MENU_STATS_WON, "won {won}",
                Message.MENU_STATS_POINTS, "points {points}",
                Message.MENU_LEADERBOARD_ENTRY, "{rank}. {player} {won}"));
        players.online.addAll(List.of(alice, bob));
        ledger.results.put(alice.id(), new Results(3, 2, 12));
        ledger.standings.add(new Standing(carol, "Carol", 7));
        ledger.standings.add(new Standing(alice.id(), "Alice", 2));
        new Statistics(commands, messages, ledger, players, 10, menus, TestConfigs.game().menu()).start();
    }

    @Test
    void playerSeesTheirResultsInAMenuWithTheirHead() {
        commands.dispatch(alice, List.of("stats"));

        assertEquals("Alice", menus.last().title());
        assertEquals(List.of("MENU_STATS_PLAYER", "played 3", "won 2", "points 12"), menus.labels());
        assertEquals(new Icon.Head(alice.id()), menus.last().buttons().getFirst().icon());
    }

    @Test
    void resultsCannotBePressed() {
        commands.dispatch(bob, List.of("stats", "Alice"));

        assertTrue(menus.last().buttons().stream().map(Button::action).allMatch(Optional::isEmpty));
    }

    @Test
    void consoleSeesTheResultsInTheChat() {
        commands.dispatch(console, List.of("stats", "Alice"));

        assertEquals(List.of("STATS_PLAYER"), console.received);
        assertTrue(menus.opened.isEmpty());
    }

    @Test
    void namesOfWhoIsOnlineAreSuggested() {
        assertEquals(List.of("Alice", "Bob"), commands.complete(alice, List.of("stats", "")));
    }

    @Test
    void playerWithoutMatchesHasNoStatistics() {
        commands.dispatch(bob, List.of("stats"));

        assertEquals(List.of("STATS_NONE"), bob.received);
        assertTrue(menus.opened.isEmpty());
    }

    @Test
    void resultsOfWhoIsNotOnlineCannotBeSeen() {
        commands.dispatch(alice, List.of("stats", "Carol"));

        assertEquals(List.of("STATS_OFFLINE"), alice.received);
        assertTrue(menus.opened.isEmpty());
    }

    @Test
    void leaderboardShowsTheHeadsOfTheBestPlayersInOrder() {
        commands.dispatch(alice, List.of("top"));

        assertEquals(List.of("1. Carol 7", "2. Alice 2"), menus.labels());
        assertEquals(new Icon.Head(carol), menus.last().buttons().getFirst().icon());
    }

    @Test
    void headInTheLeaderboardOpensTheResultsOfWhoIsOnline() {
        commands.dispatch(bob, List.of("top"));
        assertEquals(Optional.empty(), menus.last().buttons().getFirst().action());

        menus.press("2. Alice 2");

        assertEquals("Alice", menus.last().title());
    }

    @Test
    void consoleSeesTheLeaderboardInTheChat() {
        commands.dispatch(console, List.of("top"));

        assertEquals(List.of("LEADERBOARD_HEADER", "LEADERBOARD_LINE", "LEADERBOARD_LINE"), console.received);
    }

    @Test
    void leaderboardIsEmptyBeforeTheFirstMatch() {
        ledger.standings.clear();

        commands.dispatch(alice, List.of("top"));

        assertEquals(List.of("LEADERBOARD_EMPTY"), alice.received);
    }
}
