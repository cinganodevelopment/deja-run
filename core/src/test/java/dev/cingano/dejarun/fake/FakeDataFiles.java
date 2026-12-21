package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.DataFiles;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FakeDataFiles implements DataFiles {

    public final Map<String, Map<String, Object>> files = new HashMap<>();

    @Override
    public Map<String, Object> load(String file) {
        return files.getOrDefault(file, Map.of());
    }

    @Override
    public void save(String file, Map<String, Object> values) {
        files.put(file, Map.copyOf(values));
    }

    @Override
    public void delete(String file) {
        files.remove(file);
    }

    @Override
    public List<String> list(String folder) {
        var names = new ArrayList<String>();
        for (String file : files.keySet()) {
            if (file.startsWith(folder + "/")) {
                names.add(file.substring(folder.length() + 1));
            }
        }
        return names;
    }
}
