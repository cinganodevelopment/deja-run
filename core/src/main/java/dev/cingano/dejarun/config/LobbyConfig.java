package dev.cingano.dejarun.config;

import dev.cingano.dejarun.api.platform.Position;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The file with the world of the lobby and the point where players arrive in it.
 */
public record LobbyConfig(String world, Position spawn) {

    public static final String FILE = "lobby.yml";

    private static final String SPAWN = "spawn";

    /**
     * Reads the file, empty if the lobby was never set.
     */
    public static Optional<LobbyConfig> from(Map<String, Object> values) {
        if (values.isEmpty()) {
            return Optional.empty();
        }
        var section = new ConfigSection(FILE, values);
        return Optional.of(new LobbyConfig(section.text("world"), section.position(SPAWN)));
    }

    public Map<String, Object> values() {
        var values = new LinkedHashMap<String, Object>();
        values.put("world", world);
        ConfigSection.putPosition(values, SPAWN, spawn);
        return values;
    }
}
