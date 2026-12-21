package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.Game;
import dev.cingano.dejarun.event.ToolUsed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

/**
 * Tells the game when a player uses a tool with the right mouse button, and keeps the tools in the hotbar:
 * they cannot be placed, dropped or moved, and whoever dies holding them finds them again on respawn.
 */
public final class ToolListener implements Listener {

    private final Game game;

    public ToolListener(Game game) {
        this.game = game;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ToolItems.toolOf(event.getItem()).ifPresent(tool -> use(event, tool));
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (ToolItems.isTool(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        boolean swapsTool = event.getClick() == ClickType.NUMBER_KEY
                && ToolItems.isTool(event.getWhoClicked().getInventory().getItem(event.getHotbarButton()));
        if (swapsTool || ToolItems.isTool(event.getCurrentItem()) || ToolItems.isTool(event.getCursor())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (ToolItems.isTool(event.getMainHandItem()) || ToolItems.isTool(event.getOffHandItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (event.getDrops().removeIf(ToolItems::isTool)) {
            event.setKeepInventory(true);
            event.getDrops().clear();
        }
    }

    private void use(PlayerInteractEvent event, String tool) {
        event.setCancelled(true);
        game.publish(new ToolUsed(new BukkitPlayer(event.getPlayer()), tool));
    }
}
