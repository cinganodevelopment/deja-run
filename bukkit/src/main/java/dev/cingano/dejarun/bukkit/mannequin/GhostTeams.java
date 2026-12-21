package dev.cingano.dejarun.bukkit.mannequin;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.bukkit.scoreboard.Scoreboards;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;
import org.bukkit.scoreboard.Team;
import org.bukkit.scoreboard.Team.Option;
import org.bukkit.scoreboard.Team.OptionStatus;

/**
 * One scoreboard team per viewer, holding the viewer and the ghosts meant for them. Minecraft draws an
 * invisible entity as translucent only for players on its own team that can see friendly invisibles,
 * so the viewer sees these ghosts and nobody else does. The glow of an entity takes the color of its team,
 * and so does the name of the viewer while they are in it, unless the team hides it.
 */
final class GhostTeams {

    private final Scoreboards scoreboards;
    private final OptionStatus nameTags;
    private final Set<UUID> viewers = new HashSet<>();

    GhostTeams(Scoreboards scoreboards, boolean hideNames) {
        this.scoreboards = scoreboards;
        this.nameTags = hideNames ? OptionStatus.NEVER : OptionStatus.ALWAYS;
    }

    void join(Player viewer, Entity ghost, ChatColor color) {
        if (viewers.add(viewer.id())) {
            for (Team team : scoreboards.register(name(viewer))) {
                team.setCanSeeFriendlyInvisibles(true);
                team.setOption(Option.NAME_TAG_VISIBILITY, nameTags);
                team.addEntry(viewer.name());
            }
        }
        for (Team team : scoreboards.team(name(viewer))) {
            team.setColor(color);
            team.addEntry(ghost.getUniqueId().toString());
        }
    }

    void leave(Player viewer, Entity ghost) {
        if (!viewers.contains(viewer.id())) {
            return;
        }
        var onlyViewerLeft = false;
        for (Team team : scoreboards.team(name(viewer))) {
            team.removeEntry(ghost.getUniqueId().toString());
            onlyViewerLeft = team.getSize() <= 1;
        }
        // Dropping the team also takes the viewer out of it.
        if (onlyViewerLeft) {
            scoreboards.unregister(name(viewer));
            viewers.remove(viewer.id());
        }
    }

    private static String name(Player viewer) {
        return "dejarun_" + viewer.id();
    }
}
