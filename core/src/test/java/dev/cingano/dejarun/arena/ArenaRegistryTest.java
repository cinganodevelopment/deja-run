package dev.cingano.dejarun.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.arena.Base;
import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.fake.FakeDataFiles;
import dev.cingano.dejarun.fake.FakePlayer;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ArenaRegistryTest {

    private static final Position FIRST = new Position(0, 64, 0, -90, 0);
    private static final Position SECOND = new Position(30, 64, 0, 90, 0);
    private static final ArenaConfig COMPLETE =
            ArenaConfig.empty("world").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND);

    private final FakeDataFiles files = new FakeDataFiles();

    @Test
    void completeArenaIsReservedWithItsBases() {
        save("corridoio", COMPLETE);

        Optional<Arena> arena = load().reserve();

        var expected = new Arena("corridoio", FakePlayer.WORLD, new Base(FIRST, 2), new Base(SECOND, 2));
        assertEquals(Optional.of(expected), arena);
    }

    @Test
    void reservedArenaIsNotGivenTwice() {
        save("corridoio", COMPLETE);
        var arenas = load();

        arenas.reserve();

        assertTrue(arenas.reserve().isEmpty());
        assertTrue(arenas.isBusy("corridoio"));
    }

    @Test
    void releasedArenaCanBeReservedAgain() {
        save("corridoio", COMPLETE);
        var arenas = load();

        arenas.release(arenas.reserve().orElseThrow());

        assertTrue(arenas.reserve().isPresent());
    }

    @Test
    void arenaWithOneBaseIsNotPlayable() {
        save("corridoio", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        assertTrue(load().reserve().isEmpty());
    }

    @Test
    void arenaWhoseWorldIsNotLoadedIsNotPlayable() {
        save("corridoio", ArenaConfig.empty("nether").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND));

        assertTrue(load().reserve().isEmpty());
    }

    @Test
    void savedArenaIsWrittenToItsFile() {
        var arenas = load();
        var arena = ArenaConfig.empty("world").withBase(Side.SECOND, SECOND);

        arenas.save("corridoio", arena);

        assertEquals(arena, ArenaConfig.from("corridoio.yml", files.load("arenas/corridoio.yml")));
        assertEquals(Optional.of(arena), arenas.find("corridoio"));
    }

    @Test
    void claimedArenaIsNotGivenToMatches() {
        save("corridoio", COMPLETE);
        var arenas = load();

        assertTrue(arenas.claim("corridoio"));

        assertTrue(arenas.reserve().isEmpty());
        assertFalse(arenas.claim("corridoio"));
    }

    @Test
    void arenaInAMatchCannotBeClaimed() {
        save("corridoio", COMPLETE);
        var arenas = load();
        arenas.reserve();

        assertFalse(arenas.claim("corridoio"));
    }

    @Test
    void arenaThatDoesNotExistYetCanBeClaimedAndReleased() {
        var arenas = load();
        arenas.claim("nuova");

        arenas.release("nuova");

        assertFalse(arenas.isBusy("nuova"));
    }

    @Test
    void onlyNamesThatCanBeFileNamesAreValid() {
        assertTrue(ArenaRegistry.isValidName("corridoio_2"));
        assertFalse(ArenaRegistry.isValidName("../server"));
        assertFalse(ArenaRegistry.isValidName("Corridoio"));
    }

    @Test
    void deletedArenaIsGoneWithItsFile() {
        save("corridoio", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));
        var arenas = load();

        arenas.delete("corridoio");

        assertTrue(arenas.find("corridoio").isEmpty());
        assertFalse(files.files.containsKey("arenas/corridoio.yml"));
    }

    private void save(String name, ArenaConfig arena) {
        files.save("arenas/" + name + ".yml", arena.values());
    }

    private ArenaRegistry load() {
        return ArenaRegistry.load(files, 2, this::world);
    }

    private Optional<World> world(String name) {
        return name.equals("world") ? Optional.of(FakePlayer.WORLD) : Optional.empty();
    }
}
