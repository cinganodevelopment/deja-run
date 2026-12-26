package dev.cingano.dejarun.music.song;

import static dev.cingano.dejarun.music.Instrument.BASS;
import static dev.cingano.dejarun.music.Instrument.CHIME;
import static dev.cingano.dejarun.music.Instrument.DRUMS;
import static dev.cingano.dejarun.music.Instrument.GUITAR;
import static dev.cingano.dejarun.music.Instrument.PIANO;

import dev.cingano.dejarun.music.Song;
import dev.cingano.dejarun.music.SongFile;

public final class LaserCircuit implements SongFile {

    // Four bars per phrase, eight steps per bar.
    private static final String THEME = """
            F#4 - A4 C#5 - B4 A4 - | E4 G#4 - B4 G#4 - E4 - |
            D4 - F#4 A4 - C#5 B4 A4 | E4 - G#4 B4 - G#4 F#4 -
            """;
    private static final String ANSWER = """
            A4 C#5 E5*2 C#5 - A4 F#4 | G#4 B4 E5 B4 - G#4 - B4 |
            A4 F#4 D4 F#4 A4 - B4 D5 | C#5*2 G#4 - B4 G#4 E#4 -
            """;
    private static final String BRIDGE = """
            F#4*4 - A4 - C#5 | B4*4 G#4*2 E4*2 |
            D4*4 - F#4 - A4 | G#4*4 - C#5 - E#4
            """;
    private static final String LIFT = """
            C#5 - E5 F#5 - E5 C#5 A4 | B4 - E5 G#4 B4 - E5 - |
            D5 C#5 A4 - F#4 A4 D5 - | C#5*2 B4 G#4 E#4 G#4 B4 C#5
            """;
    private static final String TURN = """
            F#4 A4 C#5 - E5 C#5 A4 - | E4 G#4 B4 - E5 B4 G#4 - |
            D5 - A4 F#4 D4*2 F#4 A4 | C#5 - G#4 - E#4*2 -*2
            """;

    private static final String BASS_LINE = """
            F#3*3 C#4 - F#4 C#4 - | E4*3 B3 - E4 B3 - |
            D4*3 A3 - D4 A3 - | C#4*3 G#3 - B3 G#3 -
            """;
    private static final String ROOTS = "F#3*8 | E4*8 | D4*8 | C#4*8";
    private static final String CHORDS = """
            - A4+C#5 -*3 A4+C#5*3 | - G#4+B4 -*3 G#4+B4*3 |
            - F#4+A4 -*3 F#4+A4*3 | - E#4+B4 -*3 E#4+G#4*3
            """;
    private static final String ECHO = """
            -*3 A4 - C#5 -*2 | -*3 G#4 - B4 -*2 |
            -*3 F#4 - A4 -*2 | -*3 E#4 - G#4 -*2
            """;
    private static final String BEAT = "KICK HAT SNARE HAT KICK - SNARE HAT | ";
    private static final String GROOVE = BEAT.repeat(3) + "KICK HAT SNARE - KICK HAT SNARE SNARE";
    private static final String QUIET = "KICK -*3 HAT -*3 | ".repeat(4);
    private static final String SILENCE = "-*32";

    @Override
    public Song compose() {
        return Song.named("laser-circuit", "Circuito laser", "BroLand", 120)
                .stepsPerBeat(2)
                .track(PIANO, 0.82f, String.join(" | ", THEME, THEME, ANSWER, BRIDGE, LIFT, TURN))
                .track(BASS, 0.72f, String.join(" | ", ROOTS, BASS_LINE, BASS_LINE, ROOTS, BASS_LINE, BASS_LINE))
                .track(GUITAR, 0.36f, String.join(" | ", SILENCE, CHORDS, CHORDS, SILENCE, CHORDS, SILENCE))
                .track(CHIME, 0.28f, String.join(" | ", SILENCE, SILENCE, ECHO, ECHO, ECHO, SILENCE))
                .track(DRUMS, 0.42f, String.join(" | ", QUIET, GROOVE, GROOVE, QUIET, GROOVE, GROOVE))
                .build();
    }
}
