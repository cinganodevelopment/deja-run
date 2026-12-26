package dev.cingano.dejarun.music;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SongRegistryTest {

    @Test
    void songsAreFoundByTheirId() {
        var songs = SongRegistry.of(List.of(() -> song("waltz"), () -> song("tango")), sound -> true);

        assertEquals(Set.of("tango", "waltz"), songs.ids());
        assertEquals(song("waltz"), songs.song("waltz"));
    }

    @Test
    void twoSongsCannotHaveTheSameId() {
        List<SongFile> files = List.of(() -> song("waltz"), () -> song("waltz"));

        assertThrows(IllegalArgumentException.class, () -> SongRegistry.of(files, sound -> true));
    }

    @Test
    void soundTheServerDoesNotHaveIsRejected() {
        List<SongFile> files = List.of(() -> song("waltz"));

        var error = assertThrows(
                IllegalArgumentException.class,
                () -> SongRegistry.of(files, "block.note_block.hat"::equals));

        assertEquals("waltz has an unknown sound, block.note_block.flute", error.getMessage());
    }

    private static Song song(String id) {
        return Song.named(id, "Song", "Someone", 90).track(Instrument.FLUTE, "F#4").build();
    }
}
