package dev.cingano.dejarun.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Features react to what happens through events, without knowing who makes it happen.
 */
public final class Events {

    private final Map<Class<? extends GameEvent>, List<Consumer<GameEvent>>> listeners = new HashMap<>();

    public <E extends GameEvent> void subscribe(Class<E> type, Consumer<? super E> listener) {
        listeners.computeIfAbsent(type, key -> new ArrayList<>()).add(event -> listener.accept(type.cast(event)));
    }

    public void publish(GameEvent event) {
        for (Consumer<GameEvent> listener : listeners.getOrDefault(event.getClass(), List.of())) {
            listener.accept(event);
        }
    }
}
