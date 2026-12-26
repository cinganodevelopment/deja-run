package dev.cingano.dejarun.stats;

import java.util.UUID;

/**
 * A place in the leaderboard. {@code name} is the last name the player played with.
 */
public record Standing(UUID player, String name, int won) {
}
