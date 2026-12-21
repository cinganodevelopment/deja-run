package dev.cingano.dejarun.clock;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class GameClockTest {

    private final GameClock clock = new GameClock();
    private final List<String> calls = new ArrayList<>();

    @Test
    void everyListenerRunsOncePerTick() {
        clock.onTick(() -> calls.add("a"));
        clock.onTick(() -> calls.add("b"));

        clock.tick();
        clock.tick();

        assertEquals(List.of("a", "b", "a", "b"), calls);
    }

    @Test
    void cancelledListenerStopsRunning() {
        Subscription subscription = clock.onTick(() -> calls.add("a"));
        clock.tick();

        subscription.cancel();
        clock.tick();

        assertEquals(List.of("a"), calls);
    }

    @Test
    void listenerCanCancelItselfDuringATick() {
        var listener = new SelfCancelling();
        listener.subscription = clock.onTick(listener);

        clock.tick();
        clock.tick();

        assertEquals(1, listener.calls);
    }

    private static final class SelfCancelling implements Runnable {

        private Subscription subscription;
        private int calls;

        @Override
        public void run() {
            calls++;
            subscription.cancel();
        }
    }
}
