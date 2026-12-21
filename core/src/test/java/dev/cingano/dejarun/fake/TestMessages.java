package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.config.MessagesConfig;
import dev.cingano.dejarun.config.MessagesConfig.TitleTimes;
import dev.cingano.dejarun.message.Messages;
import java.util.EnumMap;
import java.util.Map;

/**
 * Messages whose text is the name of the message, so that tests can tell which one was sent.
 */
public final class TestMessages {

    private TestMessages() {
    }

    public static Messages create() {
        return create(Map.of());
    }

    /**
     * Messages whose text is the name of the message, except for those in {@code texts}.
     */
    public static Messages create(Map<Message, String> texts) {
        var all = new EnumMap<Message, String>(Message.class);
        for (Message message : Message.values()) {
            all.put(message, texts.getOrDefault(message, message.name()));
        }
        return new Messages(new MessagesConfig(all, new TitleTimes(0, 20, 5)));
    }
}
