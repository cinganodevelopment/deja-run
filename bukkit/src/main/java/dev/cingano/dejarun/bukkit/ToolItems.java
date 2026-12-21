package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.api.platform.Tool;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * The items that stand for the tools of the game. Each carries the id of its tool, so that it is told apart
 * from an ordinary item of the same material.
 */
final class ToolItems {

    private static final NamespacedKey TOOL = NamespacedKey.fromString("dejarun:tool");

    private ToolItems() {
    }

    static ItemStack create(Tool tool) {
        var item = new ItemStack(Material.getMaterial(tool.material()));
        var meta = item.getItemMeta();
        meta.setDisplayName(tool.name());
        meta.setLore(List.of(tool.description()));
        meta.addItemFlags(ItemFlag.values());
        meta.getPersistentDataContainer().set(TOOL, PersistentDataType.STRING, tool.id());
        item.setItemMeta(meta);
        return item;
    }

    /**
     * The id of the tool that {@code item} stands for, or empty if it is not a tool. {@code item} can be null,
     * as Bukkit gives an empty slot.
     */
    static Optional<String> toolOf(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }
        var data = item.getItemMeta().getPersistentDataContainer();
        return Optional.ofNullable(data.get(TOOL, PersistentDataType.STRING));
    }

    static boolean isTool(ItemStack item) {
        return toolOf(item).isPresent();
    }
}
