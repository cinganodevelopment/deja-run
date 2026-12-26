package dev.cingano.dejarun.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.fake.FakePlayer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeparturesTest {

    private final List<Player> sent = new ArrayList<>();
    private final Departures departures = new Departures(sent::add, 3);
    private final FakePlayer alice = new FakePlayer("Alice");

    @Test
    void playerIsSentOnceAfterTheDelay() {
        departures.add(alice, 2);

        tick(2);
        assertEquals(List.of(), sent);
        tick(2);

        assertEquals(List.of(alice), sent);
    }

    @Test
    void playerTheProxyDidNotMoveIsGivenBack() {
        departures.add(alice, 0);

        assertEquals(List.of(), tick(3));
        assertEquals(List.of(alice), tick(1));
        assertEquals(List.of(), tick(5));
    }

    @Test
    void playerWhoLeftIsForgotten() {
        departures.add(alice, 1);

        departures.remove(alice);

        assertEquals(List.of(), tick(10));
        assertEquals(List.of(), sent);
    }

    @Test
    void leavingAgainMovesTheDepartureForward() {
        departures.add(alice, 100);

        departures.add(alice, 0);
        tick(1);

        assertEquals(List.of(alice), sent);
    }

    private List<Player> tick(int times) {
        var stranded = new ArrayList<Player>();
        for (var count = 0; count < times; count++) {
            stranded.addAll(departures.tick());
        }
        return stranded;
    }
}
