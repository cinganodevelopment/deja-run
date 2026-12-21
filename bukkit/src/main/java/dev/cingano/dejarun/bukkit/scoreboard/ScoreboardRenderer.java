package dev.cingano.dejarun.bukkit.scoreboard;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.sidebar.Sidebar;
import dev.cingano.dejarun.api.sidebar.SidebarRenderer;
import dev.cingano.dejarun.bukkit.BukkitPlayer;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

/**
 * Sidebars made of the sidebar slot of a scoreboard that belongs to the player alone.
 */
public final class ScoreboardRenderer implements SidebarRenderer {

    private static final String OBJECTIVE = "dejarun";

    private final Scoreboards scoreboards;

    public ScoreboardRenderer(Scoreboards scoreboards) {
        this.scoreboards = scoreboards;
    }

    @Override
    public Sidebar show(Player viewer) {
        var player = BukkitPlayer.unwrap(viewer);
        Scoreboard previous = player.getScoreboard();
        Scoreboard scoreboard = scoreboards.open();
        Objective objective = scoreboard.registerNewObjective(OBJECTIVE, Criteria.DUMMY, "");
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        SidebarNumbers.hide(objective);
        player.setScoreboard(scoreboard);
        return new ScoreboardSidebar(player, previous, objective, scoreboards);
    }
}
