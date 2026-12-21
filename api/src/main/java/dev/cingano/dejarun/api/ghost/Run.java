package dev.cingano.dejarun.api.ghost;

import java.util.List;
import java.util.Optional;

/**
 * A run as a list of steps, one per tick: the step at index {@code n} is what the runner was doing
 * {@code n} ticks after the round started.
 */
public record Run(List<Step> steps) {

    /**
     * Copies {@code steps}, so later changes to that list do not reach the run.
     *
     * @throws IllegalArgumentException if {@code steps} is empty
     */
    public Run {
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("A run needs at least the step of the tick it started in");
        }
        steps = List.copyOf(steps);
    }

    /**
     * What the runner was doing at this tick of the round, or empty once the run is over.
     */
    public Optional<Step> stepAt(int tick) {
        return tick < steps.size() ? Optional.of(steps.get(tick)) : Optional.empty();
    }
}
