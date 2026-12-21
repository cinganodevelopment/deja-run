package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.ChatInput;
import dev.cingano.dejarun.api.platform.Player;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The players whose chat lines go to the game. The chat runs on threads of its own, so the set is read from
 * them while the game changes it from the main thread.
 */
public final class ChatCapture implements ChatInput {

    private final Set<UUID> captured = ConcurrentHashMap.newKeySet();

    @Override
    public void capture(Player player) {
        captured.add(player.id());
    }

    @Override
    public void release(Player player) {
        captured.remove(player.id());
    }

    boolean isCaptured(UUID player) {
        return captured.contains(player);
    }
}
