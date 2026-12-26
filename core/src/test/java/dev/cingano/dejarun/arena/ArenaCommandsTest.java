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
    private final ArenaRegistry arenas = ArenaRegistry.load(new FakeDataFiles(), 2, this::world, () -> 0);
    private final FakeMenus menus = new FakeMenus();
    private final FakePlayer admin = new FakePlayer("Admin");
    private final FakeConsole console = new FakeConsole();

    @BeforeEach
    void start() {
        var messages = TestMessages.create(Map.of(
                Message.ARENA_LIST_ENTRY, "{arena}{state} <click:/dejarun arena tp {arena}>[Teleport]</click>",
                Message.ARENA_INCOMPLETE, " (incomplete)",
                Message.ARENA_DISPLAY_NAME, "{arena} is {display-name}",
                Message.ARENA_RENAMED, "{arena} is now {display-name}",
                Message.MENU_ARENA, "{arena}",
                Message.MENU_ARENA_INCOMPLETE, "{arena} incomplete",
                Message.MENU_ARENA_BUSY, "{arena} in use"));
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
        saveBoth("corridor");
        arenas.save("tunnel", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        commands.dispatch(console, List.of("arena", "list"));

        assertEquals(
                List.of("ARENA_LIST_HEADER", "corridor [Teleport]", "tunnel (incomplete) [Teleport]"),
                console.received);
    }

    @Test
    void playerSeesTheArenasInAMenuWithAButtonForANewOne() {
        saveBoth("corridor");
        arenas.save("tunnel", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena"));

        assertEquals(List.of("corridor", "tunnel incomplete", "MENU_ARENA_NEW"), menus.labels());
        var icons = TestConfigs.game().menu();
        assertEquals(icons.icon(MenuIcon.ARENA), menus.last().buttons().get(0).icon());
        assertEquals(icons.icon(MenuIcon.INCOMPLETE_ARENA), menus.last().buttons().get(1).icon());
    }

    @Test
    void arenaInUseIsShownAsSuch() {
        saveBoth("corridor");
        arenas.claim("corridor");

        commands.dispatch(admin, List.of("arena", "list"));

        assertEquals("corridor in use", menus.labels().getFirst());
    }

    @Test
    void arenaPressedInTheMenuShowsWhatCanBeDoneWithIt() {
        saveBoth("corridor");
        commands.dispatch(admin, List.of("arena"));

        menus.press("corridor");

        assertEquals(
                List.of("MENU_ARENA_EDIT", "MENU_ARENA_VISIT", "MENU_ARENA_RENAME", "MENU_ARENA_DELETE"),
                menus.labels());
    }

    @Test
    void administratorCanGoToAnArenaFromTheMenu() {
        saveBoth("corridor");
        commands.dispatch(admin, List.of("arena"));
        menus.press("corridor");

        menus.press("MENU_ARENA_VISIT");

        assertEquals(List.of(FIRST), admin.teleports);
    }

    @Test
    void renamedArenaKeepsItsNameInTheCommandsAndChangesItInTheMenus() {
        saveBoth("corridor");

        commands.dispatch(admin, List.of("arena", "rename", "Corridor", "&cRed", "Canyon"));
        commands.dispatch(admin, List.of("arena"));

        assertEquals(List.of("corridor is now §cRed Canyon"), admin.received);
        assertEquals("§cRed Canyon", menus.labels().getFirst());
        assertEquals(List.of("corridor"), arenas.names());
    }

    @Test
    void renameButtonTellsTheNamePlayersSee() {
        saveBoth("corridor");
        commands.dispatch(admin, List.of("arena"));
        menus.press("corridor");

        menus.press("MENU_ARENA_RENAME");

        assertEquals(List.of("corridor is corridor"), admin.received);
    }

    @Test
    void arenaToRenameIsPickedInAMenuWhenLeftOut() {
        saveBoth("corridor");

        commands.dispatch(admin, List.of("arena", "rename"));
        commands.dispatch(console, List.of("arena", "rename"));

        assertEquals("MENU_ARENA_PICK_RENAME", menus.last().title());
        assertEquals(List.of("ARENA_USAGE"), console.received);
    }

    @Test
    void arenaInUseOrUnknownCannotBeRenamed() {
        saveBoth("corridor");
        arenas.claim("corridor");

        commands.dispatch(admin, List.of("arena", "rename", "corridor", "Canyon"));
        commands.dispatch(admin, List.of("arena", "rename", "tunnel", "Canyon"));

        assertEquals(List.of("ARENA_BUSY", "ARENA_UNKNOWN"), admin.received);
        assertEquals("corridor", arenas.displayName("corridor"));
    }

    @Test
    void deletionIsConfirmedInAMenu() {
        saveBoth("corridor");

        commands.dispatch(admin, List.of("arena", "delete", "Corridor"));

        assertTrue(arenas.find("corridor").isPresent());
        assertEquals(List.of("MENU_ARENA_DELETE_CONFIRM"), menus.labels());
    }

    @Test
    void confirmingInTheMenuDeletesTheArena() {
        saveBoth("corridor");
        commands.dispatch(admin, List.of("arena", "delete", "corridor"));

        menus.press("MENU_ARENA_DELETE_CONFIRM");

        assertTrue(arenas.find("corridor").isEmpty());
        assertEquals(List.of("ARENA_DELETED"), admin.received);
    }

    @Test
    void consoleConfirmsDeletionInTheChat() {
        saveBoth("corridor");

        commands.dispatch(console, List.of("arena", "delete", "corridor"));

        assertTrue(arenas.find("corridor").isPresent());
        assertEquals(List.of("ARENA_DELETE_CONFIRM"), console.received);
    }

    @Test
    void confirmedDeletionRemovesTheArena() {
        arenas.save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena", "delete", "corridor", "confirm"));

        assertTrue(arenas.find("corridor").isEmpty());
        assertEquals(List.of("ARENA_DELETED"), admin.received);
    }

    @Test
    void unknownArenaCannotBeDeleted() {
        commands.dispatch(admin, List.of("arena", "delete", "corridor", "confirm"));

        assertEquals(List.of("ARENA_UNKNOWN"), admin.received);
    }

    @Test
    void arenaInUseCannotBeDeleted() {
        arenas.save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));
        arenas.claim("corridor");

        commands.dispatch(admin, List.of("arena", "delete", "corridor", "confirm"));

        assertTrue(arenas.find("corridor").isPresent());
        assertEquals(List.of("ARENA_BUSY"), admin.received);
    }

    @Test
    void arenaLeftOutOfTheCommandIsPickedInAMenu() {
        saveBoth("corridor");

        commands.dispatch(admin, List.of("arena", "tp"));
        menus.press("corridor");

        assertEquals("MENU_ARENA_PICK_VISIT", menus.last().title());
        assertEquals(List.of(FIRST), admin.teleports);
    }

    @Test
    void withoutArenasThereIsNothingToPick() {
        commands.dispatch(admin, List.of("arena", "delete"));

        assertTrue(menus.opened.isEmpty());
        assertEquals(List.of("ARENA_LIST_EMPTY"), admin.received);
    }

    @Test
    void visitTakesTheAdministratorToTheFirstBase() {
        saveBoth("corridor");

        commands.dispatch(admin, List.of("arena", "tp", "corridor"));

        assertEquals(List.of(FIRST), admin.teleports);
        assertEquals(List.of("ARENA_VISITED"), admin.received);
    }

    @Test
    void visitTakesTheAdministratorToTheOnlyBase() {
        arenas.save("corridor", ArenaConfig.empty("world").withBase(Side.SECOND, SECOND));

        commands.dispatch(admin, List.of("arena", "tp", "corridor"));

        assertEquals(List.of(SECOND), admin.teleports);
    }

    @Test
    void arenaInAWorldNotLoadedCannotBeVisited() {
        arenas.save("corridor", ArenaConfig.empty("nether").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena", "tp", "corridor"));

        assertTrue(admin.teleports.isEmpty());
        assertEquals(List.of("ARENA_WORLD_MISSING"), admin.received);
    }

    @Test
    void arenaNamesAreSuggested() {
        arenas.save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));
        arenas.save("tunnel", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        assertEquals(List.of("corridor"), commands.complete(admin, List.of("arena", "tp", "c")));
        assertEquals(List.of("corridor", "tunnel"), commands.complete(admin, List.of("arena", "delete", "")));
    }

    private void saveBoth(String name) {
        arenas.save(name, ArenaConfig.empty("world").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND));
    }

    private Optional<World> world(String name) {
        return name.equals("world") ? Optional.of(FakePlayer.WORLD) : Optional.empty();
    }
}
