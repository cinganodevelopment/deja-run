package dev.cingano.dejarun.music.song;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SoftStepsTest {

    @Test
    void lastsEightPhrasesOfFourBars() {
        var song = new SoftSteps().compose();

        assertEquals(8 * 4 * 8, song.steps().size());
    }
}
