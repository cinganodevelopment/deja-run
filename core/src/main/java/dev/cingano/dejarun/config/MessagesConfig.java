package dev.cingano.dejarun.config;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The texts of {@code messages.yml}, with their {@code &} color codes already turned into chat colors, and
 * how long titles take to appear, stay and fade out, in ticks. A text written as a list keeps a line break
 * between its lines.
 */
public record MessagesConfig(Map<Message, String> texts, TitleTimes titleTimes) {

    public static final String FILE = "messages.yml";

    // Minecraft shows no more lines than this in the sidebar.
    private static final int SIDEBAR_LINES = 15;
    private static final Set<Message> SIDEBARS = EnumSet.of(
            Message.SIDEBAR_WAITING_LINES,
            Message.SIDEBAR_STARTING_LINES,
            Message.SIDEBAR_COUNTDOWN_LINES,
            Message.SIDEBAR_ROUND_LINES,
            Message.SIDEBAR_PAUSE_LINES);

    public MessagesConfig {
        texts = Map.copyOf(texts);
    }

    public static MessagesConfig from(Map<String, Object> values) {
        var section = new ConfigSection(FILE, values);
        var texts = new EnumMap<Message, String>(Message.class);
        for (Message message : Message.values()) {
            texts.put(message, ColorCodes.colored(section.lines(message.path())));
        }
        for (Message sidebar : SIDEBARS) {
            if (texts.get(sidebar).split("\n", -1).length > SIDEBAR_LINES) {
                throw section.invalid(sidebar.path(), "a list of at most " + SIDEBAR_LINES + " lines");
            }
        }
        var titleTimes = new TitleTimes(
                section.wholeNumber("title.fade-in", 0),
                section.wholeNumber("title.stay", 1),
                section.wholeNumber("title.fade-out", 0));
        return new MessagesConfig(texts, titleTimes);
    }

    public record TitleTimes(int fadeIn, int stay, int fadeOut) {
    }
}
