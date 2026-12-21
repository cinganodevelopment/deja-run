package dev.cingano.dejarun.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.config.MessagesConfig.TitleTimes;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MessagesConfigTest {

    @Test
    void colorCodesBecomeChatColors() {
        var values = everyText("testo");
        values.put("arena.deleted", "&7Fatto &Fora");

        assertEquals("§7Fatto §fora", MessagesConfig.from(values).texts().get(Message.ARENA_DELETED));
    }

    @Test
    void ampersandNotFollowedByAColorCodeStays() {
        var values = everyText("Tom & Jerry &z");

        assertEquals("Tom & Jerry &z", MessagesConfig.from(values).texts().get(Message.PLAYERS_ONLY));
    }

    @Test
    void listOfLinesBecomesOneTextWithLineBreaks() {
        var values = everyText("testo");
        values.put("help.header", List.of("", "&fDeja Run", "&7Ruba la bandiera"));

        assertEquals("\n§fDeja Run\n§7Ruba la bandiera", MessagesConfig.from(values).texts().get(Message.HELP_HEADER));
    }

    @Test
    void listWithSomethingOtherThanTextIsRejected() {
        var values = everyText("testo");
        values.put("help.footer", List.of("riga", 3));

        var error = assertThrows(InvalidConfigException.class, () -> MessagesConfig.from(values));

        assertEquals(
                "messages.yml: help.footer must be a text or a list of texts, found [riga, 3]",
                error.getMessage());
    }

    @Test
    void sidebarCanHaveFifteenLines() {
        var values = everyText("testo");
        values.put("sidebar.round.lines", Collections.nCopies(15, "riga"));

        assertEquals(15, MessagesConfig.from(values).texts().get(Message.SIDEBAR_ROUND_LINES).split("\n").length);
    }

    @Test
    void sidebarWithMoreLinesThanMinecraftShowsIsRejected() {
        var values = everyText("testo");
        values.put("sidebar.pause.lines", Collections.nCopies(16, "riga"));

        var error = assertThrows(InvalidConfigException.class, () -> MessagesConfig.from(values));

        assertTrue(error.getMessage().startsWith(
                "messages.yml: sidebar.pause.lines must be a list of at most 15 lines"));
    }

    @Test
    void readsTheTitleTimes() {
        var config = MessagesConfig.from(everyText("testo"));

        assertEquals(new TitleTimes(0, 30, 10), config.titleTimes());
    }

    @Test
    void missingTextIsRejected() {
        Map<String, Object> values = Map.of("help.header", "Deja Run");

        var error = assertThrows(InvalidConfigException.class, () -> MessagesConfig.from(values));

        assertEquals("messages.yml: help.play must be a text or a list of texts, found null", error.getMessage());
    }

    private static Map<String, Object> everyText(String text) {
        var values = new HashMap<String, Object>();
        for (Message message : Message.values()) {
            values.put(message.path(), text);
        }
        values.put("title.fade-in", 0);
        values.put("title.stay", 30);
        values.put("title.fade-out", 10);
        return values;
    }
}
