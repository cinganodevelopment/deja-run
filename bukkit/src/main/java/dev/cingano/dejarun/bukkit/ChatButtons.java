package dev.cingano.dejarun.bukkit;

import static net.md_5.bungee.api.chat.ClickEvent.Action.RUN_COMMAND;
import static net.md_5.bungee.api.chat.ClickEvent.Action.SUGGEST_COMMAND;
import static net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT;

import dev.cingano.dejarun.api.platform.ChatButton;
import dev.cingano.dejarun.api.platform.ChatPart;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.ChatColor;

/**
 * Turns the parts of a message into chat components, the parts with a button into components that can be
 * clicked and that show what they do when pointed at.
 */
final class ChatButtons {

    private ChatButtons() {
    }

    static BaseComponent[] components(List<ChatPart> parts) {
        var components = new ArrayList<BaseComponent>();
        var written = new StringBuilder();
        for (ChatPart part : parts) {
            // A component starts white: it takes the colors of the text before it, as one plain line would.
            String colors = ChatColor.getLastColors(written.toString());
            BaseComponent component = TextComponent.fromLegacy(colors + part.text());
            part.button().ifPresent(button -> attach(button, component));
            components.add(component);
            written.append(part.text());
        }
        return components.toArray(BaseComponent[]::new);
    }

    static String text(List<ChatPart> parts) {
        return parts.stream().map(ChatPart::text).collect(Collectors.joining());
    }

    private static void attach(ChatButton button, BaseComponent component) {
        ClickEvent.Action click = switch (button.action()) {
            case RUN -> RUN_COMMAND;
            case SUGGEST -> SUGGEST_COMMAND;
        };
        component.setClickEvent(new ClickEvent(click, button.command()));
        component.setHoverEvent(new HoverEvent(SHOW_TEXT, new Text(TextComponent.fromLegacy(button.hover()))));
    }
}
