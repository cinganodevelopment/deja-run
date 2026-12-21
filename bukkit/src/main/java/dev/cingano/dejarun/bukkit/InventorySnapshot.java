package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.api.platform.SavedState;
import java.util.Arrays;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class InventorySnapshot implements SavedState {

    private final Player player;
    private final ItemStack[] contents;

    InventorySnapshot(Player player) {
        this.player = player;
        this.contents = Arrays.stream(player.getInventory().getContents())
                .map(item -> item == null ? null : item.clone())
                .toArray(ItemStack[]::new);
    }

    @Override
    public void restore() {
        player.getInventory().setContents(contents);
    }
}
