package dev.cingano.dejarun.message;

import dev.cingano.dejarun.api.platform.ChatButton;
import dev.cingano.dejarun.api.platform.ChatPart;
import dev.cingano.dejarun.api.platform.CommandSender;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Title;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.config.MessagesConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sends the texts of {@code messages.yml}, filling their {@code {name}} placeholders with the given values.
 * In the chat every line of a text is a message of its own, {@code <click:/command>label</click>} becomes a
 * button that runs the command and {@code <suggest:/command>label</suggest>} one that writes it in the chat
 * box. Pointing at a button shows what it does.
 */
public final class Messages {

    private static final Pattern BUTTON = Pattern.compile("<(click|suggest):(/[^>]+)>(.*?)</\\1>");

    private final MessagesConfig config;

    public Messages(MessagesConfig config) {
        this.config = config;
    }

    public void send(CommandSender receiver, Message message) {
        send(receiver, message, Map.of());
    }

    public void send(CommandSender receiver, Message message, Map<String, ?> values) {
        for (String line : lines(message, values)) {
            if (BUTTON.matcher(line).find()) {
                receiver.send(parts(line));
            } else {
                receiver.send(line);
            }
        }
    }

    public void title(Player player, Message title, Message subtitle, Map<String, ?> values) {
        show(player, format(title, values), format(subtitle, values));
    }

    public void subtitle(Player player, Message subtitle, Map<String, ?> values) {
        show(player, "", format(subtitle, values));
    }

    public void actionBar(Player player, Message message, Map<String, ?> values) {
        player.showActionBar(format(message, values));
    }

    /**
     * The text of {@code message} with its placeholders filled, for building longer texts out of it.
     */
    public String format(Message message, Map<String, ?> values) {
        String text = config.texts().get(message);
        for (Map.Entry<String, ?> value : values.entrySet()) {
            text = text.replace("{" + value.getKey() + "}", String.valueOf(value.getValue()));
        }
        return text;
    }

    /**
     * The lines of {@code message}, written in the file as a list or on one line, with their placeholders
     * filled.
     */
    public List<String> lines(Message message, Map<String, ?> values) {
        return List.of(format(message, values).split("\n", -1));
    }

    private List<ChatPart> parts(String line) {
        var parts = new ArrayList<ChatPart>();
        Matcher tag = BUTTON.matcher(line);
        var end = 0;
        while (tag.find()) {
            parts.add(new ChatPart(line.substring(end, tag.start()), Optional.empty()));
            parts.add(new ChatPart(tag.group(3), Optional.of(button(tag.group(1), tag.group(2)))));
            end = tag.end();
        }
        parts.add(new ChatPart(line.substring(end), Optional.empty()));
        return parts;
    }

    private ChatButton button(String tag, String command) {
        Map<String, String> values = Map.of("command", command);
        if (tag.equals("suggest")) {
            return new ChatButton(ChatButton.Action.SUGGEST, command, format(Message.BUTTON_SUGGEST, values));
        }
        return new ChatButton(ChatButton.Action.RUN, command, format(Message.BUTTON_RUN, values));
    }

    private void show(Player player, String title, String subtitle) {
        var times = config.titleTimes();
        player.showTitle(new Title(title, subtitle, times.fadeIn(), times.stay(), times.fadeOut()));
    }
}
