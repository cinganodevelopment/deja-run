package dev.cingano.dejarun.stats;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.clock.Subscription;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.match.event.MatchEnded;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;

/**
 * Puts the result of every match in the ledger and tells when it is saved. That happens on another thread, so
 * the saver looks at every tick, and the rest of the game hears of it on its own thread.
 */
public final class ResultSaver implements Feature {

    private final GameClock clock;
    private final Events events;
    private final Ledger ledger;
    private final Map<String, Future<?>> saving = new HashMap<>();
    private Subscription ticking;

    public ResultSaver(GameClock clock, Events events, Ledger ledger) {
        this.clock = clock;
        this.events = events;
        this.ledger = ledger;
    }

    @Override
    public void start() {
        events.subscribe(MatchEnded.class, match -> saving.put(match.arena().name(), ledger.record(match)));
        ticking = clock.onTick(this::tick);
    }

    @Override
    public void stop() {
        ticking.cancel();
    }

    public boolean isSaving() {
        return !saving.isEmpty();
    }

    private void tick() {
        for (String arena : List.copyOf(saving.keySet())) {
            if (saving.get(arena).isDone()) {
                saving.remove(arena);
                events.publish(new ResultsSaved(arena));
            }
        }
    }
}
