package dev.cingano.dejarun.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.cingano.dejarun.api.platform.ChatButton;
import dev.cingano.dejarun.api.platform.ChatButton.Action;
import dev.cingano.dejarun.api.platform.ChatPart;
import java.util.List;
import java.util.Optional;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.junit.jupiter.api.Test;

class ChatButtonsTest {

    @Test
    void buttonRunsItsCommandAndShowsWhatItDoes() {
        var visit = new ChatButton(Action.RUN, "/dejarun arena tp tunnel", "§7Go to tunnel");
        var parts = List.of(new ChatPart("§7Arena ", Optional.empty()), new ChatPart("[Teleport]", Optional.of(visit)));

        BaseComponent button = ChatButtons.components(parts)[1];

        assertEquals(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/dejarun arena tp tunnel"), button.getClickEvent());
        var hover = (Text) button.getHoverEvent().getContents().getFirst();
        assertEquals("Go to tunnel", TextComponent.toPlainText((BaseComponent[]) hover.getValue()));
    }

    @Test
    void suggestionWritesItsCommandInTheChatBox() {
        var challenge = new ChatButton(Action.SUGGEST, "/dejarun challenge ", "§7Type");

        BaseComponent button = ChatButtons.components(List.of(new ChatPart("challenge", Optional.of(challenge))))[0];

        assertEquals(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/dejarun challenge "), button.getClickEvent());
    }

    @Test
    void textWithoutButtonCannotBeClicked() {
        BaseComponent text = ChatButtons.components(List.of(new ChatPart("§7Arenas", Optional.empty())))[0];

        assertNull(text.getClickEvent());
        assertNull(text.getHoverEvent());
    }
}
