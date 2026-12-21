package dev.cingano.dejarun.bukkit.mannequin;

import dev.cingano.dejarun.api.ghost.GhostBody;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.bukkit.BukkitPlayer;
import dev.cingano.dejarun.bukkit.BukkitWorld;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * A ghost drawn as an invisible {@link Mannequin}. Minecraft draws an invisible body as a faint veil even for
 * the players on its team, so the viewer is also sent a set of armor that only they see.
 */
final class MannequinBody implements GhostBody {

    // The client loses armor sent to it alone when the server updates the real equipment, as it does when the
    // flag comes or goes, and when the mannequin goes out of its range: sending it every second puts it back.
    private static final int ARMOR_EVERY_MOVES = 20;

    private final Mannequin mannequin;
    private final World world;
    private final Player viewer;
    private final GhostTeams teams;
    private final ItemStack flag;
    private final Map<EquipmentSlot, ItemStack> armor;
    private boolean carryingFlag;
    private int moves;

    MannequinBody(
            Mannequin mannequin,
            World world,
            Player viewer,
            GhostTeams teams,
            ItemStack flag,
            Map<EquipmentSlot, ItemStack> armor) {
        this.mannequin = mannequin;
        this.world = world;
        this.viewer = viewer;
        this.teams = teams;
        this.flag = flag;
        this.armor = armor;
    }

    @Override
    public void moveTo(Step step) {
        mannequin.teleport(BukkitWorld.location(world, step.position()));
        if (step.carriesFlag() != carryingFlag) {
            carryingFlag = step.carriesFlag();
            mannequin.getEquipment().setHelmet(carryingFlag ? flag : null);
        }
        if (!armor.isEmpty() && moves % ARMOR_EVERY_MOVES == 0) {
            showArmor();
        }
        moves++;
    }

    @Override
    public void remove() {
        teams.leave(viewer, mannequin);
        mannequin.remove();
    }

    private void showArmor() {
        var worn = new EnumMap<>(armor);
        if (carryingFlag) {
            worn.put(EquipmentSlot.HEAD, flag);
        }
        BukkitPlayer.unwrap(viewer).sendEquipmentChange(mannequin, worn);
    }
}
