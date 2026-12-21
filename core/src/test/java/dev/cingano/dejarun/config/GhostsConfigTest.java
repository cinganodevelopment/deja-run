package dev.cingano.dejarun.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.config.GhostsConfig.GlowColor;
import dev.cingano.dejarun.config.GhostsConfig.Implementation;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GhostsConfigTest {

    @Test
    void readsImplementationColorsGlowingNamesAndArmor() {
        var config = GhostsConfig.from(ghosts("mannequin", "GOLD", false));

        var expected = new GhostsConfig(
                Implementation.MANNEQUIN,
                GlowColor.AQUA,
                GlowColor.GOLD,
                false,
                true,
                true,
                0xFFDEF2FE);
        assertEquals(expected, config);
    }

    @Test
    void armorColorMustBeWrittenInHexadecimal() {
        var values = new HashMap<>(ghosts("mannequin", "GOLD", true));
        values.put("armor.color", "white");

        var error = assertThrows(InvalidConfigException.class, () -> GhostsConfig.from(values));

        assertEquals(
                "ghosts.yml: armor.color must be a color such as #36B9F4, or #8036B9F4 with its opacity first, "
                        + "found white",
                error.getMessage());
    }

    @Test
    void ghostGlowsWithTheColorOfTheSideThatRan() {
        var config = GhostsConfig.from(ghosts("mannequin", "GOLD", true));

        assertEquals(GlowColor.AQUA, config.color(Side.FIRST));
        assertEquals(GlowColor.GOLD, config.color(Side.SECOND));
    }

    @Test
    void unknownImplementationIsRejected() {
        Map<String, Object> values = ghosts("citizens", "AQUA", true);

        assertThrows(InvalidConfigException.class, () -> GhostsConfig.from(values));
    }

    @Test
    void errorNamesTheFileTheKeyAndTheValueFound() {
        Map<String, Object> values = ghosts("mannequin", "SKY_BLUE", true);

        var error = assertThrows(InvalidConfigException.class, () -> GhostsConfig.from(values));

        assertEquals("ghosts.yml: colors.second must be a chat color such as AQUA, found SKY_BLUE", error.getMessage());
    }

    @Test
    void formattingCodeIsNotAColor() {
        Map<String, Object> values = ghosts("mannequin", "BOLD", true);

        assertThrows(InvalidConfigException.class, () -> GhostsConfig.from(values));
    }

    @Test
    void glowingMustBeTrueOrFalse() {
        var values = new HashMap<>(ghosts("mannequin", "GOLD", true));
        values.put("glowing", "sometimes");

        assertThrows(InvalidConfigException.class, () -> GhostsConfig.from(values));
    }

    private static Map<String, Object> ghosts(String implementation, String secondColor, boolean glowing) {
        return Map.of(
                "implementation", implementation,
                "colors.first", "AQUA",
                "colors.second", secondColor,
                "glowing", glowing,
                "hide-names", true,
                "armor.enabled", true,
                "armor.color", "#DEF2FE");
    }
}
