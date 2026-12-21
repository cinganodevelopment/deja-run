package dev.cingano.dejarun.bukkit.display;

import dev.cingano.dejarun.Game;
import dev.cingano.dejarun.bukkit.BukkitPlayer;
import dev.cingano.dejarun.event.PlayerClicked;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Tells the game when a player clicks, so that they press the menu button they point at. A click on a button
 * does nothing else.
 */
public final class ButtonListener implements Listener {

    private final Game game;

    public ButtonListener(Game game) {
        this.game = game;
    }

    @EventHandler
    public void onInteract(PlayerInteractEntityEvent event) {
        if (DisplayRenderer.isButton(event.getRightClicked())) {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) {
                click(event.getPlayer());
            }
        }
    }

    @EventHandler
    public void onHit(EntityDamageByEntityEvent event) {
        if (DisplayRenderer.isButton(event.getEntity())) {
            event.setCancelled(true);
            if (event.getDamager() instanceof Player player) {
                click(player);
            }
        }
    }

    /**
     * Seen at an angle, the boxes that catch the clicks and the line of sight the game follows do not match
     * exactly, so a left click at the air counts too.
     */
    @EventHandler
    public void onSwing(PlayerInteractEvent event) {
        if (event.getAction() == Action.LEFT_CLICK_AIR) {
            click(event.getPlayer());
        }
    }

    private void click(Player player) {
        game.publish(new PlayerClicked(new BukkitPlayer(player)));
    }
}
