package dev.cingano.dejarun.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.arena.ArenaRegistry;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.GameConfig.LobbySettings;
import dev.cingano.dejarun.config.LobbyConfig;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerJoined;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.fake.FakeDataFiles;
import dev.cingano.dejarun.fake.FakeMatches;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.FakePlayers;
import dev.cingano.dejarun.fake.TestMessages;
import dev.cingano.dejarun.instance.ArenaStatus;
import dev.cingano.dejarun.instance.ArenaStatus.Stage;
import dev.cingano.dejarun.instance.Instance;
import dev.cingano.dejarun.lobby.event.OpponentFound;
import dev.cingano.dejarun.lobby.event.StartTicked;
import dev.cingano.dejarun.lobby.event.WaitingOver;
import dev.cingano.dejarun.lobby.event.WaitingTicked;
import dev.cingano.dejarun.lobby.event.WaitingTicked.Need;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.stats.ResultsSaved;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LobbyTest {

    private static final Position LOBBY = new Position(100, 70, 100, 90, 0);
    private static final int COUNTDOWN = 40;
    private static final int PARTY_WAIT = 60;
    private static final int HUB_DELAY = 20;
    private static final int HUB_TIMEOUT = 10;

    private final GameClock clock = new GameClock();
    private final Events events = new Events();
    private final Commands commands = new Commands(TestMessages.create());
    private final FakeMatches matches = new FakeMatches(events);
    private final FakeInstance instance = new FakeInstance();
    private final FakeDataFiles files = new FakeDataFiles();
    private final FakePlayers players = new FakePlayers();
    private final Set<UUID> preparing = new HashSet<>();
    private final List<Player> sentToHub = new ArrayList<>();
    private final List<WaitingTicked> waiting = new ArrayList<>();
    private final List<StartTicked> starting = new ArrayList<>();
    private final List<Player> doneWaiting = new ArrayList<>();
    private final List<OpponentFound> found = new ArrayList<>();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final FakePlayer carol = new FakePlayer("Carol");
    private final FakePlayer dave = new FakePlayer("Dave");
    private ArenaRegistry arenas;

    @BeforeEach
    void open() {
        var corridor = ArenaConfig.empty("world")
                .withBase(Side.FIRST, new Position(0, 64, 0, 0, 0))
                .withBase(Side.SECOND, new Position(30, 64, 0, 0, 0));
        files.save("arenas/north.yml", corridor.values());
        files.save("arenas/south.yml", corridor.values());
        files.save("lobby.yml", new LobbyConfig("world", LOBBY).values());
        events.subscribe(WaitingTicked.class, waiting::add);
        events.subscribe(StartTicked.class, starting::add);
        events.subscribe(WaitingOver.class, event -> doneWaiting.add(event.player()));
        events.subscribe(OpponentFound.class, found::add);
        start();
    }

    @Test
    void whoArrivesIsReadyToPlayInTheLobby() {
        join(alice);

        assertTrue(alice.prepared);
        assertEquals(LOBBY, alice.position);
        assertEquals(List.of(new WaitingTicked(alice, Need.OPPONENT, 0)), waiting);
    }

    @Test
    void whoArrivesIsToldHowToPlay() {
        join(alice);
        tick(COUNTDOWN);

        assertEquals(List.of("First to 5"), alice.received);
    }

    @Test
    void whoIsAloneKeepsWaiting() {
        join(alice);

        tick(COUNTDOWN * 3);

        assertEquals(Map.of(), matches.playing);
        assertEquals(List.of(), found);
    }

    @Test
    void secondPlayerIsTheOpponentOfTheFirst() {
        join(alice);
        join(bob);

        tick(1);

        assertEquals(List.of(new OpponentFound(new Rivals(alice, bob), "north")), found);
        assertEquals(Map.of(), matches.playing);
    }

    @Test
    void playersSeeTheDisplayNameOfTheArenaAndTheInstanceItsName() {
        arenas.save("north", arenas.find("north").orElseThrow().withDisplayName("&cCanyon"));
        join(alice);
        join(bob);

        tick(2);

        assertEquals("§cCanyon", found.getLast().arena());
        assertEquals("§cCanyon", starting.getLast().arena());
        assertEquals(Set.of("north", "south"), instance.arenas.keySet());
    }

    @Test
    void matchStartsWhenTheCountdownIsOver() {
        join(alice);
        join(bob);
        tick(1);

        tick(COUNTDOWN);
        assertEquals(Map.of(), matches.playing);
        tick(1);

        assertEquals(Map.of("north", new Rivals(alice, bob)), matches.playing);
        assertEquals(List.of(2, 1), starting.stream().map(StartTicked::seconds).toList());
        assertEquals(List.of(alice, bob), doneWaiting);
    }

    @Test
    void twoPairsPlayAtTheSameTimeInDifferentArenas() {
        startMatch(alice, bob);
        startMatch(carol, dave);

        assertEquals(
                Map.of("north", new Rivals(alice, bob), "south", new Rivals(carol, dave)),
                matches.playing);
    }

    @Test
    void withoutAFreeArenaPlayersWaitForOneInTheOrderTheyCame() {
        var erin = new FakePlayer("Erin");
        var frank = new FakePlayer("Frank");
        startMatch(alice, bob);
        startMatch(carol, dave);
        waiting.clear();

        join(erin);
        join(frank);
        tick(COUNTDOWN + 2);
        assertEquals(Need.ARENA, waiting.getFirst().needs());
        assertEquals(2, waiting.getFirst().matches());
        assertEquals(2, matches.playing.size());

        matches.win(alice, bob);
        events.publish(new ResultsSaved("north"));
        quit(alice);
        quit(bob);
        tick(COUNTDOWN + 2);

        assertEquals(new Rivals(erin, frank), matches.playing.get("north"));
    }

    @Test
    void partyPlaysTogetherEvenIfSomeoneWasAlreadyWaiting() {
        instance.party.addAll(Set.of(bob.id(), carol.id()));
        join(alice);
        join(bob);
        tick(20);
        assertEquals(List.of(), found);
        assertEquals(new WaitingTicked(bob, Need.PARTY, 0), waiting.getLast());

        join(carol);
        tick(1);

        assertEquals(List.of(new OpponentFound(new Rivals(bob, carol), "north")), found);
    }

    @Test
    void whoWaitsForTheirPartyTooLongPlaysAgainstAnyone() {
        instance.party.addAll(Set.of(bob.id(), carol.id()));
        join(alice);
        join(bob);

        tick(PARTY_WAIT);
        assertEquals(List.of(), found);
        tick(1);

        assertEquals(new Rivals(alice, bob), found.getLast().rivals());
    }

    @Test
    void everyoneWithoutAnOpponentWaitsInAnArenaOfTheirOwn() {
        instance.party.addAll(Set.of(bob.id(), carol.id()));
        join(alice);
        join(bob);

        tick(1);

        assertEquals(Map.of("north", waiting(1), "south", waiting(1)), instance.arenas);
    }

    @Test
    void whoLosesTheirOpponentInTheCountdownIsTheFirstToFindAnother() {
        join(alice);
        join(bob);
        tick(5);

        quit(bob);
        assertEquals(List.of("First to 5", "LOBBY_OPPONENT_LEFT"), alice.received);
        join(carol);
        join(dave);
        tick(1);

        assertEquals(new Rivals(alice, carol), found.getLast().rivals());
    }

    @Test
    void nobodyPlaysWhileSomeoneIsPreparingAnArena() {
        preparing.add(alice.id());
        join(alice);
        join(bob);
        join(carol);

        tick(COUNTDOWN + 2);
        assertEquals(List.of(), found);
        assertEquals(List.of(alice), doneWaiting.stream().distinct().toList());
        assertEquals(new WaitingTicked(carol, Need.SETUP, 0), waiting.getLast());
        preparing.clear();
        tick(1);

        assertEquals(new Rivals(alice, bob), found.getLast().rivals());
    }

    @Test
    void preparingAnArenaStopsEveryCountdownAndKeepsTheOrder() {
        join(alice);
        join(bob);
        join(carol);
        join(dave);
        tick(5);

        preparing.add(dave.id());
        tick(COUNTDOWN);
        assertEquals(Map.of(), matches.playing);
        assertEquals(List.of("north", "south"), arenas.free());
        found.clear();
        preparing.clear();
        tick(1);

        assertEquals(
                List.of(new Rivals(alice, bob), new Rivals(carol, dave)),
                found.stream().map(OpponentFound::rivals).toList());
    }

    @Test
    void preparingAnArenaLeavesTheMatchesAlreadyStartedAlone() {
        startMatch(alice, bob);
        join(carol);

        preparing.add(carol.id());
        tick(1);

        assertEquals(Map.of("north", new Rivals(alice, bob)), matches.playing);
        assertEquals(Map.of("north", new ArenaStatus(Stage.PLAYING, 2)), instance.arenas);
    }

    @Test
    void nobodyPlaysInAWorkspace() {
        instance.workspace = true;
        join(alice);
        join(bob);

        tick(COUNTDOWN + 2);

        assertEquals(List.of(), found);
        assertEquals(List.of(), waiting);
        assertEquals(List.of("LOBBY_WORKSPACE"), alice.received);
    }

    @Test
    void whoJoinsAWorkspaceIsLeftAsTheyAre() {
        instance.workspace = true;

        join(alice);

        assertFalse(alice.prepared);
        assertEquals(List.of(), alice.teleports);
    }

    @Test
    void whoCannotLeaveAWorkspaceDoesNotWaitForAMatch() {
        instance.workspace = true;
        join(alice);

        commands.dispatch(alice, List.of("leave"));
        tick(HUB_TIMEOUT + 2);

        assertEquals(List.of(alice), sentToHub);
        assertEquals("HUB_UNREACHABLE", alice.received.getLast());
        assertEquals(List.of(), waiting);
    }

    @Test
    void bothPlayersGoToTheHubAfterTheMatch() {
        startMatch(alice, bob);

        matches.win(alice, bob);
        assertEquals(List.of("First to 5", "HUB_SOON"), alice.received);
        tick(HUB_DELAY);
        assertEquals(List.of(), sentToHub);
        tick(1);

        assertEquals(List.of(alice, bob), sentToHub);
    }

    @Test
    void arenaIsFreeAgainWhenBothPlayersHaveLeft() {
        startMatch(alice, bob);
        matches.win(alice, bob);
        events.publish(new ResultsSaved("north"));
        tick(HUB_DELAY + 1);

        quit(alice);
        tick(1);
        assertEquals(List.of("south"), arenas.free());
        quit(bob);
        tick(1);

        assertEquals(List.of("north", "south"), arenas.free());
    }

    @Test
    void arenaStaysTakenUntilTheResultsAreSaved() {
        startMatch(alice, bob);
        matches.win(alice, bob);
        quit(alice);
        quit(bob);

        events.publish(new ResultsSaved("south"));
        tick(1);
        assertEquals(List.of("south"), arenas.free());
        assertEquals(new ArenaStatus(Stage.ENDING, 0), instance.arenas.get("north"));
        events.publish(new ResultsSaved("north"));
        tick(1);

        assertEquals(List.of("north", "south"), arenas.free());
    }

    @Test
    void whoIsStillHereAfterTheTimeoutWaitsForAnotherMatch() {
        startMatch(alice, bob);
        matches.win(alice, bob);

        tick(HUB_DELAY + HUB_TIMEOUT + 1);

        assertEquals("HUB_UNREACHABLE", alice.received.getLast());
        assertEquals(new Rivals(alice, bob), found.getLast().rivals());
    }

    @Test
    void quittingDuringTheMatchGivesItToTheOpponentWhoGoesToTheHub() {
        startMatch(alice, bob);

        quit(alice);
        tick(HUB_DELAY + 1);

        assertEquals(List.of(bob), sentToHub);
    }

    @Test
    void leavingTheLobbyGoesToTheHubRightAway() {
        join(alice);

        commands.dispatch(alice, List.of("leave"));
        tick(1);

        assertEquals(List.of(alice), sentToHub);
        assertEquals(List.of(alice), doneWaiting);
    }

    @Test
    void leavingTheMatchLosesIt() {
        startMatch(alice, bob);

        commands.dispatch(alice, List.of("leave"));

        assertEquals(Map.of(), matches.playing);
        assertEquals(List.of("First to 5", "HUB_SOON"), bob.received);
    }

    @Test
    void drainingInstanceSendsWhoIsWaitingToTheHub() {
        join(alice);

        instance.draining = true;
        tick(2);

        assertEquals(List.of("First to 5", "HUB_CLOSING"), alice.received);
        assertEquals(List.of(alice), sentToHub);
    }

    @Test
    void drainingInstanceLetsTheMatchesAlreadyArrangedGoOn() {
        join(alice);
        join(bob);
        tick(1);

        instance.draining = true;
        tick(COUNTDOWN + 1);

        assertEquals(Map.of("north", new Rivals(alice, bob)), matches.playing);
        assertEquals(List.of(), sentToHub);
    }

    @Test
    void instanceKnowsWhatEveryArenaIsUsedFor() {
        tick(1);
        assertEquals(Map.of("north", waiting(0), "south", waiting(0)), instance.arenas);

        join(alice);
        tick(1);
        assertEquals(Map.of("north", waiting(1), "south", waiting(0)), instance.arenas);

        join(bob);
        tick(1);
        assertEquals(new ArenaStatus(Stage.STARTING, 2), instance.arenas.get("north"));

        tick(COUNTDOWN + 1);
        assertEquals(new ArenaStatus(Stage.PLAYING, 2), instance.arenas.get("north"));

        matches.win(alice, bob);
        quit(alice);
        tick(1);
        assertEquals(new ArenaStatus(Stage.ENDING, 1), instance.arenas.get("north"));
    }

    @Test
    void instanceIsToldWhoWonEveryMatch() {
        startMatch(alice, bob);
        startMatch(carol, dave);

        matches.win(bob, alice);
        matches.leave(carol);

        assertEquals(List.of(bob, dave), instance.ended.stream().map(MatchEnded::winner).toList());
    }

    @Test
    void drainingInstanceHasNoFreeArenas() {
        startMatch(alice, bob);

        instance.draining = true;
        tick(1);

        assertEquals(Map.of("north", new ArenaStatus(Stage.PLAYING, 2)), instance.arenas);
    }

    @Test
    void lobbyMovesWhereTheAdminIsStanding() {
        alice.position = new Position(1, 2, 3, 4, 5);

        commands.dispatch(alice, List.of("lobby", "set"));
        join(bob);

        assertEquals(alice.position, bob.position);
        assertEquals(List.of("LOBBY_SET"), alice.received);
    }

    @Test
    void whoIsAlreadyOnlineWhenTheLobbyOpensWaitsWhereTheyAre() {
        players.online.add(alice);
        players.online.add(bob);

        start();
        tick(1);

        assertEquals(List.of(), alice.teleports);
        assertEquals(new Rivals(alice, bob), found.getLast().rivals());
    }

    private void start() {
        arenas = ArenaRegistry.load(files, 2, name -> Optional.of(FakePlayer.WORLD), () -> 0);
        var setup = new LobbySetup(
                players,
                instance,
                LobbySpawn.load(files, name -> Optional.of(FakePlayer.WORLD)),
                sentToHub::add,
                new LobbySettings(COUNTDOWN, PARTY_WAIT, "hub", HUB_DELAY, HUB_TIMEOUT),
                5);
        var messages = TestMessages.create(Map.of(Message.LOBBY_INSTRUCTIONS, "First to {points}"));
        new Lobby(clock, events, commands, messages, arenas, matches, setup, () -> preparing).start();
    }

    private void join(FakePlayer player) {
        events.publish(new PlayerJoined(player));
    }

    private void quit(FakePlayer player) {
        events.publish(new PlayerLeft(player));
    }

    private void startMatch(FakePlayer first, FakePlayer second) {
        join(first);
        join(second);
        tick(COUNTDOWN + 2);
    }

    private void tick(int times) {
        for (var count = 0; count < times; count++) {
            clock.tick();
        }
    }

    private static ArenaStatus waiting(int players) {
        return new ArenaStatus(Stage.WAITING, players);
    }

    private static final class FakeInstance implements Instance {

        private final Set<UUID> party = new HashSet<>();
        private boolean workspace;
        private boolean draining;
        private Map<String, ArenaStatus> arenas = Map.of();
        private final List<MatchEnded> ended = new ArrayList<>();

        @Override
        public boolean isWorkspace() {
            return workspace;
        }

        @Override
        public boolean isDraining() {
            return draining;
        }

        @Override
        public Set<UUID> party(UUID player) {
            return party.contains(player) ? party : Set.of(player);
        }

        @Override
        public void report(Map<String, ArenaStatus> reported) {
            arenas = reported;
        }

        @Override
        public void matchEnded(MatchEnded match) {
            ended.add(match);
        }
    }
}
