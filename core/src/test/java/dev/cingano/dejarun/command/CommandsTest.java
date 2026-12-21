package dev.cingano.dejarun.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.platform.ChatPart;
import dev.cingano.dejarun.api.platform.CommandSender;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CommandsTest {

    private final Commands commands = new Commands(TestMessages.create());
    private final List<String> ran = new ArrayList<>();
    private final FakePlayer player = new FakePlayer();

    @Test
    void subcommandRunsForThePlayerWhoSentIt() {
        commands.registerForPlayers("test watch", Permission.PLAY, (sender, args) -> ran.add(sender.name()));

        commands.dispatch(player, List.of("test", "watch"));

        assertEquals(List.of(player.name()), ran);
    }

    @Test
    void subcommandIgnoresCase() {
        commands.register("test", Permission.PLAY, (sender, args) -> ran.add("test"));

        commands.dispatch(player, List.of("TEST"));

        assertEquals(List.of("test"), ran);
    }

    @Test
    void wordsAfterTheNameArePassedToTheSubcommand() {
        commands.register("arena vai", Permission.PLAY, (sender, args) -> ran.addAll(args));

        commands.dispatch(player, List.of("arena", "vai", "Lobby", "1"));

        assertEquals(List.of("Lobby", "1"), ran);
    }

    @Test
    void longestMatchingNameWins() {
        commands.register("arena", Permission.PLAY, (sender, args) -> ran.add("arena"));
        commands.register("arena lista", Permission.PLAY, (sender, args) -> ran.add("arena lista"));

        commands.dispatch(player, List.of("arena", "lista"));
        commands.dispatch(player, List.of("arena", "altro"));

        assertEquals(List.of("arena lista", "arena"), ran);
    }

    @Test
    void unknownSubcommandIsNamedWithAButtonToTheHelp() {
        var messages = TestMessages.create(Map.of(
                Message.UNKNOWN_COMMAND, "{command} non esiste <click:/dejarun aiuto>[Aiuto]</click>"));
        var named = new Commands(messages);
        named.register("test", Permission.PLAY, (sender, args) -> ran.add("test"));

        named.dispatch(player, List.of("tset", "uno"));

        assertEquals(List.of(), ran);
        assertEquals(List.of("tset non esiste [Aiuto]"), player.received);
        assertEquals("/dejarun aiuto", player.buttons.getFirst().command());
    }

    @Test
    void commandAloneShowsTheHelp() {
        commands.dispatch(player, List.of());

        assertEquals(List.of("HELP_HEADER", "HELP_PLAY", "HELP_ADMIN", "HELP_FOOTER"), player.received);
    }

    @Test
    void commandAloneRunsTheMainSubcommandForAPlayer() {
        commands.registerMain((sender, args) -> ran.add("main " + sender.name()));

        commands.dispatch(player, List.of());

        assertEquals(List.of("main Runner"), ran);
        assertEquals(List.of(), player.received);
    }

    @Test
    void consoleGetsTheHelpEvenWithAMainSubcommand() {
        commands.registerMain((sender, args) -> ran.add("main"));
        var console = new Console();

        commands.dispatch(console, List.of());

        assertEquals(List.of(), ran);
        assertEquals(List.of("HELP_HEADER", "HELP_PLAY", "HELP_ADMIN", "HELP_FOOTER"), console.received);
    }

    @Test
    void subcommandIsAllowedOnlyWithItsPermission() {
        commands.register("reload", Permission.ADMIN, (sender, args) -> ran.add("reload"));
        player.denied.add(Permission.ADMIN.node());

        assertFalse(commands.allows(player, "reload"));
        assertTrue(commands.allows(player, "aiuto"));
    }

    @Test
    void helpCanBeAskedForByName() {
        commands.dispatch(player, List.of("aiuto"));

        assertEquals(List.of("HELP_HEADER", "HELP_PLAY", "HELP_ADMIN", "HELP_FOOTER"), player.received);
    }

    @Test
    void helpLeavesOutThePartsOfPermissionsTheSenderLacks() {
        player.denied.add(Permission.ADMIN.node());

        commands.dispatch(player, List.of());

        assertEquals(List.of("HELP_HEADER", "HELP_PLAY", "HELP_FOOTER"), player.received);
    }

    @Test
    void senderWithoutThePermissionCannotRunTheSubcommand() {
        commands.register("reload", Permission.ADMIN, (sender, args) -> ran.add("reload"));
        player.denied.add(Permission.ADMIN.node());

        commands.dispatch(player, List.of("reload"));

        assertEquals(List.of(), ran);
        assertEquals(List.of("NO_PERMISSION"), player.received);
    }

    @Test
    void consoleCannotRunAPlayerSubcommand() {
        commands.registerForPlayers("test", Permission.PLAY, (sender, args) -> ran.add("test"));
        var console = new Console();

        commands.dispatch(console, List.of("test"));

        assertEquals(List.of(), ran);
        assertEquals(List.of("PLAYERS_ONLY"), console.received);
    }

    @Test
    void completionSuggestsTheNextWordOfTheSubcommands() {
        commands.register("arena", Permission.PLAY, (sender, args) -> ran.add("arena"));
        commands.register("arena lista", Permission.PLAY, (sender, args) -> ran.add("arena lista"));
        commands.register("arena elimina", Permission.PLAY, (sender, args) -> ran.add("arena elimina"));
        commands.register("sfida", Permission.PLAY, (sender, args) -> ran.add("sfida"));

        assertEquals(List.of("aiuto", "arena", "sfida"), commands.complete(player, List.of("")));
        assertEquals(List.of("lista"), commands.complete(player, List.of("ARENA", "L")));
    }

    @Test
    void completionLeavesOutWhatTheSenderCannotRun() {
        commands.register("reload", Permission.ADMIN, (sender, args) -> ran.add("reload"));
        player.denied.add(Permission.ADMIN.node());

        assertEquals(List.of(), commands.complete(player, List.of("re")));
    }

    @Test
    void wordsAfterTheNameAreSuggestedByTheSubcommand() {
        commands.register(
                "sfida",
                Permission.PLAY,
                (sender, args) -> ran.add("sfida"),
                (sender, index) -> index == 0 ? List.of("Alice", "Bob") : List.of());

        assertEquals(List.of("Alice"), commands.complete(player, List.of("sfida", "a")));
        assertEquals(List.of(), commands.complete(player, List.of("sfida", "Alice", "")));
    }

    private static final class Console implements CommandSender {

        private final List<String> received = new ArrayList<>();

        @Override
        public void send(String text) {
            received.add(text);
        }

        @Override
        public void send(List<ChatPart> parts) {
            received.add(parts.toString());
        }

        @Override
        public boolean hasPermission(String permission) {
            return true;
        }
    }
}
