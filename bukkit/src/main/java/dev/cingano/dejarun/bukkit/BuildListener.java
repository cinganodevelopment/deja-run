package dev.cingano.dejarun.bukkit;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;

/**
 * Stops whoever has no permission to build from breaking and placing blocks, buckets included, whatever their game
 * mode is.
 */
public final class BuildListener implements Listener {

    private static final String PERMISSION = "dejarun.build";

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        check(event.getPlayer(), event);
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        check(event.getPlayer(), event);
    }

    @EventHandler
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        check(event.getPlayer(), event);
    }

    @EventHandler
    public void onBucketFill(PlayerBucketFillEvent event) {
        check(event.getPlayer(), event);
    }

    private static void check(Player player, Cancellable event) {
        if (!player.hasPermission(PERMISSION)) {
            event.setCancelled(true);
        }
    }
}
