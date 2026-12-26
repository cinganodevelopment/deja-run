package dev.cingano.dejarun.api.arena;

import java.util.List;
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
     * The names of the arenas a match could start in now, the one {@link #reserve()} would take first.
     */
    List<String> free();

    /**
     * Frees {@code arena} once its match is over.
     */
    void release(Arena arena);
}
