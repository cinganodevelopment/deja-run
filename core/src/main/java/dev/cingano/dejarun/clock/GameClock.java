package dev.cingano.dejarun.clock;

import java.util.ArrayList;
import java.util.List;

/**
 * The one clock of the game. Everything that has to happen every tick listens to it, so that ghosts,
 * recordings and rounds can never drift apart.
 */
public final class GameClock {

    public static final int TICKS_PER_SECOND = 20;

    private final List<Runnable> listeners = new ArrayList<>();

    public Subscription onTick(Runnable listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    public void tick() {
        // A listener can cancel itself or start others while the tick is running.
        for (Runnable listener : List.copyOf(listeners)) {
            listener.run();
        }
    }
}
