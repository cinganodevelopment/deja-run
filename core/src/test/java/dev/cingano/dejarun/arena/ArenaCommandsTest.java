package dev.cingano.dejarun.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.MenuIcon;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.fake.FakeConsole;
import dev.cingano.dejarun.fake.FakeDataFiles;
import dev.cingano.dejarun.fake.FakeMenus;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.fake.TestMessages;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ArenaCommandsTest {

    private static final Position FIRST = new Position(0, 64, 0, -90, 0);
    private static final Position SECOND = new Position(30, 64, 0, 90, 0);

    private final Commands commands = new Commands(TestMessages.create());
    private final ArenaRegistry arenas = ArenaRegistry.load(new FakeDataFiles(), 2, this::world);
    private final FakeMenus menus = new FakeMenus();
    private final FakePlayer admin = new FakePlayer("Admin");
    private final FakeConsole console = new FakeConsole();

    @BeforeEach
    void start() {
        var messages = TestMessages.create(Map.of(
                Message.ARENA_LIST_ENTRY, "{arena}{state} <click:/dejarun arena vai {arena}>[Vai]</click>",
                Message.ARENA_INCOMPLETE, " (incompleta)",
                Message.MENU_ARENA, "{arena}",
                Message.MENU_ARENA_INCOMPLETE, "{arena} incompleta",
                Message.MENU_ARENA_BUSY, "{arena} in uso"));
        var settings = TestConfigs.game().menu();
        var arenaMenus = new ArenaMenus(commands, menus, messages, arenas, settings);
        new ArenaCommands(commands, messages, arenas, this::world, arenaMenus).start();
    }

    @Test
    void consoleSeesTheListOfArenasAndTheUsage() {
        commands.dispatch(console, List.of("arena"));

        assertEquals(List.of("ARENA_LIST_HEADER", "ARENA_LIST_EMPTY", "ARENA_USAGE"), console.received);
    }

    @Test
    void consoleListHasEveryArenaWithItsState() {
        saveBoth("corridoio");
        arenas.save("ponte", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        commands.dispatch(console, List.of("arena", "lista"));

        assertEquals(List.of("ARENA_LIST_HEADER", "corridoio [Vai]", "ponte (incompleta) [Vai]"), console.received);
    }

    @Test
    void playerSeesTheArenasInAMenuWithAButtonForANewOne() {
        saveBoth("corridoio");
        arenas.save("ponte", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena"));

        assertEquals(List.of("corridoio", "ponte incompleta", "MENU_ARENA_NEW"), menus.labels());
        var icons = TestConfigs.game().menu();
        assertEquals(icons.icon(MenuIcon.ARENA), menus.last().buttons().get(0).icon());
        assertEquals(icons.icon(MenuIcon.INCOMPLETE_ARENA), menus.last().buttons().get(1).icon());
    }

    @Test
    void arenaInUseIsShownAsSuch() {
        saveBoth("corridoio");
        arenas.claim("corridoio");

        commands.dispatch(admin, List.of("arena", "lista"));

        assertEquals("corridoio in uso", menus.labels().getFirst());
    }

    @Test
    void arenaPressedInTheMenuShowsWhatCanBeDoneWithIt() {
        saveBoth("corridoio");
        commands.dispatch(admin, List.of("arena"));

        menus.press("corridoio");

        assertEquals(List.of("MENU_ARENA_EDIT", "MENU_ARENA_VISIT", "MENU_ARENA_DELETE"), menus.labels());
    }

    @Test
    void administratorCanGoToAnArenaFromTheMenu() {
        saveBoth("corridoio");
        commands.dispatch(admin, List.of("arena"));
        menus.press("corridoio");

        menus.press("MENU_ARENA_VISIT");

        assertEquals(List.of(FIRST), admin.teleports);
    }

    @Test
    void deletionIsConfirmedInAMenu() {
        saveBoth("corridoio");

        commands.dispatch(admin, List.of("arena", "elimina", "Corridoio"));

        assertTrue(arenas.find("corridoio").isPresent());
        assertEquals(List.of("MENU_ARENA_DELETE_CONFIRM"), menus.labels());
    }

    @Test
    void confirmingInTheMenuDeletesTheArena() {
        saveBoth("corridoio");
        commands.dispatch(admin, List.of("arena", "elimina", "corridoio"));

        menus.press("MENU_ARENA_DELETE_CONFIRM");

        assertTrue(arenas.find("corridoio").isEmpty());
        assertEquals(List.of("ARENA_DELETED"), admin.received);
    }

    @Test
    void consoleConfirmsDeletionInTheChat() {
        saveBoth("corridoio");

        commands.dispatch(console, List.of("arena", "elimina", "corridoio"));

        assertTrue(arenas.find("corridoio").isPresent());
        assertEquals(List.of("ARENA_DELETE_CONFIRM"), console.received);
    }

    @Test
    void confirmedDeletionRemovesTheArena() {
        arenas.save("corridoio", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena", "elimina", "corridoio", "conferma"));

        assertTrue(arenas.find("corridoio").isEmpty());
        assertEquals(List.of("ARENA_DELETED"), admin.received);
    }

    @Test
    void unknownArenaCannotBeDeleted() {
        commands.dispatch(admin, List.of("arena", "elimina", "corridoio", "conferma"));

        assertEquals(List.of("ARENA_UNKNOWN"), admin.received);
    }

    @Test
    void arenaInUseCannotBeDeleted() {
        arenas.save("corridoio", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));
        arenas.claim("corridoio");

        commands.dispatch(admin, List.of("arena", "elimina", "corridoio", "conferma"));

        assertTrue(arenas.find("corridoio").isPresent());
        assertEquals(List.of("ARENA_BUSY"), admin.received);
    }

    @Test
    void arenaLeftOutOfTheCommandIsPickedInAMenu() {
        saveBoth("corridoio");

        commands.dispatch(admin, List.of("arena", "vai"));
        menus.press("corridoio");

        assertEquals("MENU_ARENA_PICK_VISIT", menus.last().title());
        assertEquals(List.of(FIRST), admin.teleports);
    }

    @Test
    void withoutArenasThereIsNothingToPick() {
        commands.dispatch(admin, List.of("arena", "elimina"));

        assertTrue(menus.opened.isEmpty());
        assertEquals(List.of("ARENA_LIST_EMPTY"), admin.received);
    }

    @Test
    void visitTakesTheAdministratorToTheFirstBase() {
        saveBoth("corridoio");

        commands.dispatch(admin, List.of("arena", "vai", "corridoio"));

        assertEquals(List.of(FIRST), admin.teleports);
        assertEquals(List.of("ARENA_VISITED"), admin.received);
    }

    @Test
    void visitTakesTheAdministratorToTheOnlyBase() {
        arenas.save("corridoio", ArenaConfig.empty("world").withBase(Side.SECOND, SECOND));

        commands.dispatch(admin, List.of("arena", "vai", "corridoio"));

        assertEquals(List.of(SECOND), admin.teleports);
    }

    @Test
    void arenaInAWorldNotLoadedCannotBeVisited() {
        arenas.save("corridoio", ArenaConfig.empty("nether").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena", "vai", "corridoio"));

        assertTrue(admin.teleports.isEmpty());
        assertEquals(List.of("ARENA_WORLD_MISSING"), admin.received);
    }

    @Test
    void arenaNamesAreSuggested() {
        arenas.save("corridoio", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));
        arenas.save("ponte", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        assertEquals(List.of("corridoio"), commands.complete(admin, List.of("arena", "vai", "c")));
        assertEquals(List.of("corridoio", "ponte"), commands.complete(admin, List.of("arena", "elimina", "")));
    }

    private void saveBoth(String name) {
        arenas.save(name, ArenaConfig.empty("world").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND));
    }

    private Optional<World> world(String name) {
        return name.equals("world") ? Optional.of(FakePlayer.WORLD) : Optional.empty();
    }
}
