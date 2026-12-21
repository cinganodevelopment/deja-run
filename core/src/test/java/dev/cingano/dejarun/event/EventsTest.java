package dev.cingano.dejarun.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.fake.FakePlayer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventsTest {

    private final Events events = new Events();

    @Test
    void listenerGetsTheEventsOfItsType() {
        var received = new ArrayList<PlayerLeft>();
        events.subscribe(PlayerLeft.class, received::add);
        var event = new PlayerLeft(new FakePlayer());

        events.publish(event);

        assertEquals(List.of(event), received);
    }

    @Test
    void listenerDoesNotGetEventsOfOtherTypes() {
        var received = new ArrayList<PlayerLeft>();
        events.subscribe(PlayerLeft.class, received::add);

        events.publish(new Other());

        assertEquals(List.of(), received);
    }

    private record Other() implements GameEvent {
    }
}
