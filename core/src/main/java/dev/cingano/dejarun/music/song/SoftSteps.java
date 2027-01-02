package dev.cingano.dejarun.music.song;

import static dev.cingano.dejarun.music.Instrument.BASS;
import static dev.cingano.dejarun.music.Instrument.FLUTE;
import static dev.cingano.dejarun.music.Instrument.IRON_XYLOPHONE;
import static dev.cingano.dejarun.music.Instrument.PIANO;

import dev.cingano.dejarun.music.Song;
import dev.cingano.dejarun.music.SongFile;

/**
 * Quiet, to stay behind the sounds of a match, and without drums, because the countdown of a round is a hat.
 */
public final class SoftSteps implements SongFile {

    // Four bars per phrase, eight steps per bar.
    private static final String THEME = """
            C#5*3 B4 A4*2 E4*2 | F#4*3 A4 C#5*4 |
            B4*3 A4 F#4*2 A4*2 | B4*6 -*2
            """;
    private static final String REPLY = """
            C#5*3 B4 A4*2 E4*2 | F#4*3 A4 C#5*2 E5*2 |
            D5*3 C#5 A4*2 F#4*2 | G#4*2 B4*2 E4*4
            """;
    // The beginning of every bar again, half a bar later.
    private static final String THEME_ECHO = """
            -*4 C#5*3 B4 | -*4 F#4*3 A4 |
            -*4 B4*3 A4 | -*4 B4*4
            """;
    private static final String REPLY_ECHO = """
            -*4 C#5*3 B4 | -*4 F#4*3 A4 |
            -*4 D5*3 C#5 | -*4 G#4*2 B4*2
            """;
    private static final String BRIDGE = """
            F#4*4 A4*4 | G#4*4 B4*4 | E4*4 G#4*4 | C#5*6 -*2 |
            D5*4 B4*4 | A4*4 F#4*4 | G#4*4 B4*4 | E4*6 -*2
            """;

    private static final String CALM = """
            A3 - C#4 - E4 - C#4 - | A3 - C#4 - F#4 - C#4 - |
            A3 - D4 - F#4 - D4 - | G#3 - B3 - E4 - B3 -
            """;
    private static final String FLOWING = """
            A3 - E4 C#4 - E4 A4 - | F#3 - C#4 A3 - C#4 F#4 - |
            A3 - F#4 D4 - F#4 A4 - | G#3 - E4 B3 - E4 G#4 -
            """;
    private static final String BRIDGE_CHORDS = """
            A3 - D4 - F#4 - D4 - | B3 - E4 - G#4 - E4 - |
            G#3 - C#4 - E4 - C#4 - | A3 - C#4 - F#4 - C#4 - |
            F#3 - B3 - D4 - B3 - | A3 - D4 - F#4 - D4 - |
            G#3 - B3 - E4 - B3 - | G#3 - B3 - E4 - G#4 -
            """;

    private static final String ROOTS = "A3*8 | F#3*8 | D4*8 | E4*8";
    private static final String BASS_LINE = """
            A3*3 A3*3 E4*2 | F#3*3 F#3*3 C#4*2 |
            D4*3 D4*3 A3*2 | E4*3 E4*3 B3*2
            """;
    private static final String BRIDGE_ROOTS = "D4*8 | E4*8 | C#4*8 | F#3*8 | B3*8 | D4*8 | E4*8 | E4*5 B3*3";
    private static final String REST = "-*32";

    @Override
    public Song compose() {
        return Song.named("soft-steps", "Passi leggeri", "Cingano Development", 100)
                .stepsPerBeat(2)
                .track(IRON_XYLOPHONE, 0.42f, phrases(REST, THEME, REPLY, THEME, REST, REST, THEME, REPLY))
                .track(IRON_XYLOPHONE, 0.15f, phrases(REST, REST, REPLY_ECHO, THEME_ECHO, REST, REST, THEME_ECHO))
                .track(FLUTE, 0.22f, phrases(REST, REST, REST, REST, BRIDGE))
                .track(PIANO, 0.34f, phrases(CALM, CALM, FLOWING, FLOWING, BRIDGE_CHORDS, FLOWING, CALM))
                .track(BASS, 0.38f, phrases(ROOTS, ROOTS, BASS_LINE, BASS_LINE, BRIDGE_ROOTS, BASS_LINE, ROOTS))
                .build();
    }

    private static String phrases(String... phrases) {
        return String.join(" | ", phrases);
    }
}
