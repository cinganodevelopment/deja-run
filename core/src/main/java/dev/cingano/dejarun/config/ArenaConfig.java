package dev.cingano.dejarun.config;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.Position;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * An arena file of the {@code arenas} folder: the world of the arena and its two bases, each set apart, so
 * that an arena being prepared can have only one.
 */
public record ArenaConfig(String world, Optional<Position> first, Optional<Position> second) {

    public static final String FOLDER = "arenas";

    public static ArenaConfig from(String file, Map<String, Object> values) {
        var section = new ConfigSection(FOLDER + "/" + file, values);
        var arena = new ArenaConfig(section.text("world"), readBase(section, "first"), readBase(section, "second"));
        if (arena.isEmpty()) {
            throw section.invalid("first.x", "a number, the position of a base");
        }
        return arena;
    }

    public static ArenaConfig empty(String world) {
        return new ArenaConfig(world, Optional.empty(), Optional.empty());
    }

    public Optional<Position> base(Side side) {
        return switch (side) {
            case FIRST -> first;
            case SECOND -> second;
        };
    }

    /**
     * This arena with the base of {@code side} moved to {@code position}.
     */
    public ArenaConfig withBase(Side side, Position position) {
        return switch (side) {
            case FIRST -> new ArenaConfig(world, Optional.of(position), second);
            case SECOND -> new ArenaConfig(world, first, Optional.of(position));
        };
    }

    public boolean isComplete() {
        return first.isPresent() && second.isPresent();
    }

    public boolean isEmpty() {
        return first.isEmpty() && second.isEmpty();
    }

    /**
     * The values to write in the arena file, by their dotted path.
     */
    public Map<String, Object> values() {
        var values = new LinkedHashMap<String, Object>();
        values.put("world", world);
        first.ifPresent(position -> putBase(values, "first", position));
        second.ifPresent(position -> putBase(values, "second", position));
        return values;
    }

    private static Optional<Position> readBase(ConfigSection section, String base) {
        if (!section.has(base + ".x")) {
            return Optional.empty();
        }
        return Optional.of(new Position(
                section.number(base + ".x"),
                section.number(base + ".y"),
                section.number(base + ".z"),
                (float) section.number(base + ".yaw"),
                (float) section.number(base + ".pitch")));
    }

    private static void putBase(Map<String, Object> values, String base, Position position) {
        values.put(base + ".x", position.x());
        values.put(base + ".y", position.y());
        values.put(base + ".z", position.z());
        values.put(base + ".yaw", (double) position.yaw());
        values.put(base + ".pitch", (double) position.pitch());
    }
}
