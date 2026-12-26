package dev.cingano.dejarun.music;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.lobby.event.WaitingOver;
import dev.cingano.dejarun.lobby.event.WaitingTicked;
import dev.cingano.dejarun.lobby.event.WaitingTicked.Need;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WaitingMusicTest {

    private final GameClock clock = new GameClock();
    private final Events events = new Events();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");
    private WaitingMusic music;

    @BeforeEach
    void start() {
        var song = Song.named("scale", "Scale", "Someone", 1200)
                .track(Instrument.FLUTE, "F#4 G4 G#4 A4 A#4 B4")
                .build();
        music = new WaitingMusic(clock, events, song, 1);
        music.start();
    }

    @Test
    void songGoesOnForAsLongAsThePlayerWaits() {
        waiting(alice);
        clock.tick();
        waiting(alice);
        clock.tick();

        assertEquals(2, alice.music.size());
        assertEquals(ScoreNotation.pitch("G4"), alice.music.getLast().pitch());
    }

    @Test
    void everyoneHearsTheSongFromTheBeginning() {
        waiting(alice);
        clock.tick();
        waiting(bob);
        clock.tick();

        assertEquals(2, alice.music.size());
        assertEquals(1, bob.music.size());
        assertEquals(1, bob.music.getFirst().pitch());
    }

    @Test
    void songStopsWithTheWait() {
        waiting(alice);
        waiting(bob);
        clock.tick();

        events.publish(new WaitingOver(alice));
        clock.tick();

        assertTrue(alice.musicStopped);
        assertEquals(1, alice.music.size());
        assertFalse(bob.musicStopped);
        assertEquals(2, bob.music.size());
    }

    @Test
    void whoWasNotWaitingKeepsTheMusicTheyHear() {
        events.publish(new WaitingOver(alice));

        assertFalse(alice.musicStopped);
    }

    @Test
    void stoppingSilencesEveryone() {
        waiting(alice);
        clock.tick();

        music.stop();
        clock.tick();

        assertTrue(alice.musicStopped);
        assertEquals(1, alice.music.size());
    }

    private void waiting(FakePlayer player) {
        events.publish(new WaitingTicked(player, Need.OPPONENT, 0));
    }
}
