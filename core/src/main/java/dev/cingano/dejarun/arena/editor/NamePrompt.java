package dev.cingano.dejarun.arena.editor;

import static dev.cingano.dejarun.clock.GameClock.TICKS_PER_SECOND;

import dev.cingano.dejarun.ChatInput;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.message.Messages;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The administrators asked to write in the chat the name of the arena they want to create. The game waits for
 * one line, which nobody else sees, until the time runs out. Writing {@code annulla} gives up.
 */
final class NamePrompt {

    private static final String CANCEL = "annulla";

    private final ChatInput chat;
    private final Messages messages;
    private final int waitTicks;
    private final Map<UUID, Asked> asked = new HashMap<>();
    private int now;

    NamePrompt(ChatInput chat, Messages messages, int waitTicks) {
        this.chat = chat;
        this.messages = messages;
        this.waitTicks = waitTicks;
    }

    void ask(Player admin) {
        asked.put(admin.id(), new Asked(admin, now + waitTicks));
        chat.capture(admin);
        messages.send(admin, Message.EDITOR_NAME_PROMPT, Map.of("seconds", waitTicks / TICKS_PER_SECOND));
    }

    /**
     * The name {@code admin} wrote in {@code text}, if the game was waiting for it and they did not give up.
     */
    Optional<String> answer(Player admin, String text) {
        if (asked.remove(admin.id()) == null) {
            return Optional.empty();
        }
        chat.release(admin);
        String name = text.strip();
        if (name.equalsIgnoreCase(CANCEL)) {
            messages.send(admin, Message.EDITOR_NAME_CANCELLED);
            return Optional.empty();
        }
        return Optional.of(name);
    }

    void tick() {
        now++;
        Iterator<Asked> waiting = asked.values().iterator();
        while (waiting.hasNext()) {
            Asked admin = waiting.next();
            if (admin.until() <= now) {
                waiting.remove();
                chat.release(admin.player());
                messages.send(admin.player(), Message.EDITOR_NAME_EXPIRED);
            }
        }
    }

    void forget(Player admin) {
        if (asked.remove(admin.id()) != null) {
            chat.release(admin);
        }
    }

    void clear() {
        for (Asked admin : asked.values()) {
            chat.release(admin.player());
        }
        asked.clear();
    }

    private record Asked(Player player, int until) {
    }
}
