package dev.cingano.dejarun.music;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.cingano.dejarun.api.platform.Sound;
import java.util.List;
import org.junit.jupiter.api.Test;

class SongTest {

    @Test
    void tracksPlayTogetherUntilTheLongestIsOver() {
        var song = Song.named("waltz", "Waltz", "Someone", 90)
                .stepsPerBeat(2)
                .track(Instrument.FLUTE, 0.5f, "F#4 - F#5")
                .track(Instrument.DRUMS, "KICK")
                .build();

        String flute = "block.note_block.flute";
        assertEquals(180, song.stepsPerMinute());
        assertEquals(
                List.of(
                        List.of(new Sound(flute, 0.5f, 1), new Sound("block.note_block.basedrum", 1, 1)),
                        List.of(),
                        List.of(new Sound(flute, 0.5f, 2))),
                song.steps());
    }

    @Test
    void songFasterThanTheServerIsRejected() {
        var song = Song.named("waltz", "Waltz", "Someone", 301).stepsPerBeat(4).track(Instrument.FLUTE, "F#4");

        var error = assertThrows(IllegalArgumentException.class, song::build);

        assertEquals("waltz has 1204 steps per minute, not from 1 to 1200", error.getMessage());
    }

    @Test
    void songWithoutNotesIsRejected() {
        var song = Song.named("waltz", "Waltz", "Someone", 90);

        assertThrows(IllegalArgumentException.class, song::build);
    }
}
