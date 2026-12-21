package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.DataFiles;
import dev.cingano.dejarun.config.InvalidConfigException;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

final class YamlDataFiles implements DataFiles {

    private final File root;

    YamlDataFiles(File root) {
        this.root = root;
    }

    @Override
    public Map<String, Object> load(String file) {
        var source = new File(root, file);
        if (!source.exists()) {
            return Map.of();
        }
        var yaml = new YamlConfiguration();
        try {
            yaml.load(source);
        } catch (IOException | InvalidConfigurationException e) {
            throw new InvalidConfigException(file, e);
        }
        return YamlConfigs.values(yaml);
    }

    @Override
    public void save(String file, Map<String, Object> values) {
        var yaml = new YamlConfiguration();
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            yaml.set(entry.getKey(), entry.getValue());
        }
        try {
            yaml.save(new File(root, file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void delete(String file) {
        try {
            Files.deleteIfExists(new File(root, file).toPath());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public List<String> list(String folder) {
        String[] names = new File(root, folder).list();
        if (names == null) {
            return List.of();
        }
        return List.of(names);
    }
}
