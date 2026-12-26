package dev.cingano.dejarun.music;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.cingano.dejarun.api.platform.Sound;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScoreNotationTest {

    private static final String HARP = "block.note_block.harp";
    private static final List<Sound> REST = List.of();

    @Test
    void notesGoAnOctaveUpAndDownFromTheNoteBlock() {
        assertEquals(
                List.of(harp(1), harp(2), harp(0.5f)),
                ScoreNotation.read(Instrument.PIANO, 0.8f, "F#4 F#5 F#3"));
    }

    @Test
    void sameNoteCanBeWrittenInMoreWays() {
        assertEquals(ScoreNotation.pitch("F4"), ScoreNotation.pitch("E#4"));
        assertEquals(ScoreNotation.pitch("F#4"), ScoreNotation.pitch("Gb4"));
        assertEquals(ScoreNotation.pitch("C5"), ScoreNotation.pitch("B#4"));
        assertEquals(ScoreNotation.pitch("A4"), ScoreNotation.pitch("a"));
    }

    @Test
    void heldNoteIsFollowedByEmptySteps() {
        assertEquals(
                List.of(harp(1), REST, REST, harp(2)),
                ScoreNotation.read(Instrument.PIANO, 0.8f, "F#4*3 F#5"));
    }

    @Test
    void restsAreEmptySteps() {
        assertEquals(
                List.of(REST, REST, REST, harp(1)),
                ScoreNotation.read(Instrument.PIANO, 0.8f, "- rest*2 F#4"));
    }

    @Test
    void notesTogetherAreInTheSameStep() {
        assertEquals(
                List.of(List.of(new Sound(HARP, 0.8f, 1), new Sound(HARP, 0.8f, 2))),
                ScoreNotation.read(Instrument.PIANO, 0.8f, "F#4+F#5"));
    }

    @Test
    void barsCommasAndLinesOnlyDivideTheSteps() {
        assertEquals(
                ScoreNotation.read(Instrument.PIANO, 0.8f, "F#4 A4 B4 C#5"),
                ScoreNotation.read(Instrument.PIANO, 0.8f, "| F#4, A4 |\n | B4 C#5 |\n"));
    }

    @Test
    void drumsAreCalledByName() {
        assertEquals(
                List.of(
                        List.of(new Sound("block.note_block.basedrum", 1, 1), new Sound("block.note_block.hat", 1, 1)),
                        List.of(new Sound("block.note_block.snare", 1, 1))),
                ScoreNotation.read(Instrument.DRUMS, 1, "KICK+HAT snare"));
    }

    @Test
    void specialPlaysAnyMinecraftSound() {
        assertEquals(
                List.of(List.of(new Sound("entity.villager.no", 1, 1)), REST),
                ScoreNotation.read(Instrument.SPECIAL, 1, "entity.villager.no*2"));
    }

    @Test
    void errorSaysWhereTheWrongNoteIs() {
        assertEquals("BASS, step 5: H4 is not a note such as F#4", error(Instrument.BASS, "A4*3 - H4"));
        assertEquals("BASS, step 1: F3 is not between F#3 and F#5", error(Instrument.BASS, "F3"));
        assertEquals("BASS, step 1: A4*0 is not a note such as F#4", error(Instrument.BASS, "A4*0"));
        assertEquals("DRUMS, step 2: TOM is not KICK, SNARE or HAT", error(Instrument.DRUMS, "KICK TOM"));
    }

    private static String error(Instrument instrument, String score) {
        return assertThrows(
                IllegalArgumentException.class,
                () -> ScoreNotation.read(instrument, 1, score)).getMessage();
    }

    private static List<Sound> harp(float pitch) {
        return List.of(new Sound(HARP, 0.8f, pitch));
    }
}
