package dev.cingano.dejarun.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.cingano.dejarun.api.platform.Position;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LobbyConfigTest {

    @Test
    void savedLobbyIsReadBackTheSame() {
        var lobby = new LobbyConfig("world", new Position(0.5, 64, 0.5, -90, 12.5f));

        assertEquals(Optional.of(lobby), LobbyConfig.from(lobby.values()));
    }

    @Test
    void lobbyNeverSetIsEmpty() {
        assertEquals(Optional.empty(), LobbyConfig.from(Map.of()));
    }

    @Test
    void lobbyWithoutAPointIsRejected() {
        Map<String, Object> values = Map.of("world", "world");

        var error = assertThrows(InvalidConfigException.class, () -> LobbyConfig.from(values));

        assertEquals("lobby.yml: spawn.x must be a number, found null", error.getMessage());
    }
}
