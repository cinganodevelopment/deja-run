package dev.cingano.dejarun.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.arena.Base;
import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.command.Permission;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.fake.FakeMatches;
import dev.cingano.dejarun.fake.FakeMenus;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.fake.TestMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MainMenuTest {

    private static final Arena CORRIDOR = new Arena(
            "corridor",
            "corridor",
            FakePlayer.WORLD,
            new Base(new Position(0, 64, 0, 0, 0), 2),
            new Base(new Position(30, 64, 0, 0, 0), 2));

    private final Commands commands = new Commands(TestMessages.create());
    private final FakeMenus menus = new FakeMenus();
    private final FakePlayer player = new FakePlayer("Alice");
    private final List<String> ran = new ArrayList<>();
    private final FakeMatches matches = new FakeMatches(new Events());

    @BeforeEach
    void start() {
        for (String name : List.of("leave", "stats", "top")) {
            commands.register(name, Permission.PLAY, (sender, args) -> ran.add(name));
        }
        for (String name : List.of("arena", "reload")) {
            commands.register(name, Permission.ADMIN, (sender, args) -> ran.add(name));
        }
        new MainMenu(commands, menus, TestMessages.create(), TestConfigs.game().menu(), matches).start();
    }

    @Test
    void commandAloneOpensTheMainMenu() {
        commands.dispatch(player, List.of());

        assertEquals("MENU_MAIN_TITLE", menus.last().title());
        assertEquals(
                List.of(
                        "MENU_MAIN_HUB",
                        "MENU_MAIN_STATS",
                        "MENU_MAIN_LEADERBOARD",
                        "MENU_MAIN_ARENAS",
                        "MENU_MAIN_RELOAD",
                        "MENU_MAIN_HELP",
                        "MENU_MAIN_CREDITS"),
                menus.labels());
    }

    @Test
    void playerSeesOnlyTheButtonsTheyAreAllowedToUse() {
        player.denied.add(Permission.ADMIN.node());

        commands.dispatch(player, List.of());

        assertEquals(
                List.of("MENU_MAIN_HUB", "MENU_MAIN_STATS", "MENU_MAIN_LEADERBOARD", "MENU_MAIN_HELP"),
                menus.labels());
    }

    @Test
    void playerInAMatchCanLeaveItButNotPrepareArenas() {
        matches.play(CORRIDOR, player, new FakePlayer("Bob"));

        commands.dispatch(player, List.of());

        assertEquals(
                List.of(
                        "MENU_MAIN_ABANDON",
                        "MENU_MAIN_STATS",
                        "MENU_MAIN_LEADERBOARD",
                        "MENU_MAIN_RELOAD",
                        "MENU_MAIN_HELP",
                        "MENU_MAIN_CREDITS"),
                menus.labels());
    }

    @Test
    void buttonRunsItsSubcommand() {
        commands.dispatch(player, List.of());

        menus.press("MENU_MAIN_LEADERBOARD");

        assertEquals(List.of("top"), ran);
    }

    @Test
    void hubButtonLeavesTheLobby() {
        commands.dispatch(player, List.of());

        menus.press("MENU_MAIN_HUB");

        assertEquals(List.of("leave"), ran);
    }

    @Test
    void creditsShowTheHeadOfTheAuthor() {
        commands.dispatch(player, List.of());

        menus.press("MENU_MAIN_CREDITS");

        assertEquals("MENU_CREDITS_TITLE", menus.last().title());
        var voxiByte = UUID.fromString("e6859a64-74da-4a21-9e81-a372ac5f36c7");
        assertEquals(
                List.of(new Button(new Icon.Head(voxiByte), "§fCingano Development\n§7aka VoxiByte", Optional.empty())),
                menus.last().buttons());
    }

    @Test
    void leavingTheMatchIsConfirmedFirst() {
        matches.play(CORRIDOR, player, new FakePlayer("Bob"));
        commands.dispatch(player, List.of());

        menus.press("MENU_MAIN_ABANDON");
        assertEquals(List.of(), ran);
        menus.press("MENU_ABANDON_CONFIRM");

        assertEquals(List.of("leave"), ran);
    }
}
