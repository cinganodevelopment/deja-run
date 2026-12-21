package dev.cingano.dejarun.api.ghost;

/**
 * A run being recorded. It holds the step of the tick it was started in, and the caller adds one step per
 * tick from then on, so that the run keeps the timing of the round.
 */
public interface Recording {

    /**
     * Adds the step of the current tick. Must be called exactly once per tick.
     */
    void tick();

    /**
     * The run with every step added so far.
     */
    Run finish();
}
