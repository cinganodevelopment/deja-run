package dev.cingano.dejarun.bukkit.scoreboard;

import dev.cingano.dejarun.api.sidebar.Sidebar;
import java.util.List;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * Each line is an entry of the objective made of a color code alone, which takes no room, with a team of its
 * own whose prefix is the text. So a line changes text without being taken away and put back, which would make
 * it flicker, and two lines can have the same text.
 */
final class ScoreboardSidebar implements Sidebar {

    private static final String LINE = "line";

    private final Player player;
    private final Scoreboard previous;
    private final Scoreboard scoreboard;
    private final Objective objective;
    private final Scoreboards scoreboards;
    private String title = "";
    private List<String> lines = List.of();

    ScoreboardSidebar(Player player, Scoreboard previous, Objective objective, Scoreboards scoreboards) {
        this.player = player;
        this.previous = previous;
        this.scoreboard = objective.getScoreboard();
        this.objective = objective;
        this.scoreboards = scoreboards;
    }

    @Override
    public void update(String newTitle, List<String> newLines) {
        if (!newTitle.equals(title)) {
            objective.setDisplayName(newTitle);
        }
        for (var index = 0; index < newLines.size(); index++) {
            if (index >= lines.size() || !newLines.get(index).equals(lines.get(index))) {
                line(index).setPrefix(newLines.get(index));
            }
            if (newLines.size() != lines.size()) {
                objective.getScore(entry(index)).setScore(newLines.size() - index);
            }
        }
        for (var index = newLines.size(); index < lines.size(); index++) {
            scoreboard.resetScores(entry(index));
        }
        title = newTitle;
        lines = List.copyOf(newLines);
    }

    @Override
    public void remove() {
        // Another plugin may have given the player a scoreboard of its own in the meantime.
        if (player.getScoreboard().equals(scoreboard)) {
            player.setScoreboard(previous);
        }
        scoreboards.close(scoreboard);
    }

    private Team line(int index) {
        Team team = scoreboard.getTeam(LINE + index);
        if (team == null) {
            team = scoreboard.registerNewTeam(LINE + index);
            team.addEntry(entry(index));
        }
        return team;
    }

    private static String entry(int index) {
        return ChatColor.values()[index].toString();
    }
}
