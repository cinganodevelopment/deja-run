package dev.cingano.dejarun.bukkit.mannequin;

import dev.cingano.dejarun.api.ghost.GhostBody;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.bukkit.BukkitWorld;
import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.ItemStack;

final class MannequinBody implements GhostBody {

    private final Mannequin mannequin;
    private final World world;
    private final Player viewer;
    private final GhostTeams teams;
    private final ItemStack flag;
    private boolean carryingFlag;

    MannequinBody(Mannequin mannequin, World world, Player viewer, GhostTeams teams, ItemStack flag) {
        this.mannequin = mannequin;
        this.world = world;
        this.viewer = viewer;
        this.teams = teams;
        this.flag = flag;
    }

    @Override
    public void moveTo(Step step) {
        mannequin.teleport(BukkitWorld.location(world, step.position()));
        if (step.carriesFlag() != carryingFlag) {
            carryingFlag = step.carriesFlag();
            mannequin.getEquipment().setHelmet(carryingFlag ? flag : null);
        }
    }

    @Override
    public void remove() {
        teams.leave(viewer, mannequin);
        mannequin.remove();
    }
}
