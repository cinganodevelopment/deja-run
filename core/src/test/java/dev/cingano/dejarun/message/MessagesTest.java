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
        var messages = TestMessages.create(Map.of(Message.ARENA_DELETED, "Arena {arena} eliminata"));

        messages.send(player, Message.ARENA_DELETED, Map.of("arena", "corridoio"));

        assertEquals(List.of("Arena corridoio eliminata"), player.received);
        assertEquals(List.of(), player.buttons);
    }

    @Test
    void clickTagsBecomeButtonsThatRunTheCommand() {
        var messages = TestMessages.create(Map.of(
                Message.ARENA_LIST_ENTRY,
                "{arena} <click:/dejarun arena vai {arena}>[Vai]</click> "
                        + "<click:/dejarun arena elimina {arena}>[X]</click>!",
                Message.BUTTON_RUN,
                "Esegui {command}"));

        messages.send(player, Message.ARENA_LIST_ENTRY, Map.of("arena", "ponte"));

        assertEquals(List.of("ponte [Vai] [X]!"), player.received);
        var visit = new ChatButton(Action.RUN, "/dejarun arena vai ponte", "Esegui /dejarun arena vai ponte");
        var delete = new ChatButton(Action.RUN, "/dejarun arena elimina ponte", "Esegui /dejarun arena elimina ponte");
        assertEquals(List.of(visit, delete), player.buttons);
    }

    @Test
    void suggestTagsBecomeButtonsThatWriteTheCommandInTheChatBox() {
        var messages = TestMessages.create(Map.of(
                Message.CHALLENGE_USAGE,
                "Uso: <suggest:/dejarun sfida >/dejarun sfida <giocatore></suggest>",
                Message.BUTTON_SUGGEST,
                "Scrivi {command}"));

        messages.send(player, Message.CHALLENGE_USAGE);

        assertEquals(List.of("Uso: /dejarun sfida <giocatore>"), player.received);
        var button = new ChatButton(Action.SUGGEST, "/dejarun sfida ", "Scrivi /dejarun sfida ");
        assertEquals(List.of(button), player.buttons);
    }

    @Test
    void everyLineIsSentOnItsOwn() {
        var messages = TestMessages.create(Map.of(
                Message.HELP_HEADER,
                "\nDeja Run\n<click:/dejarun classifica>/dejarun classifica</click>"));

        messages.send(player, Message.HELP_HEADER);

        assertEquals(List.of("", "Deja Run", "/dejarun classifica"), player.received);
        assertEquals(1, player.buttons.size());
    }

    @Test
    void linesComeWithTheirPlaceholdersFilled() {
        var messages = TestMessages.create(Map.of(Message.SIDEBAR_ROUND_LINES, "Round {round}\n\nTempo {seconds}"));

        var lines = messages.lines(Message.SIDEBAR_ROUND_LINES, Map.of("round", 2, "seconds", 14));

        assertEquals(List.of("Round 2", "", "Tempo 14"), lines);
    }
}
