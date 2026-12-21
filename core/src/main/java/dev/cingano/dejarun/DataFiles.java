package dev.cingano.dejarun;

import java.util.List;
import java.util.Map;

/**
 * Files that the plugin writes itself in its folder, such as arenas and statistics. Values go by their
 * dotted path, as in the configuration files.
 */
public interface DataFiles {

    /**
     * The values of {@code file}, such as {@code arenas/lobby.yml}, or none if the file does not exist.
     */
    Map<String, Object> load(String file);

    void save(String file, Map<String, Object> values);

    void delete(String file);

    /**
     * The names of the files in {@code folder}, such as {@code lobby.yml}, or none if it does not exist.
     */
    List<String> list(String folder);
}
