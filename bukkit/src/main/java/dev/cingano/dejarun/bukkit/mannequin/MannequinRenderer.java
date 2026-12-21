package dev.cingano.dejarun.bukkit.mannequin;

import dev.cingano.dejarun.api.ghost.GhostBody;
import dev.cingano.dejarun.api.ghost.GhostLook;
import dev.cingano.dejarun.api.ghost.GhostRenderer;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.bukkit.BukkitWorld;
import dev.cingano.dejarun.bukkit.banner.BannerRenderer;
import dev.cingano.dejarun.bukkit.scoreboard.Scoreboards;
import dev.cingano.dejarun.config.GhostsConfig;
import java.util.Map;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

public final class MannequinRenderer implements GhostRenderer {

    private static final int RGB = 0xFFFFFF;

    private final GhostTeams teams;
    private final GhostsConfig config;
    private final Map<EquipmentSlot, ItemStack> armor;

    public MannequinRenderer(Scoreboards scoreboards, GhostsConfig config) {
        this.teams = new GhostTeams(scoreboards, config.hideNames());
        this.config = config;
        this.armor = config.armor() ? armor(Color.fromRGB(config.armorColor() & RGB)) : Map.of();
    }

    @Override
    public GhostBody spawn(World world, Position position, GhostLook look) {
        var location = BukkitWorld.location(world, position);
        var mannequin = location.getWorld().spawn(location, Mannequin.class, this::prepare);
        teams.join(look.viewer(), mannequin, ChatColor.valueOf(config.color(look.runner()).name()));
        return new MannequinBody(mannequin, world, look.viewer(), teams, BannerRenderer.banner(look.flag()), armor);
    }

    private void prepare(Mannequin mannequin) {
        mannequin.setPersistent(false);
        // The body is teleported every tick: with gravity it would sink a little in between.
        mannequin.setGravity(false);
        mannequin.setCollidable(false);
        mannequin.setInvulnerable(true);
        mannequin.setSilent(true);
        mannequin.setInvisible(true);
        mannequin.setGlowing(config.glowing());
        NpcLabel.hide(mannequin);
    }

    private static Map<EquipmentSlot, ItemStack> armor(Color color) {
        return Map.of(
                EquipmentSlot.HEAD, dyed(Material.LEATHER_HELMET, color),
                EquipmentSlot.CHEST, dyed(Material.LEATHER_CHESTPLATE, color),
                EquipmentSlot.LEGS, dyed(Material.LEATHER_LEGGINGS, color),
                EquipmentSlot.FEET, dyed(Material.LEATHER_BOOTS, color));
    }

    private static ItemStack dyed(Material material, Color color) {
        var item = new ItemStack(material);
        var meta = (LeatherArmorMeta) item.getItemMeta();
        meta.setColor(color);
        item.setItemMeta(meta);
        return item;
    }
}
