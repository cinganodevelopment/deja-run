package dev.cingano.dejarun.config;

import static dev.cingano.dejarun.clock.GameClock.TICKS_PER_SECOND;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.platform.DyeColor;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The rules and times of a match, how players wait for it and where they go afterwards, how its results are kept and
 * the manager of the instances told of it, whether players see a sidebar and the console a log of the matches, how
 * arenas are prepared and how menus are laid out, from {@code config.yml}. Times are in ticks.
 */
public record GameConfig(
        int pointsToWin,
        RoundTimes round,
        double baseRadius,
        ContactBox contact,
        DyeColor firstFlag,
        DyeColor secondFlag,
        LobbySettings lobby,
        int leaderboardSize,
        LedgerSettings ledger,
        InstanceSettings instance,
        boolean sidebar,
        boolean matchLog,
        EditorSettings editor,
        MenuSettings menu) {

    public static final String FILE = "config.yml";

    private static final String DYE_COLOR = "a dye color such as ORANGE";
    private static final String ITEM = "a Minecraft item such as CLOCK";
    private static final int LAST_HOTBAR_SLOT = 8;

    /**
     * Reads {@code config.yml}. {@code isItem} tells which material names are items of the server.
     */
    public static GameConfig from(Map<String, Object> values, Predicate<String> isItem) {
        var section = new ConfigSection(FILE, values);
        return new GameConfig(
                section.wholeNumber("points-to-win", 1),
                new RoundTimes(
                        section.wholeNumber("round.countdown-seconds", 1) * TICKS_PER_SECOND,
                        section.wholeNumber("round.max-seconds", 1) * TICKS_PER_SECOND,
                        section.wholeNumber("round.pause-seconds", 0) * TICKS_PER_SECOND),
                section.number("base-radius", 0.5),
                new ContactBox(section.number("contact.width", 0.1), section.number("contact.height", 0.1)),
                section.constant("flags.first", DyeColor.values(), DYE_COLOR),
                section.constant("flags.second", DyeColor.values(), DYE_COLOR),
                lobby(section),
                section.wholeNumber("leaderboard-size", 1),
                ledger(section, isItem),
                instance(section),
                section.flag("sidebar"),
                section.flag("match-log"),
                new EditorSettings(
                        tools(section, isItem),
                        range(section, "arena-editor.corridor-length", 1),
                        range(section, "arena-editor.expected-round-seconds", TICKS_PER_SECOND),
                        section.wholeNumber("arena-editor.name-seconds", 1) * TICKS_PER_SECOND),
                new MenuSettings(
                        section.wholeNumber("menu.columns", 1),
                        section.wholeNumber("menu.rows", 1),
                        section.number("menu.close-distance", 1),
                        icons(section, isItem)));
    }

    public DyeColor flagColor(Side side) {
        return switch (side) {
            case FIRST -> firstFlag;
            case SECOND -> secondFlag;
        };
    }

    private static LobbySettings lobby(ConfigSection section) {
        String hub = section.text("lobby.hub.server");
        if (hub.isBlank()) {
            throw section.invalid("lobby.hub.server", "the name of a server of the proxy");
        }
        return new LobbySettings(
                section.wholeNumber("lobby.countdown-seconds", 1) * TICKS_PER_SECOND,
                section.wholeNumber("lobby.party-seconds", 0) * TICKS_PER_SECOND,
                hub,
                section.wholeNumber("lobby.hub.delay-seconds", 0) * TICKS_PER_SECOND,
                section.wholeNumber("lobby.hub.timeout-seconds", 1) * TICKS_PER_SECOND);
    }

    private static LedgerSettings ledger(ConfigSection section, Predicate<String> isItem) {
        return new LedgerSettings(
                section.text("stats.name"),
                section.text("stats.description"),
                item(section, "stats.icon", isItem),
                section.text("stats.played"),
                section.text("stats.won"),
                section.text("stats.points"),
                section.wholeNumber("stats.retry-seconds", 1) * TICKS_PER_SECOND);
    }

    private static InstanceSettings instance(ConfigSection section) {
        return new InstanceSettings(
                section.text("instance-manager.token"),
                section.wholeNumber("instance-manager.retry-seconds", 1) * TICKS_PER_SECOND);
    }

    private static Map<EditorTool, ToolItem> tools(ConfigSection section, Predicate<String> isItem) {
        var tools = new EnumMap<EditorTool, ToolItem>(EditorTool.class);
        var slots = new HashSet<Integer>();
        for (EditorTool tool : EditorTool.values()) {
            String path = "arena-editor.tools." + tool.key();
            String material = item(section, path + ".material", isItem);
            int slot = section.wholeNumber(path + ".slot", 0, LAST_HOTBAR_SLOT);
            if (!slots.add(slot)) {
                throw section.invalid(path + ".slot", "a hotbar slot that no other tool takes");
            }
            tools.put(tool, new ToolItem(material, slot));
        }
        return tools;
    }

    private static Map<MenuIcon, String> icons(ConfigSection section, Predicate<String> isItem) {
        var icons = new EnumMap<MenuIcon, String>(MenuIcon.class);
        for (MenuIcon icon : MenuIcon.values()) {
            icons.put(icon, item(section, "menu.items." + icon.key(), isItem));
        }
        return icons;
    }

    private static String item(ConfigSection section, String path, Predicate<String> isItem) {
        if (section.value(path) instanceof String material && isItem.test(material)) {
            return material;
        }
        throw section.invalid(path, ITEM);
    }

    private static Range range(ConfigSection section, String path, int unit) {
        int min = section.wholeNumber(path + ".min", 1);
        return new Range(min * unit, section.wholeNumber(path + ".max", min) * unit);
    }

    /**
     * How long the countdown before a round lasts, how long a round can last at most, and how long the pause
     * after a point or a draw is.
     */
    public record RoundTimes(int countdownTicks, int maxTicks, int pauseTicks) {
    }

    /**
     * How long the countdown in the lobby lasts once two players are there, how long whoever arrives waits for the
     * rest of their party, the server of the proxy players go to after the match, how long they stay before that,
     * to read the result, and how long the proxy has to move them.
     */
    public record LobbySettings(
            int countdownTicks,
            int partyTicks,
            String hub,
            int hubDelayTicks,
            int hubTimeoutTicks) {
    }

    /**
     * What the game and its statistics are called where the results are kept, the item shown for the game, and how
     * often to try again when the results cannot be saved.
     */
    public record LedgerSettings(
            String name,
            String description,
            String icon,
            String played,
            String won,
            String points,
            int retryTicks) {
    }

    /**
     * The password the manager of the instances wants from who tells it that the results are saved, and how often to
     * try again until it listens.
     */
    public record InstanceSettings(String token, int retryTicks) {
    }

    /**
     * The room a runner and a ghost take up: they touch when their boxes overlap.
     */
    public record ContactBox(double width, double height) {
    }

    /**
     * How an administrator prepares arenas: the item and hotbar slot of each tool, the corridor length
     * suggested to whoever builds one, in blocks, how long a round is expected to last, in ticks, to compare
     * the test run with, and how long the game waits for the name of a new arena written in the chat.
     */
    public record EditorSettings(
            Map<EditorTool, ToolItem> tools,
            Range corridorLength,
            Range roundTicks,
            int nameTicks) {

        public EditorSettings {
            tools = Map.copyOf(tools);
        }
    }

    /**
     * How menus are laid out and when they close: at most {@code columns} buttons a row and {@code rows} rows
     * a page, and a menu closes when its viewer walks more than {@code closeDistance} blocks away from where
     * they opened it. {@code icons} has the Minecraft item of each button that shows one.
     */
    public record MenuSettings(int columns, int rows, double closeDistance, Map<MenuIcon, String> icons) {

        public MenuSettings {
            icons = Map.copyOf(icons);
        }

        public Icon icon(MenuIcon key) {
            return new Icon.Item(icons.get(key));
        }
    }

    /**
     * A Minecraft item, such as {@code CLOCK}, in a slot of the hotbar, from 0 to 8.
     */
    public record ToolItem(String material, int slot) {
    }

    /**
     * The values from {@code min} to {@code max}, both included.
     */
    public record Range(int min, int max) {
    }
}
