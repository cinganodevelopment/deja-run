package dev.cingano.dejarun.stats;

import dev.cingano.dejarun.event.GameEvent;

/**
 * The results of the last match in {@code arena} are saved.
 */
public record ResultsSaved(String arena) implements GameEvent {
}
