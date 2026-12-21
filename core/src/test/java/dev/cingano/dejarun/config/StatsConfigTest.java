package dev.cingano.dejarun.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.cingano.dejarun.config.StatsConfig.PlayerStats;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StatsConfigTest {

    private static final UUID ID = UUID.fromString("5a0b7c3e-1111-4222-8333-944455556666");

    @Test
    void savedStatsAreReadBackTheSame() {
        var stats = new StatsConfig(Map.of(ID, new PlayerStats("Alice", 4, 3, 17)));

        assertEquals(stats, StatsConfig.from(stats.values()));
    }

    @Test
    void matchAddsToTheResults() {
        var before = new PlayerStats("Alice", 4, 3, 17);

        assertEquals(new PlayerStats("Alicia", 5, 4, 22), before.afterMatch("Alicia", true, 5));
        assertEquals(new PlayerStats("Alice", 5, 3, 19), before.afterMatch("Alice", false, 2));
    }

    @Test
    void entryThatIsNotAPlayerIdIsRejected() {
        Map<String, Object> values = Map.of(
                "alice.name", "Alice",
                "alice.played", 1,
                "alice.won", 1,
                "alice.points", 5);

        var error = assertThrows(InvalidConfigException.class, () -> StatsConfig.from(values));

        assertEquals("stats.yml: alice.name must be under the id of a player account, found Alice", error.getMessage());
    }
}
