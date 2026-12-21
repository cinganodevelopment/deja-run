package dev.cingano.dejarun.bukkit.banner;

import dev.cingano.dejarun.api.flag.FlagBody;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.bukkit.BukkitPlayer;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

final class BannerBody implements FlagBody {

    private final ItemDisplay display;
    private final ItemStack banner;
    private final ItemStack worn;
    private org.bukkit.entity.Player carrier;

    BannerBody(ItemDisplay display, ItemStack banner) {
        this.display = display;
        this.banner = banner;
        this.worn = worn(banner);
    }

    @Override
    public void carry(Player carrier) {
        this.carrier = BukkitPlayer.unwrap(carrier);
        this.carrier.getInventory().setHelmet(worn);
        display.setItemStack(null);
    }

    @Override
    public void standAtBase() {
        takeOff();
        display.setItemStack(banner);
    }

    @Override
    public void remove() {
        takeOff();
        display.remove();
    }

    private void takeOff() {
        if (carrier != null) {
            carrier.getInventory().setHelmet(null);
            carrier = null;
        }
    }

    // Curse of binding keeps the carrier from taking the banner off their head and dropping it.
    private static ItemStack worn(ItemStack banner) {
        var worn = banner.clone();
        var meta = worn.getItemMeta();
        meta.addEnchant(Enchantment.BINDING_CURSE, 1, true);
        meta.setEnchantmentGlintOverride(false);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        worn.setItemMeta(meta);
        return worn;
    }
}
