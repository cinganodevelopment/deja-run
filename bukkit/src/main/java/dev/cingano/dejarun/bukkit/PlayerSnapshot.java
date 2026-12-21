package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.api.platform.SavedState;
import java.util.Collection;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;

final class PlayerSnapshot implements SavedState {

    private final Player player;
    private final InventorySnapshot inventory;
    private final Collection<PotionEffect> effects;
    private final GameMode gameMode;
    private final boolean allowFlight;
    private final boolean flying;
    private final boolean invulnerable;
    private final boolean canPickupItems;
    private final int foodLevel;
    private final float saturation;
    private final Location location;

    PlayerSnapshot(Player player) {
        this.player = player;
        this.inventory = new InventorySnapshot(player);
        this.effects = player.getActivePotionEffects();
        this.gameMode = player.getGameMode();
        this.allowFlight = player.getAllowFlight();
        this.flying = player.isFlying();
        this.invulnerable = player.isInvulnerable();
        this.canPickupItems = player.getCanPickupItems();
        this.foodLevel = player.getFoodLevel();
        this.saturation = player.getSaturation();
        this.location = player.getLocation();
    }

    @Override
    public void restore() {
        inventory.restore();
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        player.addPotionEffects(effects);
        player.setGameMode(gameMode);
        player.setInvulnerable(invulnerable);
        player.setCanPickupItems(canPickupItems);
        player.setFoodLevel(foodLevel);
        player.setSaturation(saturation);
        player.setFallDistance(0);
        player.teleport(location);
        // Changing the game mode resets flight, so it comes back last.
        player.setAllowFlight(allowFlight);
        player.setFlying(flying);
    }
}
