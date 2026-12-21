package dev.cingano.dejarun.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.command.Permission;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.fake.FakeMenus;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.fake.TestMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MainMenuTest {

    private final Commands commands = new Commands(TestMessages.create());
    private final FakeMenus menus = new FakeMenus();
    private final FakePlayer player = new FakePlayer("Alice");
    private final FakePlayer challenger = new FakePlayer("Bob");
    private final List<String> ran = new ArrayList<>();
    private final List<Player> playing = new ArrayList<>();
    private Optional<Player> challenged = Optional.empty();

    @BeforeEach
    void start() {
        for (String name : List.of("sfida", "accetta", "abbandona", "statistiche", "classifica")) {
            commands.register(name, Permission.PLAY, (sender, args) -> ran.add(name));
        }
        for (String name : List.of("arena", "reload")) {
            commands.register(name, Permission.ADMIN, (sender, args) -> ran.add(name));
        }
        var messages = TestMessages.create(Map.of(Message.MENU_MAIN_ACCEPT, "Accetta {player}"));
        new MainMenu(commands, menus, messages, TestConfigs.game().menu(), new Playing(), someone -> challenged)
                .start();
    }

    @Test
    void commandAloneOpensTheMainMenu() {
        commands.dispatch(player, List.of());

        assertEquals("MENU_MAIN_TITLE", menus.last().title());
        assertEquals(
                List.of(
                        "MENU_MAIN_CHALLENGE",
                        "MENU_MAIN_STATS",
                        "MENU_MAIN_LEADERBOARD",
                        "MENU_MAIN_ARENAS",
                        "MENU_MAIN_RELOAD",
                        "MENU_MAIN_HELP"),
                menus.labels());
    }

    @Test
    void playerSeesOnlyTheButtonsTheyAreAllowedToUse() {
        player.denied.add(Permission.ADMIN.node());

        commands.dispatch(player, List.of());

        assertEquals(
                List.of("MENU_MAIN_CHALLENGE", "MENU_MAIN_STATS", "MENU_MAIN_LEADERBOARD", "MENU_MAIN_HELP"),
                menus.labels());
    }

    @Test
    void challengedPlayerCanAcceptByTheHeadOfTheChallenger() {
        challenged = Optional.of(challenger);

        commands.dispatch(player, List.of());

        assertEquals("Accetta Bob", menus.labels().get(1));
        assertEquals(new Icon.Head(challenger.id()), menus.last().buttons().get(1).icon());
    }

    @Test
    void playerInAMatchCanLeaveItButNotChallengeOrPrepareArenas() {
        playing.add(player);

        commands.dispatch(player, List.of());

        assertEquals(
                List.of(
                        "MENU_MAIN_ABANDON",
                        "MENU_MAIN_STATS",
                        "MENU_MAIN_LEADERBOARD",
                        "MENU_MAIN_RELOAD",
                        "MENU_MAIN_HELP"),
                menus.labels());
    }

    @Test
    void buttonRunsItsSubcommand() {
        commands.dispatch(player, List.of());

        menus.press("MENU_MAIN_LEADERBOARD");

        assertEquals(List.of("classifica"), ran);
    }

    @Test
    void leavingTheMatchIsConfirmedFirst() {
        playing.add(player);
        commands.dispatch(player, List.of());

        menus.press("MENU_MAIN_ABANDON");
        assertEquals(List.of(), ran);
        menus.press("MENU_ABANDON_CONFIRM");

        assertEquals(List.of("abbandona"), ran);
    }

    private final class Playing implements Matches {

        @Override
        public boolean play(Player first, Player second) {
            return false;
        }

        @Override
        public boolean isPlaying(Player someone) {
            return playing.contains(someone);
        }
    }
}
