package dev.cingano.dejarun.bukkit.scoreboard;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;
import org.bukkit.scoreboard.Team.Option;

/**
 * The scoreboards that hold the teams of the plugin: the main one, which every player sees unless they are
 * given another, and one for each player with a sidebar, because a sidebar on the main scoreboard would be the
 * same for everybody. A player only sees the teams of their own scoreboard, and a team decides which ghosts
 * look translucent to whom, so every team is kept the same on all of them.
 */
public final class Scoreboards {

    private final ScoreboardManager manager;
    private final Scoreboard main;
    private final List<Scoreboard> personal = new ArrayList<>();
    private final Set<String> teams = new HashSet<>();

    public Scoreboards(ScoreboardManager manager) {
        this.manager = manager;
        this.main = manager.getMainScoreboard();
    }

    /**
     * Makes a team called {@code name} on every scoreboard.
     *
     * @return the new team of each scoreboard
     */
    public List<Team> register(String name) {
        // The main scoreboard is saved with the world, so a team can be left over from a server that
        // stopped without disabling the plugin.
        Team stale = main.getTeam(name);
        if (stale != null) {
            stale.unregister();
        }
        teams.add(name);
        var registered = new ArrayList<Team>();
        for (Scoreboard scoreboard : all()) {
            registered.add(scoreboard.registerNewTeam(name));
        }
        return registered;
    }

    /**
     * The team called {@code name} of each scoreboard.
     */
    public List<Team> team(String name) {
        var found = new ArrayList<Team>();
        for (Scoreboard scoreboard : all()) {
            found.add(scoreboard.getTeam(name));
        }
        return found;
    }

    public void unregister(String name) {
        for (Team team : team(name)) {
            team.unregister();
        }
        teams.remove(name);
    }

    /**
     * A new scoreboard for one player, with a copy of every team of the plugin.
     */
    Scoreboard open() {
        Scoreboard scoreboard = manager.getNewScoreboard();
        for (String name : teams) {
            copy(main.getTeam(name), scoreboard);
        }
        personal.add(scoreboard);
        return scoreboard;
    }

    void close(Scoreboard scoreboard) {
        personal.remove(scoreboard);
    }

    private List<Scoreboard> all() {
        var all = new ArrayList<Scoreboard>(personal);
        all.add(main);
        return all;
    }

    private static void copy(Team team, Scoreboard scoreboard) {
        Team copy = scoreboard.registerNewTeam(team.getName());
        copy.setColor(team.getColor());
        copy.setCanSeeFriendlyInvisibles(team.canSeeFriendlyInvisibles());
        for (Option option : Option.values()) {
            copy.setOption(option, team.getOption(option));
        }
        for (String entry : team.getEntries()) {
            copy.addEntry(entry);
        }
    }
}
