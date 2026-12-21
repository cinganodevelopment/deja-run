package dev.cingano.dejarun;

import dev.cingano.dejarun.api.platform.Player;

/**
 * What players write in the chat when the game asks them for something, such as the name of a new arena.
 * While the game waits for a player, each line they write reaches it as a {@code ChatTyped} event, and nobody
 * sees it in the chat.
 */
public interface ChatInput {

    /**
     * Sends the next lines {@code player} writes to the game instead of the chat.
     */
    void capture(Player player);

    /**
     * Gives the chat of {@code player} back to the other players.
     */
    void release(Player player);
}
