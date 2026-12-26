package dev.cingano.dejarun.config;

import dev.cingano.dejarun.api.platform.Position;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class ConfigSection {

    private static final Pattern COLOR = Pattern.compile("#(\\p{XDigit}{6}|\\p{XDigit}{8})");
    private static final int OPAQUE = 0xFF000000;
    private static final int RGB_DIGITS = 6;

    private final String file;
    private final Map<String, Object> values;

    ConfigSection(String file, Map<String, Object> values) {
        this.file = file;
        this.values = values;
    }

    Object value(String path) {
        return values.get(path);
    }

    boolean has(String path) {
        return values.containsKey(path);
    }

    String text(String path) {
        if (!(values.get(path) instanceof String text)) {
            throw invalid(path, "a text");
        }
        return text;
    }

    /**
     * A text written on one line, or as a list of lines, which are joined with line breaks.
     */
    String lines(String path) {
        if (values.get(path) instanceof List<?> lines && lines.stream().allMatch(String.class::isInstance)) {
            return lines.stream().map(String.class::cast).collect(Collectors.joining("\n"));
        }
        if (!(values.get(path) instanceof String text)) {
            throw invalid(path, "a text or a list of texts");
        }
        return text;
    }

    boolean flag(String path) {
        if (!(values.get(path) instanceof Boolean flag)) {
            throw invalid(path, "true or false");
        }
        return flag;
    }

    int wholeNumber(String path, int min) {
        if (!(values.get(path) instanceof Integer number) || number < min) {
            throw invalid(path, "a whole number of at least " + min);
        }
        return number;
    }

    int wholeNumber(String path, int min, int max) {
        if (!(values.get(path) instanceof Integer number) || number < min || number > max) {
            throw invalid(path, "a whole number from " + min + " to " + max);
        }
        return number;
    }

    double number(String path) {
        if (!(values.get(path) instanceof Number number)) {
            throw invalid(path, "a number");
        }
        return number.doubleValue();
    }

    double number(String path, double min) {
        if (!(values.get(path) instanceof Number number) || number.doubleValue() < min) {
            throw invalid(path, "a number of at least " + min);
        }
        return number.doubleValue();
    }

    double number(String path, double min, double max) {
        if (!(values.get(path) instanceof Number number) || number.doubleValue() < min || number.doubleValue() > max) {
            throw invalid(path, "a number from " + min + " to " + max);
        }
        return number.doubleValue();
    }

    /**
     * The constant of {@code constants} written at {@code path} with its exact name, such as {@code ORANGE}.
     */
    <E extends Enum<E>> E constant(String path, E[] constants, String expected) {
        for (E constant : constants) {
            if (constant.name().equals(values.get(path))) {
                return constant;
            }
        }
        throw invalid(path, expected);
    }

    /**
     * A color written as {@code #RRGGBB}, or as {@code #AARRGGBB} with its opacity first, as one number with
     * the opacity in the highest byte. Without the opacity the color is opaque.
     */
    int color(String path) {
        if (!(values.get(path) instanceof String text) || !COLOR.matcher(text).matches()) {
            throw invalid(path, "a color such as #36B9F4, or #8036B9F4 with its opacity first");
        }
        String digits = text.substring(1);
        int color = Integer.parseUnsignedInt(digits, 16);
        return digits.length() == RGB_DIGITS ? color | OPAQUE : color;
    }

    /**
     * A position written as the numbers {@code x}, {@code y}, {@code z}, {@code yaw} and {@code pitch} under
     * {@code path}.
     */
    Position position(String path) {
        return new Position(
                number(path + ".x"),
                number(path + ".y"),
                number(path + ".z"),
                (float) number(path + ".yaw"),
                (float) number(path + ".pitch"));
    }

    /**
     * Adds to {@code values} the numbers that {@link #position(String)} reads.
     */
    static void putPosition(Map<String, Object> values, String path, Position position) {
        values.put(path + ".x", position.x());
        values.put(path + ".y", position.y());
        values.put(path + ".z", position.z());
        values.put(path + ".yaw", (double) position.yaw());
        values.put(path + ".pitch", (double) position.pitch());
    }

    InvalidConfigException invalid(String path, String expected) {
        return new InvalidConfigException(file, path, expected, values.get(path));
    }
}
