package dev.cingano.dejarun.music;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.platform.Sound;
import dev.cingano.dejarun.fake.FakePlayer;
import java.util.List;
import org.junit.jupiter.api.Test;

class SongPlayerTest {

    private static final Sound LOW = new Sound("block.note_block.flute", 0.25f, 0.5f);
    private static final Sound HIGH = new Sound("block.note_block.flute", 0.25f, 2);

    private final FakePlayer listener = new FakePlayer();

    @Test
    void songStartsAtOnceAndKeepsItsTempo() {
        SongPlayer player = play(240, "F#3 - F#5");

        tick(player, 1);
        assertEquals(List.of(LOW), listener.music);

        tick(player, 9);
        assertEquals(List.of(LOW), listener.music);

        tick(player, 1);
        assertEquals(List.of(LOW, HIGH), listener.music);
    }

    @Test
    void songStartsOverWhenItEnds() {
        SongPlayer player = play(1200, "F#3 F#5 -");

        tick(player, 5);

        assertEquals(List.of(LOW, HIGH, LOW, HIGH), listener.music);
    }

    @Test
    void tempoHoldsWhenAStepIsNotAWholeNumberOfTicks() {
        SongPlayer player = play(500, "F#3");

        tick(player, 1200);

        assertEquals(500, listener.music.size());
    }

    private SongPlayer play(int stepsPerMinute, String score) {
        var song = Song.named("waltz", "Waltz", "Someone", stepsPerMinute)
                .track(Instrument.FLUTE, 0.5f, score)
                .build();
        return new SongPlayer(song, listener, 0.5f);
    }

    private static void tick(SongPlayer player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            player.tick();
        }
    }
}
