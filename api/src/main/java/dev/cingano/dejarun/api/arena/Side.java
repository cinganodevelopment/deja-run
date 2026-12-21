package dev.cingano.dejarun.api.arena;

/**
 * The end of the corridor a runner plays from: {@code FIRST} starts at the first base of the arena,
 * {@code SECOND} at the second.
 */
public enum Side {
    FIRST,
    SECOND;

    /**
     * The other end of the corridor.
     */
    public Side opposite() {
        return this == FIRST ? SECOND : FIRST;
    }
}
