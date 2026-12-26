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
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ArenaRegistryTest {

    private static final Position FIRST = new Position(0, 64, 0, -90, 0);
    private static final Position SECOND = new Position(30, 64, 0, 90, 0);
    private static final ArenaConfig COMPLETE =
            ArenaConfig.empty("world").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND);

    private final FakeDataFiles files = new FakeDataFiles();

    @Test
    void completeArenaIsReservedWithItsBases() {
        save("corridor", COMPLETE);

        Optional<Arena> arena = load().reserve();

        var expected = new Arena("corridor", "corridor", FakePlayer.WORLD, new Base(FIRST, 2), new Base(SECOND, 2));
        assertEquals(Optional.of(expected), arena);
    }

    @Test
    void playersSeeTheDisplayNameWithItsColors() {
        save("corridor", COMPLETE.withDisplayName("&cRed &lCanyon"));

        Arena arena = load().reserve().orElseThrow();

        assertEquals("corridor", arena.name());
        assertEquals("§cRed §lCanyon", arena.displayName());
    }

    @Test
    void reservedArenaIsNotGivenTwice() {
        save("corridor", COMPLETE);
        var arenas = load();

        arenas.reserve();

        assertTrue(arenas.reserve().isEmpty());
        assertTrue(arenas.isBusy("corridor"));
    }

    @Test
    void freeArenasAreThoseAMatchCouldStartIn() {
        save("north", COMPLETE);
        save("south", COMPLETE);
        save("west", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));
        var arenas = load();

        assertEquals(List.of("north", "south"), arenas.free());
        assertEquals("north", arenas.reserve().orElseThrow().name());
        assertEquals(List.of("south"), arenas.free());
    }

    @Test
    void everyFreeArenaCanBePicked() {
        save("north", COMPLETE);
        save("south", COMPLETE);
        save("west", COMPLETE);
        var arenas = ArenaRegistry.load(files, 2, this::world, new Random(1));
        arenas.claim("south");

        var picked = new HashSet<String>();
        for (var match = 0; match < 50; match++) {
            Arena arena = arenas.reserve().orElseThrow();
            picked.add(arena.name());
            arenas.release(arena);
        }

        assertEquals(Set.of("north", "west"), picked);
    }

    @Test
    void releasedArenaCanBeReservedAgain() {
        save("corridor", COMPLETE);
        var arenas = load();

        arenas.release(arenas.reserve().orElseThrow());

        assertTrue(arenas.reserve().isPresent());
    }

    @Test
    void arenaWithOneBaseIsNotPlayable() {
        save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        assertTrue(load().reserve().isEmpty());
    }

    @Test
    void arenaWhoseWorldIsNotLoadedIsNotPlayable() {
        save("corridor", ArenaConfig.empty("nether").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND));

        assertTrue(load().reserve().isEmpty());
    }

    @Test
    void savedArenaIsWrittenToItsFile() {
        var arenas = load();
        var arena = ArenaConfig.empty("world").withBase(Side.SECOND, SECOND);

        arenas.save("corridor", arena);

        assertEquals(arena, ArenaConfig.from("corridor.yml", files.load("arenas/corridor.yml")));
        assertEquals(Optional.of(arena), arenas.find("corridor"));
    }

    @Test
    void claimedArenaIsNotGivenToMatches() {
        save("corridor", COMPLETE);
        var arenas = load();

        assertTrue(arenas.claim("corridor"));

        assertTrue(arenas.reserve().isEmpty());
        assertFalse(arenas.claim("corridor"));
    }

    @Test
    void arenaInAMatchCannotBeClaimed() {
        save("corridor", COMPLETE);
        var arenas = load();
        arenas.reserve();

        assertFalse(arenas.claim("corridor"));
    }

    @Test
    void arenaThatDoesNotExistYetCanBeClaimedAndReleased() {
        var arenas = load();
        arenas.claim("unsaved");

        arenas.release("unsaved");

        assertFalse(arenas.isBusy("unsaved"));
    }

    @Test
    void onlyNamesThatCanBeFileNamesAreValid() {
        assertTrue(ArenaRegistry.isValidName("corridor_2"));
        assertFalse(ArenaRegistry.isValidName("../server"));
        assertFalse(ArenaRegistry.isValidName("Corridor"));
    }

    @Test
    void deletedArenaIsGoneWithItsFile() {
        save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));
        var arenas = load();

        arenas.delete("corridor");

        assertTrue(arenas.find("corridor").isEmpty());
        assertFalse(files.files.containsKey("arenas/corridor.yml"));
    }

    private void save(String name, ArenaConfig arena) {
        files.save("arenas/" + name + ".yml", arena.values());
    }

    private ArenaRegistry load() {
        return ArenaRegistry.load(files, 2, this::world, () -> 0);
    }

    private Optional<World> world(String name) {
        return name.equals("world") ? Optional.of(FakePlayer.WORLD) : Optional.empty();
    }
}
