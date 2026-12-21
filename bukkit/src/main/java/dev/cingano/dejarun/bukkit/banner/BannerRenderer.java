package dev.cingano.dejarun.bukkit.banner;

import dev.cingano.dejarun.api.flag.FlagBody;
import dev.cingano.dejarun.api.flag.FlagRenderer;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.bukkit.BukkitPlayer;
import dev.cingano.dejarun.bukkit.BukkitWorld;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public final class BannerRenderer implements FlagRenderer {

    private static final double HEIGHT_OVER_BASE = 1.5;

    private final Plugin plugin;

    /**
     * {@code plugin} shows the flags of a preview to their viewer, as Bukkit wants for an entity hidden from
     * everyone else.
     */
    public BannerRenderer(Plugin plugin) {
        this.plugin = plugin;
    }

    public static ItemStack banner(DyeColor color) {
        return new ItemStack(Material.valueOf(color.name() + "_BANNER"));
    }

    @Override
    public FlagBody place(World world, Position base, DyeColor color) {
        var banner = banner(color);
        return new BannerBody(spawn(world, base, banner, true), banner);
    }

    @Override
    public FlagBody preview(Player viewer, World world, Position base, DyeColor color) {
        var banner = banner(color);
        ItemDisplay display = spawn(world, base, banner, false);
        BukkitPlayer.unwrap(viewer).showEntity(plugin, display);
        return new BannerBody(display, banner);
    }

    private static ItemDisplay spawn(World world, Position base, ItemStack banner, boolean visible) {
        var location = BukkitWorld.location(world, base).add(0, HEIGHT_OVER_BASE, 0);
        return location.getWorld().spawn(location, ItemDisplay.class, display -> prepare(display, banner, visible));
    }

    private static void prepare(ItemDisplay display, ItemStack banner, boolean visible) {
        display.setPersistent(false);
        display.setVisibleByDefault(visible);
        display.setItemStack(banner);
        display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        display.setBillboard(Display.Billboard.VERTICAL);
    }
}
