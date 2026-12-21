package dev.cingano.dejarun.api.arena;

import java.util.Optional;

/**
 * The arenas of the server, each free or taken by a match.
 */
public interface Arenas {

    /**
     * Takes a free arena for a match, or gives nothing if every arena is taken.
     */
    Optional<Arena> reserve();

    /**
     * Frees {@code arena} at the end of its match.
     */
    void release(Arena arena);
}
