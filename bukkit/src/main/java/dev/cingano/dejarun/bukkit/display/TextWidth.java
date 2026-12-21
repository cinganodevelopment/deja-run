package dev.cingano.dejarun.bukkit.display;

/**
 * How many pixels wide Minecraft draws a line of text with its default font, chat colors left out. Most
 * letters take 6 pixels with the space after them, and bold ones a pixel more. Letters outside the default
 * font count as 6 too: the client draws them a little wider.
 */
final class TextWidth {

    private static final char COLOR_SIGN = '§';

    private TextWidth() {
    }

    static int pixels(String line) {
        var width = 0;
        var bold = false;
        var afterSign = false;
        for (char letter : line.toCharArray()) {
            if (afterSign) {
                bold = boldAfter(Character.toLowerCase(letter), bold);
                afterSign = false;
            } else if (letter == COLOR_SIGN) {
                afterSign = true;
            } else {
                width += advance(letter) + (bold ? 1 : 0);
            }
        }
        return width;
    }

    /**
     * A color, or {@code r}, ends the bold that {@code l} starts. The other codes leave it as it is.
     */
    private static boolean boldAfter(char code, boolean bold) {
        if (code == 'l') {
            return true;
        }
        return bold && code != 'r' && Character.digit(code, 16) < 0;
    }

    private static int advance(char letter) {
        return switch (letter) {
            case '!', '\'', ',', '.', ':', ';', 'i', '|' -> 2;
            case '`', 'l' -> 3;
            case ' ', '"', 'I', '[', ']' -> 4;
            case '(', ')', '*', '<', '>', '{', '}', 'f', 'k', 't' -> 5;
            case '@', '~' -> 7;
            default -> 6;
        };
    }
}
