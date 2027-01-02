package dev.cingano.dejarun.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.config.GameConfig.ContactBox;
import dev.cingano.dejarun.config.GameConfig.EditorSettings;
import dev.cingano.dejarun.config.GameConfig.InstanceSettings;
import dev.cingano.dejarun.config.GameConfig.LedgerSettings;
import dev.cingano.dejarun.config.GameConfig.LobbySettings;
import dev.cingano.dejarun.config.GameConfig.MenuSettings;
import dev.cingano.dejarun.config.GameConfig.Range;
import dev.cingano.dejarun.config.GameConfig.RoundTimes;
import dev.cingano.dejarun.config.GameConfig.ToolItem;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class GameConfigTest {

    private static final Predicate<String> ITEMS =
            Set.of("LIGHT_BLUE_BANNER", "ORANGE_BANNER", "CLOCK", "LIME_DYE", "BARRIER")::contains;

    @Test
    void readsTheRulesWithTimesInTicks() {
        var config = GameConfig.from(game(), ITEMS);

        var expected = new GameConfig(
                5,
                new RoundTimes(60, 600, 40),
                2.0,
                new ContactBox(0.6, 1.8),
                DyeColor.LIGHT_BLUE,
                DyeColor.ORANGE,
                new LobbySettings(200, 300, "hub", 100, 60),
                10,
                new LedgerSettings("Déjà Run", "Steal the flag", "CLOCK", "Played", "Won", "Points", 200),
                new InstanceSettings("secret", 300),
                true,
                false,
                new EditorSettings(
                        Map.of(
                                EditorTool.FIRST_BASE, new ToolItem("LIGHT_BLUE_BANNER", 0),
                                EditorTool.SECOND_BASE, new ToolItem("ORANGE_BANNER", 1),
                                EditorTool.TEST_RUN, new ToolItem("CLOCK", 4),
                                EditorTool.SAVE, new ToolItem("LIME_DYE", 7),
                                EditorTool.CANCEL, new ToolItem("BARRIER", 8)),
                        new Range(25, 35),
                        new Range(200, 300),
                        600),
                new MenuSettings(5, 2, 4.0, clocks()));
        assertEquals(expected, config);
    }

    @Test
    void hubNeedsTheNameOfAServer() {
        var values = game();
        values.put("lobby.hub.server", " ");

        var error = assertThrows(InvalidConfigException.class, () -> GameConfig.from(values, ITEMS));

        assertEquals(
                "config.yml: lobby.hub.server must be the name of a server of the proxy, found  ",
                error.getMessage());
    }

    @Test
    void iconOfTheGameMustBeAnItem() {
        var values = game();
        values.put("stats.icon", "FLAG");

        var error = assertThrows(InvalidConfigException.class, () -> GameConfig.from(values, ITEMS));

        assertEquals(
                "config.yml: stats.icon must be a Minecraft item such as CLOCK, found FLAG",
                error.getMessage());
    }

    @Test
    void menuIconIsTheItemOfItsButton() {
        var values = game();
        values.put("menu.items.edit", "BARRIER");

        var settings = GameConfig.from(values, ITEMS).menu();

        assertEquals(new Icon.Item("BARRIER"), settings.icon(MenuIcon.EDIT));
    }

    @Test
    void menuIconMustBeAnItem() {
        var values = game();
        values.put("menu.items.close", "DOOR");

        var error = assertThrows(InvalidConfigException.class, () -> GameConfig.from(values, ITEMS));

        assertEquals(
                "config.yml: menu.items.close must be a Minecraft item such as CLOCK, found DOOR",
                error.getMessage());
    }

    @Test
    void menuNeedsAtLeastOneColumn() {
        var values = game();
        values.put("menu.columns", 0);

        assertThrows(InvalidConfigException.class, () -> GameConfig.from(values, ITEMS));
    }

    @Test
    void roundWithoutPauseIsAccepted() {
        var values = game();
        values.put("round.pause-seconds", 0);

        assertEquals(0, GameConfig.from(values, ITEMS).round().pauseTicks());
    }

    @Test
    void matchWithoutPointsToWinIsRejected() {
        var values = game();
        values.put("points-to-win", 0);

        assertThrows(InvalidConfigException.class, () -> GameConfig.from(values, ITEMS));
    }

    @Test
    void flagColorMustBeADyeColor() {
        var values = game();
        values.put("flags.second", "SKY_BLUE");

        var error = assertThrows(InvalidConfigException.class, () -> GameConfig.from(values, ITEMS));

        assertEquals("config.yml: flags.second must be a dye color such as ORANGE, found SKY_BLUE", error.getMessage());
    }

    @Test
    void flagColorIsFoundBySide() {
        var config = GameConfig.from(game(), ITEMS);

        assertEquals(DyeColor.LIGHT_BLUE, config.flagColor(Side.FIRST));
        assertEquals(DyeColor.ORANGE, config.flagColor(Side.SECOND));
    }

    @Test
    void toolMustBeAnItem() {
        var values = game();
        values.put("arena-editor.tools.test-run.material", "WATCH");

        var error = assertThrows(InvalidConfigException.class, () -> GameConfig.from(values, ITEMS));

        assertEquals(
                "config.yml: arena-editor.tools.test-run.material must be a Minecraft item such as CLOCK, "
                        + "found WATCH",
                error.getMessage());
    }

    @Test
    void toolMustBeInTheHotbar() {
        var values = game();
        values.put("arena-editor.tools.save.slot", 9);

        assertThrows(InvalidConfigException.class, () -> GameConfig.from(values, ITEMS));
    }

    @Test
    void twoToolsCannotShareASlot() {
        var values = game();
        values.put("arena-editor.tools.cancel.slot", 7);

        var error = assertThrows(InvalidConfigException.class, () -> GameConfig.from(values, ITEMS));

        assertEquals(
                "config.yml: arena-editor.tools.cancel.slot must be a hotbar slot that no other tool takes, found 7",
                error.getMessage());
    }

    @Test
    void rangeCannotEndBeforeItStarts() {
        var values = game();
        values.put("arena-editor.corridor-length.max", 20);

        assertThrows(InvalidConfigException.class, () -> GameConfig.from(values, ITEMS));
    }

    private static Map<MenuIcon, String> clocks() {
        var icons = new EnumMap<MenuIcon, String>(MenuIcon.class);
        for (MenuIcon icon : MenuIcon.values()) {
            icons.put(icon, "CLOCK");
        }
        return icons;
    }

    private static Map<String, Object> game() {
        var values = new HashMap<>(rules());
        values.putAll(lobby());
        values.putAll(stats());
        values.putAll(Map.of("instance-manager.token", "secret", "instance-manager.retry-seconds", 15));
        values.putAll(menu());
        return values;
    }

    private static Map<String, Object> rules() {
        return Map.ofEntries(
                Map.entry("points-to-win", 5),
                Map.entry("round.countdown-seconds", 3),
                Map.entry("round.max-seconds", 30),
                Map.entry("round.pause-seconds", 2),
                Map.entry("base-radius", 2.0),
                Map.entry("contact.width", 0.6),
                Map.entry("contact.height", 1.8),
                Map.entry("flags.first", "LIGHT_BLUE"),
                Map.entry("flags.second", "ORANGE"),
                Map.entry("leaderboard-size", 10),
                Map.entry("sidebar", true),
                Map.entry("match-log", false),
                Map.entry("arena-editor.tools.first-base.material", "LIGHT_BLUE_BANNER"),
                Map.entry("arena-editor.tools.first-base.slot", 0),
                Map.entry("arena-editor.tools.second-base.material", "ORANGE_BANNER"),
                Map.entry("arena-editor.tools.second-base.slot", 1),
                Map.entry("arena-editor.tools.test-run.material", "CLOCK"),
                Map.entry("arena-editor.tools.test-run.slot", 4),
                Map.entry("arena-editor.tools.save.material", "LIME_DYE"),
                Map.entry("arena-editor.tools.save.slot", 7),
                Map.entry("arena-editor.tools.cancel.material", "BARRIER"),
                Map.entry("arena-editor.tools.cancel.slot", 8),
                Map.entry("arena-editor.corridor-length.min", 25),
                Map.entry("arena-editor.corridor-length.max", 35),
                Map.entry("arena-editor.expected-round-seconds.min", 10),
                Map.entry("arena-editor.expected-round-seconds.max", 15),
                Map.entry("arena-editor.name-seconds", 30));
    }

    private static Map<String, Object> lobby() {
        return Map.of(
                "lobby.countdown-seconds", 10,
                "lobby.party-seconds", 15,
                "lobby.hub.server", "hub",
                "lobby.hub.delay-seconds", 5,
                "lobby.hub.timeout-seconds", 3);
    }

    private static Map<String, Object> stats() {
        return Map.of(
                "stats.name", "Déjà Run",
                "stats.description", "Steal the flag",
                "stats.icon", "CLOCK",
                "stats.played", "Played",
                "stats.won", "Won",
                "stats.points", "Points",
                "stats.retry-seconds", 10);
    }

    private static Map<String, Object> menu() {
        var values = new HashMap<String, Object>(Map.of(
                "menu.columns", 5,
                "menu.rows", 2,
                "menu.close-distance", 4.0));
        for (MenuIcon icon : MenuIcon.values()) {
            values.put("menu.items." + icon.key(), "CLOCK");
        }
        return values;
    }
}
