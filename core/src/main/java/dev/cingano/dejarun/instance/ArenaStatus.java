package dev.cingano.dejarun.instance;

/**
 * What an arena is being used for and how many {@code players} it has: those waiting to play in it, playing, or
 * still around after the match.
 */
public record ArenaStatus(Stage stage, int players) {

    /**
     * {@code WAITING} for its two players, {@code STARTING} with the countdown, {@code PLAYING} and
     * {@code ENDING} until both players have left.
     */
    public enum Stage {
        WAITING,
        STARTING,
        PLAYING,
        ENDING
    }
}
