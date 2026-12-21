package dev.cingano.dejarun.message;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.platform.ChatButton;
import dev.cingano.dejarun.api.platform.ChatButton.Action;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestMessages;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MessagesTest {

    private final FakePlayer player = new FakePlayer();

    @Test
    void placeholdersAreFilled() {
        var messages = TestMessages.create(Map.of(Message.ARENA_DELETED, "Arena {arena} deleted"));

        messages.send(player, Message.ARENA_DELETED, Map.of("arena", "corridor"));

        assertEquals(List.of("Arena corridor deleted"), player.received);
        assertEquals(List.of(), player.buttons);
    }

    @Test
    void clickTagsBecomeButtonsThatRunTheCommand() {
        var messages = TestMessages.create(Map.of(
                Message.ARENA_LIST_ENTRY,
                "{arena} <click:/dejarun arena tp {arena}>[Teleport]</click> "
                        + "<click:/dejarun arena delete {arena}>[X]</click>!",
                Message.BUTTON_RUN,
                "Run {command}"));

        messages.send(player, Message.ARENA_LIST_ENTRY, Map.of("arena", "tunnel"));

        assertEquals(List.of("tunnel [Teleport] [X]!"), player.received);
        var visit = new ChatButton(Action.RUN, "/dejarun arena tp tunnel", "Run /dejarun arena tp tunnel");
        var delete = new ChatButton(Action.RUN, "/dejarun arena delete tunnel", "Run /dejarun arena delete tunnel");
        assertEquals(List.of(visit, delete), player.buttons);
    }

    @Test
    void suggestTagsBecomeButtonsThatWriteTheCommandInTheChatBox() {
        var messages = TestMessages.create(Map.of(
                Message.CHALLENGE_USAGE,
                "Usage: <suggest:/dejarun challenge >/dejarun challenge <player></suggest>",
                Message.BUTTON_SUGGEST,
                "Type {command}"));

        messages.send(player, Message.CHALLENGE_USAGE);

        assertEquals(List.of("Usage: /dejarun challenge <player>"), player.received);
        var button = new ChatButton(Action.SUGGEST, "/dejarun challenge ", "Type /dejarun challenge ");
        assertEquals(List.of(button), player.buttons);
    }

    @Test
    void everyLineIsSentOnItsOwn() {
        var messages = TestMessages.create(Map.of(
                Message.HELP_HEADER,
                "\nDeja Run\n<click:/dejarun top>/dejarun top</click>"));

        messages.send(player, Message.HELP_HEADER);

        assertEquals(List.of("", "Deja Run", "/dejarun top"), player.received);
        assertEquals(1, player.buttons.size());
    }

    @Test
    void linesComeWithTheirPlaceholdersFilled() {
        var messages = TestMessages.create(Map.of(Message.SIDEBAR_ROUND_LINES, "Round {round}\n\nTime {seconds}"));

        var lines = messages.lines(Message.SIDEBAR_ROUND_LINES, Map.of("round", 2, "seconds", 14));

        assertEquals(List.of("Round 2", "", "Time 14"), lines);
    }
}
