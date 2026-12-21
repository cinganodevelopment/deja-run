package dev.cingano.dejarun.match;

/**
 * How a round ended.
 */
sealed interface Outcome {

    record Point(Runner scorer) implements Outcome {
    }

    /**
     * A round without a point: the time was up, or both runners delivered in the same tick.
     */
    record Draw(boolean timeUp) implements Outcome {
    }
}
