package dev.cingano.dejarun.api.platform;

/**
 * What a player had before a match, saved by {@link Player#prepareForMatch()}.
 */
public interface SavedState {

    /**
     * Gives the player back everything that was saved and moves them back where they were.
     */
    void restore();
}
