package dev.cingano.dejarun.bukkit.display;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TextWidthTest {

    @Test
    void mostLettersTakeSixPixels() {
        assertEquals(18, TextWidth.pixels("One"));
    }

    @Test
    void narrowLettersTakeLess() {
        assertEquals(2 + 3 + 4 + 2, TextWidth.pixels("il ."));
    }

    @Test
    void chatColorsTakeNoRoom() {
        assertEquals(12, TextWidth.pixels("§7a§fb"));
    }

    @Test
    void boldLettersTakeAPixelMoreUntilAColor() {
        assertEquals(7 + 7 + 6, TextWidth.pixels("§lab§6c"));
    }

    @Test
    void otherStylesKeepTheBold() {
        assertEquals(7 + 7, TextWidth.pixels("§la§ob"));
    }
}
