package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.Game;
import dev.cingano.dejarun.event.ChatTyped;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.Plugin;

/**
 * Takes out of the chat the lines of the players the game is waiting for, and hands them to the game on the
 * main thread, where the game runs.
 */
public final class ChatListener implements Listener {

    private final Plugin plugin;
    private final Game game;
    private final ChatCapture capture;

    public ChatListener(Plugin plugin, Game game, ChatCapture capture) {
        this.plugin = plugin;
        this.game = game;
        this.capture = capture;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (capture.isCaptured(player.getUniqueId())) {
            event.setCancelled(true);
            var typed = new ChatTyped(new BukkitPlayer(player), event.getMessage());
            plugin.getServer().getScheduler().runTask(plugin, () -> game.publish(typed));
        }
    }
}
