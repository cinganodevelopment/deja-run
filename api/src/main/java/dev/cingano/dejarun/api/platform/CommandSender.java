package dev.cingano.dejarun.api.platform;

import java.util.List;

/**
 * Whoever runs a command: a player or the server console.
 */
public interface CommandSender {

    /**
     * Shows {@code text} in the chat or in the console. Chat colors are written with the {@code §} sign.
     */
    void send(String text);

    /**
     * Shows a message made of {@code parts} in the chat, where the parts with a button can be clicked. The
     * console only gets the text.
     */
    void send(List<ChatPart> parts);

    /**
     * Whether the server grants this sender the permission named {@code permission}, such as
     * {@code dejarun.play}.
     */
    boolean hasPermission(String permission);
}
