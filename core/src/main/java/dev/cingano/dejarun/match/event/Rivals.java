package dev.cingano.dejarun.match.event;

import dev.cingano.dejarun.api.platform.Player;
import java.util.List;

/**
 * The two players of a match. {@code first} starts from the first base of the arena.
 */
public record Rivals(Player first, Player second) {

    public List<Player> both() {
        return List.of(first, second);
    }
}
