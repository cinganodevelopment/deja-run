package dev.cingano.dejarun.config;

/**
 * The moments of the lobby, of a match, of the preparation of an arena or of a menu that play a sound, with
 * their key in {@code effects.yml}.
 */
public enum SoundCue {

    OPPONENT_FOUND("opponent-found"),
    COUNTDOWN("countdown"),
    ROUND_START("round-start"),
    FLAG_TAKEN("flag-taken"),
    FLAG_STOLEN("flag-stolen"),
    GHOST_TOUCHED("ghost-touched"),
    POINT_SCORED("point-scored"),
    POINT_LOST("point-lost"),
    ROUND_DRAWN("round-drawn"),
    MATCH_WON("match-won"),
    MATCH_LOST("match-lost"),
    EDITOR_OPENED("editor-opened"),
    BASE_PLACED("base-placed"),
    ARENA_SAVED("arena-saved"),
    TEST_RUN_FINISHED("test-run-finished"),
    MENU_OPENED("menu-opened"),
    BUTTON_POINTED("button-pointed"),
    BUTTON_PRESSED("button-pressed");

    private final String path;

    SoundCue(String path) {
        this.path = "sounds." + path;
    }

    String path() {
        return path;
    }
}
