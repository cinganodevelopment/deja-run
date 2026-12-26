package dev.cingano.dejarun.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.fake.FakeDataFiles;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.FakeWorld;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LobbySpawnTest {

    private static final World NETHER = new FakeWorld("nether");

    private final FakeDataFiles files = new FakeDataFiles();
    private final FakePlayer admin = new FakePlayer("Admin");
    private final FakePlayer player = new FakePlayer("Alice");

    @Test
    void withoutALobbyPlayersArriveAtTheSpawnOfTheirWorld() {
        player.position = new Position(500, 10, 500, 0, 0);

        load(Optional.empty()).receive(player);

        assertEquals(FakePlayer.WORLD.spawn(), player.position);
        assertEquals(FakePlayer.WORLD, player.world);
    }

    @Test
    void lobbyIsRememberedWithItsWorld() {
        admin.world = NETHER;
        admin.position = new Position(1.5, 70, -3.5, 90, 10);
        load(Optional.of(NETHER)).set(admin);

        load(Optional.of(NETHER)).receive(player);

        assertEquals(admin.position, player.position);
        assertEquals(NETHER, player.world);
    }

    @Test
    void lobbyInAWorldThatIsNotLoadedIsNotUsed() {
        admin.world = NETHER;
        load(Optional.of(NETHER)).set(admin);

        load(Optional.empty()).receive(player);

        assertEquals(FakePlayer.WORLD, player.world);
    }

    private LobbySpawn load(Optional<World> world) {
        return LobbySpawn.load(files, name -> world);
    }
}
