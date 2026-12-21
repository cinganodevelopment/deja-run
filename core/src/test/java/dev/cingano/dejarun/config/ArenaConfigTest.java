package dev.cingano.dejarun.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.Position;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ArenaConfigTest {

    private static final Position FIRST = new Position(0.5, 64, 0.5, -90, 0);
    private static final Position SECOND = new Position(30.5, 64, 0.5, 90, 0);

    @Test
    void arenaWithBothBasesIsComplete() {
        var arena = ArenaConfig.empty("world").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND);

        assertEquals(new ArenaConfig("world", Optional.of(FIRST), Optional.of(SECOND)), arena);
        assertTrue(arena.isComplete());
    }

    @Test
    void arenaWithOneBaseIsNotComplete() {
        assertFalse(ArenaConfig.empty("world").withBase(Side.SECOND, SECOND).isComplete());
    }

    @Test
    void savedArenaIsReadBackTheSame() {
        var arena = ArenaConfig.empty("world").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND);

        assertEquals(arena, ArenaConfig.from("corridoio.yml", arena.values()));
    }

    @Test
    void arenaBeingPreparedIsReadBackWithItsOnlyBase() {
        var arena = ArenaConfig.empty("world").withBase(Side.FIRST, FIRST);

        assertEquals(arena, ArenaConfig.from("corridoio.yml", arena.values()));
    }

    @Test
    void baseOfASideIsFoundBySide() {
        var arena = ArenaConfig.empty("world").withBase(Side.SECOND, SECOND);

        assertEquals(Optional.empty(), arena.base(Side.FIRST));
        assertEquals(Optional.of(SECOND), arena.base(Side.SECOND));
        assertFalse(arena.isEmpty());
    }

    @Test
    void fileWithoutBasesIsRejected() {
        Map<String, Object> values = Map.of("world", "world");

        assertThrows(InvalidConfigException.class, () -> ArenaConfig.from("corridoio.yml", values));
    }

    @Test
    void errorNamesTheArenaFile() {
        Map<String, Object> values = Map.of("world", "world", "first.x", "uno");

        var error = assertThrows(InvalidConfigException.class, () -> ArenaConfig.from("corridoio.yml", values));

        assertEquals("arenas/corridoio.yml: first.x must be a number, found uno", error.getMessage());
    }
}
