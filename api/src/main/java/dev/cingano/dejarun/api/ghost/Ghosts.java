package dev.cingano.dejarun.api.ghost;

/**
 * Ghosts that start together with the round and follow its ticks.
 */
public interface Ghosts {

    /**
     * Puts every ghost where its run was at this tick of the round. A ghost whose run is over
     * disappears.
     */
    void show(int tick);

    /**
     * Takes every ghost out of the world, including those whose run is not over yet.
     */
    void remove();
}
