package dev.cingano.dejarun.bukkit.instance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.instance.ArenaStatus;
import dev.cingano.dejarun.instance.ArenaStatus.Stage;
import dev.cingano.dejarun.match.event.MatchEnded;
import it.eblcraft.instance.api.ArenaSnapshot;
import it.eblcraft.instance.api.GamePhase;
import it.eblcraft.instance.api.GameStatus;
import it.eblcraft.instance.api.InstanceIdentity.Kind;
import it.eblcraft.instance.api.MatchOutcome;
import it.eblcraft.instance.api.PlayerAdmission;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class EblInstanceTest {

    private static final Logger LOGGER = Logger.getAnonymousLogger();
    private static final UUID ALICE = UUID.randomUUID();
    private static final UUID BOB = UUID.randomUUID();
    private static final ArenaStatus FREE = new ArenaStatus(Stage.WAITING, 0);
    private static final ArenaStatus ONE_WAITING = new ArenaStatus(Stage.WAITING, 1);
    private static final ArenaStatus COUNTDOWN = new ArenaStatus(Stage.STARTING, 2);
    private static final ArenaStatus MATCH = new ArenaStatus(Stage.PLAYING, 2);
    private static final ArenaStatus LEAVING = new ArenaStatus(Stage.ENDING, 1);
    private static final GameStatus UNUSED = new GameStatus(GamePhase.WAITING, 0, 2, 0, false);

    static {
        LOGGER.setUseParentHandlers(false);
    }

    private final FakeInstanceApi api = new FakeInstanceApi(4);
    private final List<UUID> confirmed = new ArrayList<>();

    @Test
    void openingAgainKeepsTheSession() {
        EblInstance.open(api, LOGGER);
        UUID session = api.matchId().orElseThrow();

        EblInstance.open(api, LOGGER);

        assertEquals(session, api.matchId().orElseThrow());
    }

    @Test
    void workspaceIsToldApartFromTheServersToPlayOn() {
        var instance = EblInstance.open(api, LOGGER);
        assertFalse(instance.isWorkspace());

        api.become(Kind.WORKSPACE);

        assertTrue(instance.isWorkspace());
    }

    @Test
    void waitingArenaAcceptsPlayers() {
        var instance = EblInstance.open(api, LOGGER);

        instance.report(Map.of("north", FREE));
        assertEquals(new GameStatus(GamePhase.WAITING, 0, 2, 0, true), status("north"));
        instance.report(Map.of("north", ONE_WAITING));
        assertEquals(new GameStatus(GamePhase.WAITING, 1, 2, 0, true), status("north"));
    }

    @Test
    void arenaGoesThroughTheMatchAndOpensANewOne() {
        var instance = EblInstance.open(api, LOGGER);
        instance.report(Map.of("north", ONE_WAITING));
        UUID match = arena("north").matchId();

        instance.report(Map.of("north", COUNTDOWN));
        assertEquals(new GameStatus(GamePhase.STARTING, 2, 2, 0, false), status("north"));
        instance.report(Map.of("north", MATCH));
        assertEquals(new GameStatus(GamePhase.INGAME, 2, 2, 0, false), status("north"));
        instance.report(Map.of("north", LEAVING));
        assertEquals(new GameStatus(GamePhase.ENDING, 1, 2, 0, false), status("north"));
        instance.report(Map.of("north", FREE));
        assertEquals(new GameStatus(GamePhase.FINISHED, 0, 2, 0, false), status("north"));
        assertEquals(match, arena("north").matchId());
        assertTrue(arena("north").resultsCommitted());

        instance.report(Map.of("north", FREE));
        assertEquals(GamePhase.WAITING, status("north").phase());
        assertNotEquals(match, arena("north").matchId());
    }

    @Test
    void lobbiesHearWhoWonOnceTheMatchIsClosed() {
        var instance = EblInstance.open(api, LOGGER);
        reportUntilStill(instance, Map.of("north", MATCH));

        instance.matchEnded(aliceWins("§c§lCanyon", 98));
        reportUntilStill(instance, Map.of("north", LEAVING));
        assertEquals(List.of(), api.outcomes);
        reportUntilStill(instance, Map.of("north", FREE));

        assertEquals(
                List.of(MatchOutcome.versus1v1("1v1", "Canyon", 98, ALICE, "Alice", BOB, "Bob", "5 - 3")),
                api.outcomes);
    }

    @Test
    void matchWithoutAWinnerIsNotAnnounced() {
        var instance = EblInstance.open(api, LOGGER);
        reportUntilStill(instance, Map.of("north", MATCH));
        instance.matchEnded(aliceWins("Canyon", 98));
        reportUntilStill(instance, Map.of("north", FREE));
        api.outcomes.clear();

        reportUntilStill(instance, Map.of("north", MATCH));
        reportUntilStill(instance, Map.of("north", FREE));

        assertEquals(List.of(MatchOutcome.unreported()), api.outcomes);
    }

    @Test
    void longNamesAndMatchesFitTheLimitsOfTheApi() {
        var instance = EblInstance.open(api, LOGGER);
        reportUntilStill(instance, Map.of("north", MATCH));

        instance.matchEnded(aliceWins("A".repeat(100), 100_000));
        reportUntilStill(instance, Map.of("north", FREE));

        assertEquals("A".repeat(80), api.outcomes.getFirst().mapName());
        assertEquals(86_400, api.outcomes.getFirst().durationSeconds());
    }

    @Test
    void matchHasAnIdOnlyWhileItIsPlayed() {
        var instance = EblInstance.open(api, LOGGER);
        instance.report(Map.of("north", COUNTDOWN, "south", FREE));
        assertEquals(Optional.empty(), instance.match("north"));

        reportUntilStill(instance, Map.of("north", MATCH, "south", FREE));

        assertEquals(Optional.of(arena("north").matchId()), instance.match("north"));
        assertEquals(Optional.empty(), instance.match("south"));
        assertEquals(Optional.empty(), instance.match("west"));
    }

    @Test
    void phasesTheGameSkippedAreGoneThroughAnyway() {
        var instance = EblInstance.open(api, LOGGER);
        instance.report(Map.of("north", MATCH));
        instance.report(Map.of("north", MATCH));
        assertEquals(GamePhase.INGAME, status("north").phase());

        instance.report(Map.of("north", ONE_WAITING));
        assertEquals(new GameStatus(GamePhase.ENDING, 0, 2, 0, false), status("north"));
        instance.report(Map.of("north", ONE_WAITING));
        instance.report(Map.of("north", ONE_WAITING));

        assertEquals(new GameStatus(GamePhase.WAITING, 1, 2, 0, true), status("north"));
    }

    @Test
    void fullServerCanMovePlayersFromAnArenaToAnother() {
        var instance = EblInstance.open(api, LOGGER);
        instance.report(Map.of("north", ONE_WAITING, "south", FREE, "west", FREE));
        instance.report(Map.of("north", FREE, "south", COUNTDOWN, "west", COUNTDOWN));
        assertEquals(4, api.snapshot().players());

        instance.report(Map.of("north", COUNTDOWN, "south", COUNTDOWN, "west", FREE));

        assertEquals(2, status("north").players());
        assertEquals(0, status("west").players());
    }

    @Test
    void arenaWithMoreRoomThanTheServerIsLeftOut() {
        var tinyServer = new FakeInstanceApi(1);
        var instance = EblInstance.open(tinyServer, LOGGER);

        instance.report(Map.of("north", FREE));
        instance.report(Map.of("north", MATCH));

        assertEquals(List.of(), tinyServer.snapshots());
    }

    @Test
    void removedArenaTakesNoMorePlayers() {
        var instance = EblInstance.open(api, LOGGER);
        instance.report(Map.of("north", ONE_WAITING));

        instance.report(Map.of());

        assertEquals(UNUSED, status("north"));
    }

    @Test
    void arenaAddedAgainGoesOnFromWhereItWas() {
        var instance = EblInstance.open(api, LOGGER);
        instance.report(Map.of("north", FREE));
        UUID match = arena("north").matchId();
        instance.report(Map.of());

        instance.report(Map.of("north", ONE_WAITING));

        assertEquals(new GameStatus(GamePhase.WAITING, 1, 2, 0, true), status("north"));
        assertEquals(match, arena("north").matchId());
    }

    @Test
    void drainingInstanceClosesWhenItsLastMatchIsOver() {
        var instance = EblInstance.open(api, LOGGER);
        instance.report(Map.of("north", COUNTDOWN, "south", FREE));
        instance.report(Map.of("north", COUNTDOWN, "south", FREE));

        api.requestDrain();
        reportUntilStill(instance, Map.of("north", MATCH));
        assertTrue(instance.isDraining());
        assertEquals(GamePhase.INGAME, status("north").phase());
        assertEquals(UNUSED, status("south"));
        assertNotEquals(GamePhase.FINISHED, api.snapshot().phase());

        reportUntilStill(instance, Map.of());
        assertEquals(GamePhase.FINISHED, api.snapshot().phase());
    }

    @Test
    void closedSessionIsConfirmedOnce() {
        var instance = EblInstance.open(api, LOGGER);
        instance.confirmWith(confirmed::add);
        reportUntilStill(instance, Map.of("north", MATCH));

        api.requestDrain();
        reportUntilStill(instance, Map.of("north", LEAVING));
        assertEquals(List.of(), confirmed);
        reportUntilStill(instance, Map.of());

        assertEquals(List.of(api.matchId().orElseThrow()), confirmed);
    }

    @Test
    void sessionWithResultsThatMayBeLostIsNotConfirmed() {
        var instance = EblInstance.open(api, LOGGER);
        instance.confirmWith(confirmed::add);

        instance.unsaved();
        api.requestDrain();
        instance.report(Map.of());

        assertEquals(GamePhase.FINISHED, api.snapshot().phase());
        assertEquals(List.of(), confirmed);
    }

    @Test
    void stagingInstanceHasNothingToConfirm() {
        api.become(Kind.STAGING);
        var instance = EblInstance.open(api, LOGGER);
        instance.confirmWith(confirmed::add);

        api.requestDrain();
        instance.report(Map.of());

        assertEquals(GamePhase.FINISHED, api.snapshot().phase());
        assertEquals(List.of(), confirmed);
    }

    @Test
    void countdownStoppedByTheDrainEndsWithoutAMatch() {
        var instance = EblInstance.open(api, LOGGER);
        instance.report(Map.of("north", COUNTDOWN));
        instance.report(Map.of("north", COUNTDOWN));

        api.requestDrain();
        instance.report(Map.of());

        assertEquals(UNUSED, status("north"));
        assertEquals(GamePhase.FINISHED, api.snapshot().phase());
    }

    @Test
    void instanceAsksToBeReplacedBeforeTheLimitOfMatches() {
        var instance = EblInstance.open(api, LOGGER);
        api.playMatches(9_498);
        instance.report(Map.of("north", FREE));
        assertFalse(instance.isDraining());

        instance.report(Map.of("north", FREE, "south", FREE));

        assertTrue(instance.isDraining());
    }

    @Test
    void partyIsTheOneOfTheReservation() {
        var instance = EblInstance.open(api, LOGGER);
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        api.admit(new PlayerAdmission(alice, UUID.randomUUID(), List.of(alice, bob)));

        assertEquals(Set.of(alice, bob), instance.party(alice));
        assertEquals(Set.of(bob), instance.party(bob));
    }

    @Test
    void nothingOpensOnceTheInstanceIsDraining() {
        var instance = EblInstance.open(api, LOGGER);
        api.requestDrain();

        instance.report(Map.of("north", FREE));

        assertEquals(List.of(), api.snapshots());
    }

    @Test
    void serverStartedWhileDrainingHasNoSession() {
        api.requestDrain();

        var instance = EblInstance.open(api, LOGGER);
        instance.report(Map.of());

        assertTrue(api.matchId().isEmpty());
    }

    private static void reportUntilStill(EblInstance instance, Map<String, ArenaStatus> arenas) {
        for (var count = 0; count < GamePhase.values().length; count++) {
            instance.report(arenas);
        }
    }

    private static MatchEnded aliceWins(String displayName, int seconds) {
        return new MatchEnded(
                new Arena("north", displayName, null, null, null),
                player(ALICE, "Alice"),
                player(BOB, "Bob"),
                5,
                3,
                seconds,
                false);
    }

    private static Player player(UUID id, String name) {
        Map<String, Object> answers = Map.of("id", id, "name", name);
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (proxy, method, args) -> answers.get(method.getName()));
    }

    private GameStatus status(String arena) {
        return arena(arena).status();
    }

    private ArenaSnapshot arena(String name) {
        return api.snapshots().stream().filter(arena -> arena.arenaId().equals(name)).findFirst().orElseThrow();
    }
}
