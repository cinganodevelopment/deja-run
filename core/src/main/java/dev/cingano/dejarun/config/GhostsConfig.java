package dev.cingano.dejarun.config;

import dev.cingano.dejarun.api.arena.Side;
import java.util.Locale;
import java.util.Map;

/**
 * How ghosts are shown, from {@code ghosts.yml}. The glow of a ghost has the color of the side whose run it
 * repeats: {@code firstColor} for the runs of the first base, {@code secondColor} for the second.
 * {@code hideNames} hides the name above the head of a player who has ghosts to avoid, which would otherwise
 * take the color of those ghosts. With {@code armor} every ghost wears leather armor of {@code armorColor},
 * shown only to the player who has to avoid it.
 */
public record GhostsConfig(
        Implementation implementation,
        GlowColor firstColor,
        GlowColor secondColor,
        boolean glowing,
        boolean hideNames,
        boolean armor,
        int armorColor) {

    public static final String FILE = "ghosts.yml";

    private static final String CHAT_COLOR = "a chat color such as AQUA";

    public static GhostsConfig from(Map<String, Object> values) {
        var section = new ConfigSection(FILE, values);
        return new GhostsConfig(
                implementation(section),
                section.constant("colors.first", GlowColor.values(), CHAT_COLOR),
                section.constant("colors.second", GlowColor.values(), CHAT_COLOR),
                section.flag("glowing"),
                section.flag("hide-names"),
                section.flag("armor.enabled"),
                section.color("armor.color"));
    }

    public GlowColor color(Side runner) {
        return switch (runner) {
            case FIRST -> firstColor;
            case SECOND -> secondColor;
        };
    }

    private static Implementation implementation(ConfigSection section) {
        for (Implementation implementation : Implementation.values()) {
            if (implementation.name().toLowerCase(Locale.ROOT).equals(section.value("implementation"))) {
                return implementation;
            }
        }
        throw section.invalid("implementation", "mannequin");
    }

    public enum Implementation {
        MANNEQUIN
    }

    /**
     * The sixteen chat colors, the only ones a scoreboard team, and so the glow of a ghost, can have.
     */
    public enum GlowColor {
        BLACK,
        DARK_BLUE,
        DARK_GREEN,
        DARK_AQUA,
        DARK_RED,
        DARK_PURPLE,
        GOLD,
        GRAY,
        DARK_GRAY,
        BLUE,
        GREEN,
        AQUA,
        RED,
        LIGHT_PURPLE,
        YELLOW,
        WHITE
    }
}
