package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.config.InvalidConfigException;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * The YAML files in the plugin folder, written from the jar the first time.
 */
final class YamlConfigs {

    private final JavaPlugin plugin;

    YamlConfigs(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    Map<String, Object> load(String name) {
        var file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            plugin.saveResource(name, false);
        }
        var yaml = new YamlConfiguration();
        // A file saved by an older version lacks the keys added since: they come from the jar.
        try (var defaults = new InputStreamReader(plugin.getResource(name), StandardCharsets.UTF_8)) {
            yaml.setDefaults(YamlConfiguration.loadConfiguration(defaults));
            yaml.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            throw new InvalidConfigException(name, e);
        }
        return values(yaml);
    }

    static Map<String, Object> values(Configuration yaml) {
        yaml.options().copyDefaults(true);
        var values = new HashMap<String, Object>();
        for (Map.Entry<String, Object> entry : yaml.getValues(true).entrySet()) {
            if (!(entry.getValue() instanceof ConfigurationSection)) {
                values.put(entry.getKey(), entry.getValue());
            }
        }
        return values;
    }
}
