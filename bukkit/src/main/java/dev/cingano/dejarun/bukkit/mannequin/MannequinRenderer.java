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
import org.bukkit.ChatColor;
import org.bukkit.entity.Mannequin;

public final class MannequinRenderer implements GhostRenderer {

    private final GhostTeams teams;
    private final GhostsConfig config;

    public MannequinRenderer(Scoreboards scoreboards, GhostsConfig config) {
        this.teams = new GhostTeams(scoreboards, config.hideNames());
        this.config = config;
    }

    @Override
    public GhostBody spawn(World world, Position position, GhostLook look) {
        var location = BukkitWorld.location(world, position);
        var mannequin = location.getWorld().spawn(location, Mannequin.class, this::prepare);
        teams.join(look.viewer(), mannequin, ChatColor.valueOf(config.color(look.runner()).name()));
        return new MannequinBody(mannequin, world, look.viewer(), teams, BannerRenderer.banner(look.flag()));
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
}
