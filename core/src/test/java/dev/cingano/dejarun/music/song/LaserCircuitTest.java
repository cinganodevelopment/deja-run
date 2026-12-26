package dev.cingano.dejarun.music.song;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LaserCircuitTest {

    @Test
    void lastsSixPhrasesOfFourBars() {
        var song = new LaserCircuit().compose();

        assertEquals(6 * 4 * 8, song.steps().size());
    }
}
