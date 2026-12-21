package dev.cingano.dejarun.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.config.InvalidConfigException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class YamlDataFilesTest {

    @TempDir
    private Path folder;

    @Test
    void savedValuesAreLoadedBack() {
        var files = new YamlDataFiles(folder.toFile());
        Map<String, Object> values = Map.of("world", "world", "first.x", 12.5, "first.yaw", 90.0);

        files.save("arenas/lobby.yml", values);

        assertEquals(values, files.load("arenas/lobby.yml"));
    }

    @Test
    void missingFileHasNoValues() {
        var files = new YamlDataFiles(folder.toFile());

        assertEquals(Map.of(), files.load("stats.yml"));
    }

    @Test
    void brokenFileNamesItself() throws IOException {
        Files.writeString(folder.resolve("stats.yml"), "players: [");
        var files = new YamlDataFiles(folder.toFile());

        var error = assertThrows(InvalidConfigException.class, () -> files.load("stats.yml"));

        assertTrue(error.getMessage().startsWith("stats.yml"));
    }

    @Test
    void folderListsTheNamesOfItsFiles() {
        var files = new YamlDataFiles(folder.toFile());
        files.save("arenas/lobby.yml", Map.of("world", "world"));

        assertEquals(List.of("lobby.yml"), files.list("arenas"));
        assertEquals(List.of(), files.list("missing"));
    }

    @Test
    void deletedFileIsGone() {
        var files = new YamlDataFiles(folder.toFile());
        files.save("arenas/lobby.yml", Map.of("world", "world"));

        files.delete("arenas/lobby.yml");

        assertFalse(new File(folder.toFile(), "arenas/lobby.yml").exists());
    }
}
