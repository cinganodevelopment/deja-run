package dev.cingano.dejarun.config;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The colors as they are written in the files, with {@code &} followed by the Minecraft code.
 */
public final class ColorCodes {

    private static final Pattern CODE = Pattern.compile("&([0-9a-fk-orx])", Pattern.CASE_INSENSITIVE);

    private ColorCodes() {
    }

    /**
     * {@code text} with its codes turned into chat colors.
     */
    public static String colored(String text) {
        return CODE.matcher(text).replaceAll(code -> "§" + code.group(1).toLowerCase(Locale.ROOT));
    }
}
