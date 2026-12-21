package dev.cingano.dejarun.config;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The statistics file: the results of every player who played a match, by the id of their account.
 */
public record StatsConfig(Map<UUID, PlayerStats> players) {

    public static final String FILE = "stats.yml";

    private static final String NAME = ".name";

    public StatsConfig {
        players = Map.copyOf(players);
    }

    public static StatsConfig from(Map<String, Object> values) {
        var section = new ConfigSection(FILE, values);
        var players = new HashMap<UUID, PlayerStats>();
        for (String path : values.keySet()) {
            if (path.endsWith(NAME)) {
                String id = path.substring(0, path.length() - NAME.length());
                var stats = new PlayerStats(
                        section.text(id + NAME),
                        section.wholeNumber(id + ".played", 0),
                        section.wholeNumber(id + ".won", 0),
                        section.wholeNumber(id + ".points", 0));
                players.put(id(section, id), stats);
            }
        }
        return new StatsConfig(players);
    }

    /**
     * The values to write in the statistics file, by their dotted path.
     */
    public Map<String, Object> values() {
        var values = new LinkedHashMap<String, Object>();
        for (Map.Entry<UUID, PlayerStats> player : players.entrySet()) {
            String id = player.getKey().toString();
            values.put(id + NAME, player.getValue().name());
            values.put(id + ".played", player.getValue().played());
            values.put(id + ".won", player.getValue().won());
            values.put(id + ".points", player.getValue().points());
        }
        return values;
    }

    private static UUID id(ConfigSection section, String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw section.invalid(id + NAME, "under the id of a player account");
        }
    }

    /**
     * The results of a player: matches played and won, points scored. {@code name} is the last name the
     * player played with.
     */
    public record PlayerStats(String name, int played, int won, int points) {

        public PlayerStats afterMatch(String name, boolean won, int points) {
            return new PlayerStats(name, played + 1, this.won + (won ? 1 : 0), this.points + points);
        }
    }
}
