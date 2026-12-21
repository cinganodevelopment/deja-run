package dev.cingano.dejarun.api.ghost;

/**
 * What players see of a ghost.
 */
public interface GhostBody {

    /**
     * Moves the body where the runner was at {@code step}, turns it the way they were looking and shows the
     * flag if they were carrying it.
     */
    void moveTo(Step step);

    /**
     * Takes the body out of the world. Can be called again on a body that is already removed.
     */
    void remove();
}
