package dev.cingano.dejarun.arena;

import dev.cingano.dejarun.DataFiles;
import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.arena.Arenas;
import dev.cingano.dejarun.api.arena.Base;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.ColorCodes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;

/**
 * The arenas of the {@code arenas} folder, one file each, and which of them a match or an administrator is
 * using.
 */
public final class ArenaRegistry implements Arenas {

    private static final String EXTENSION = ".yml";
    // The name becomes the name of the arena file.
    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]{1,32}");

    private final DataFiles files;
    private final double baseRadius;
    private final Function<String, Optional<World>> worlds;
    private final RandomGenerator random;
    private final SortedMap<String, ArenaConfig> arenas;
    private final Set<String> busy = new HashSet<>();

    private ArenaRegistry(
            DataFiles files,
            double baseRadius,
            Function<String, Optional<World>> worlds,
            RandomGenerator random,
            SortedMap<String, ArenaConfig> arenas) {
        this.files = files;
        this.baseRadius = baseRadius;
        this.worlds = worlds;
        this.random = random;
        this.arenas = arenas;
    }

    /**
     * Reads every arena file. {@code worlds} finds a world by its name when a match needs the arena, so that
     * an arena whose world is not loaded yet does not stop the others. {@code random} picks the arena of each match.
     */
    public static ArenaRegistry load(
            DataFiles files,
            double baseRadius,
            Function<String, Optional<World>> worlds,
            RandomGenerator random) {
        var arenas = new TreeMap<String, ArenaConfig>();
        for (String file : files.list(ArenaConfig.FOLDER)) {
            if (file.endsWith(EXTENSION)) {
                String name = file.substring(0, file.length() - EXTENSION.length());
                arenas.put(name, ArenaConfig.from(file, files.load(path(file))));
            }
        }
        return new ArenaRegistry(files, baseRadius, worlds, random, arenas);
    }

    public static boolean isValidName(String name) {
        return NAME.matcher(name).matches();
    }

    @Override
    public Optional<Arena> reserve() {
        List<String> free = free();
        if (free.isEmpty()) {
            return Optional.empty();
        }
        String name = free.get(random.nextInt(free.size()));
        busy.add(name);
        return playable(name, arenas.get(name));
    }

    @Override
    public List<String> free() {
        var free = new ArrayList<String>();
        for (Map.Entry<String, ArenaConfig> entry : arenas.entrySet()) {
            if (!busy.contains(entry.getKey()) && playable(entry.getKey(), entry.getValue()).isPresent()) {
                free.add(entry.getKey());
            }
        }
        return free;
    }

    @Override
    public void release(Arena arena) {
        release(arena.name());
    }

    /**
     * Frees the arena called {@code name}, taken by {@link #claim(String)}.
     */
    public void release(String name) {
        busy.remove(name);
    }

    /**
     * Takes the arena called {@code name}, which may not exist yet, while an administrator prepares it, so
     * that no match starts there.
     *
     * @return false if a match or another administrator is using it
     */
    public boolean claim(String name) {
        return busy.add(name);
    }

    public Optional<ArenaConfig> find(String name) {
        return Optional.ofNullable(arenas.get(name));
    }

    /**
     * What players see in place of {@code name}, with its colors: {@code name} itself until the arena has another.
     */
    public String displayName(String name) {
        return find(name).flatMap(ArenaConfig::displayName).map(ColorCodes::colored).orElse(name);
    }

    public boolean isBusy(String name) {
        return busy.contains(name);
    }

    /**
     * Every arena by name, in alphabetical order.
     */
    public Map<String, ArenaConfig> all() {
        return Collections.unmodifiableMap(arenas);
    }

    public List<String> names() {
        return List.copyOf(arenas.keySet());
    }

    public void save(String name, ArenaConfig arena) {
        arenas.put(name, arena);
        files.save(path(name + EXTENSION), arena.values());
    }

    public void delete(String name) {
        arenas.remove(name);
        files.delete(path(name + EXTENSION));
    }

    private Optional<Arena> playable(String name, ArenaConfig arena) {
        if (!arena.isComplete()) {
            return Optional.empty();
        }
        return worlds.apply(arena.world()).map(world -> new Arena(
                name,
                displayName(name),
                world,
                new Base(arena.first().orElseThrow(), baseRadius),
                new Base(arena.second().orElseThrow(), baseRadius)));
    }

    private static String path(String file) {
        return ArenaConfig.FOLDER + "/" + file;
    }
}
