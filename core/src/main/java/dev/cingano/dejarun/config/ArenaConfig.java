package dev.cingano.dejarun.config;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.Position;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * An arena file of the {@code arenas} folder: the world of the arena, the name players see, if it is not the one of
 * the file, and its two bases, each set apart, so that an arena being prepared can have only one.
 */
public record ArenaConfig(
        String world,
        Optional<String> displayName,
        Optional<Position> first,
        Optional<Position> second) {

    public static final String FOLDER = "arenas";

    private static final String DISPLAY_NAME = "display-name";

    public static ArenaConfig from(String file, Map<String, Object> values) {
        var section = new ConfigSection(FOLDER + "/" + file, values);
        var arena = new ArenaConfig(
                section.text("world"),
                readDisplayName(section),
                readBase(section, "first"),
                readBase(section, "second"));
        if (arena.isEmpty()) {
            throw section.invalid("first.x", "a number, the position of a base");
        }
        return arena;
    }

    public static ArenaConfig empty(String world) {
        return new ArenaConfig(world, Optional.empty(), Optional.empty(), Optional.empty());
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
            case FIRST -> new ArenaConfig(world, displayName, Optional.of(position), second);
            case SECOND -> new ArenaConfig(world, displayName, first, Optional.of(position));
        };
    }

    /**
     * This arena shown to players as {@code name}, which can have color codes.
     */
    public ArenaConfig withDisplayName(String name) {
        return new ArenaConfig(world, Optional.of(name), first, second);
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
        displayName.ifPresent(name -> values.put(DISPLAY_NAME, name));
        first.ifPresent(position -> ConfigSection.putPosition(values, "first", position));
        second.ifPresent(position -> ConfigSection.putPosition(values, "second", position));
        return values;
    }

    private static Optional<String> readDisplayName(ConfigSection section) {
        if (!section.has(DISPLAY_NAME)) {
            return Optional.empty();
        }
        String name = section.text(DISPLAY_NAME);
        if (name.isBlank()) {
            throw section.invalid(DISPLAY_NAME, "the name players see");
        }
        return Optional.of(name);
    }

    private static Optional<Position> readBase(ConfigSection section, String base) {
        if (!section.has(base + ".x")) {
            return Optional.empty();
        }
        return Optional.of(section.position(base));
    }
}
