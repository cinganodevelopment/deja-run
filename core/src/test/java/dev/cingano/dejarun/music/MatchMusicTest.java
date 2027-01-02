package dev.cingano.dejarun.music;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestArenas;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.MatchStarted;
import dev.cingano.dejarun.match.event.Rivals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MatchMusicTest {

    private static final Arena TUNNEL = TestArenas.corridor("tunnel");
    private static final Arena CANYON = TestArenas.corridor("canyon");

    private final GameClock clock = new GameClock();
    private final Events events = new Events();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private final FakePlayer carol = new FakePlayer("Carol");
    private final FakePlayer dave = new FakePlayer("Dave");
    private MatchMusic music;

    @BeforeEach
    void start() {
        var song = Song.named("scale", "Scale", "Someone", 1200)
                .track(Instrument.FLUTE, "F#4 G4 G#4 A4 A#4 B4")
                .build();
        music = new MatchMusic(clock, events, song, 1);
        music.start();
    }

    @Test
    void bothPlayersHearTheSongDuringTheMatch() {
        events.publish(new MatchStarted(new Rivals(alice, bob), TUNNEL, 5));
        clock.tick();
        clock.tick();

        assertEquals(2, alice.music.size());
        assertEquals(alice.music, bob.music);
    }

    @Test
    void songStopsWithTheMatchAndGoesOnInTheOthers() {
        events.publish(new MatchStarted(new Rivals(alice, bob), TUNNEL, 5));
        events.publish(new MatchStarted(new Rivals(carol, dave), CANYON, 5));
        clock.tick();

        events.publish(new MatchEnded(TUNNEL, bob, alice, 5, 2, 60, false));
        clock.tick();

        assertTrue(alice.musicStopped);
        assertTrue(bob.musicStopped);
        assertEquals(1, alice.music.size());
        assertFalse(carol.musicStopped);
        assertEquals(2, carol.music.size());
    }

    @Test
    void stoppingSilencesEveryone() {
        events.publish(new MatchStarted(new Rivals(alice, bob), TUNNEL, 5));
        clock.tick();

        music.stop();
        clock.tick();

        assertTrue(alice.musicStopped);
        assertEquals(1, bob.music.size());
    }
}
