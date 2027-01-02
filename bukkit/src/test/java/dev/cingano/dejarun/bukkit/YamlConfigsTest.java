package dev.cingano.dejarun.bukkit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.config.EffectsConfig;
import dev.cingano.dejarun.config.GameConfig;
import dev.cingano.dejarun.config.GhostsConfig;
import dev.cingano.dejarun.config.MessagesConfig;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class YamlConfigsTest {

    // The registries need a running server: here a sound key only has to look like one, and an item only has
    // to be a material.
    private static final String SOUND_KEY = "[a-z0-9_]+(\\.[a-z0-9_]+)+";

    @Test
    void valuesAreReadByTheirDottedPath() throws InvalidConfigurationException {
        var values = YamlConfigs.values(parse("ghost-trail:\n  enabled: true\n  count: 2"));

        assertEquals(Map.of("ghost-trail.enabled", true, "ghost-trail.count", 2), values);
    }

    @Test
    void keysMissingFromTheFileComeFromTheDefaults() throws InvalidConfigurationException {
        YamlConfiguration yaml = parse("color: GOLD");
        yaml.setDefaults(parse("implementation: mannequin\ncolor: AQUA\nglowing: true"));

        var values = YamlConfigs.values(yaml);

        assertEquals(Map.of("implementation", "mannequin", "color", "GOLD", "glowing", true), values);
    }

    @Test
    void configFileInTheJarIsValid() throws IOException {
        Map<String, Object> values = YamlConfigs.values(jarFile(GameConfig.FILE));

        assertDoesNotThrow(() -> GameConfig.from(values, material -> Material.getMaterial(material) != null));
    }

    @Test
    void ghostsFileInTheJarIsValid() throws IOException {
        Map<String, Object> values = YamlConfigs.values(jarFile(GhostsConfig.FILE));

        assertDoesNotThrow(() -> GhostsConfig.from(values));
    }

    @Test
    void effectsFileInTheJarIsValid() throws IOException {
        Map<String, Object> values = YamlConfigs.values(jarFile(EffectsConfig.FILE));

        assertDoesNotThrow(() -> EffectsConfig.from(
                values,
                BukkitPlatform::simpleParticle,
                key -> key.matches(SOUND_KEY),
                Set.of("laser-circuit", "soft-steps")));
    }

    @Test
    void messagesFileInTheJarIsValid() throws IOException {
        Map<String, Object> values = YamlConfigs.values(jarFile(MessagesConfig.FILE));

        assertDoesNotThrow(() -> MessagesConfig.from(values));
    }

    @Test
    void particleThatNeedsDataIsNotSimple() {
        assertTrue(BukkitPlatform.simpleParticle("SMOKE"));
        assertFalse(BukkitPlatform.simpleParticle("DUST"));
        assertFalse(BukkitPlatform.simpleParticle("FOG"));
    }

    private static YamlConfiguration parse(String text) throws InvalidConfigurationException {
        var yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return yaml;
    }

    private static YamlConfiguration jarFile(String name) throws IOException {
        var stream = YamlConfigsTest.class.getResourceAsStream("/" + name);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }
}
