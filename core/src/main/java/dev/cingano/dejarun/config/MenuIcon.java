package dev.cingano.dejarun.config;

/**
 * The buttons of the menus that show a Minecraft item, by their key in {@code config.yml}. The buttons of
 * players show their heads instead.
 */
public enum MenuIcon {

    BACK("back"),
    PREVIOUS("previous"),
    NEXT("next"),
    CLOSE("close"),
    HUB("hub"),
    ABANDON("abandon"),
    STATS("stats"),
    LEADERBOARD("leaderboard"),
    ARENAS("arenas"),
    RELOAD("reload"),
    HELP("help"),
    CREDITS("credits"),
    ARENA("arena"),
    INCOMPLETE_ARENA("incomplete-arena"),
    NEW_ARENA("new-arena"),
    EDIT("edit"),
    VISIT("visit"),
    RENAME("rename"),
    DELETE("delete"),
    PLAYED("played"),
    WON("won"),
    POINTS("points");

    private final String key;

    MenuIcon(String key) {
        this.key = key;
    }

    String key() {
        return key;
    }
}
