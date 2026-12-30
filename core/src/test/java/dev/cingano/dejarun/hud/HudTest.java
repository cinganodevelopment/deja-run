package dev.cingano.dejarun.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.platform.Sound;
import dev.cingano.dejarun.api.platform.Title;
import dev.cingano.dejarun.config.SoundCue;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestArenas;
import dev.cingano.dejarun.fake.TestMessages;
import dev.cingano.dejarun.lobby.event.OpponentFound;
import dev.cingano.dejarun.lobby.event.WaitingTicked;
import dev.cingano.dejarun.lobby.event.WaitingTicked.Need;
import dev.cingano.dejarun.match.event.CountdownTicked;
import dev.cingano.dejarun.match.event.GhostTouched;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.PointScored;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.match.event.RoundClockTicked;
import java.util.EnumMap;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HudTest {

    private final Events events = new Events();
    private final FakePlayer alice = new FakePlayer("Alice");
    private final FakePlayer bob = new FakePlayer("Bob");

    @BeforeEach
    void start() {
        var sounds = new EnumMap<SoundCue, Sound>(SoundCue.class);
        for (SoundCue cue : SoundCue.values()) {
            sounds.put(cue, new Sound(cue.name(), 1, 1));
        }
        new Hud(events, TestMessages.create(), sounds).start();
    }

    @Test
    void opponentIsIntroducedToBothPlayers() {
        events.publish(new OpponentFound(new Rivals(alice, bob), "tunnel"));

        for (FakePlayer player : List.of(alice, bob)) {
            assertEquals("LOBBY_OPPONENT_FOUND_TITLE", player.titles.getFirst().title());
            assertEquals(List.of(new Sound("OPPONENT_FOUND", 1, 1)), player.sounds);
        }
    }

    @Test
    void waitingPlayerIsToldWhatFor() {
        events.publish(new WaitingTicked(alice, Need.PARTY, 0));
        events.publish(new WaitingTicked(alice, Need.OPPONENT, 0));
        events.publish(new WaitingTicked(alice, Need.ARENA, 2));
        events.publish(new WaitingTicked(alice, Need.SETUP, 2));

        assertEquals(
                List.of("LOBBY_WAITING_FOR_PARTY", "LOBBY_WAITING", "LOBBY_NO_ARENA", "LOBBY_ARENA_SETUP"),
                alice.actionBars);
    }

    @Test
    void countdownIsATitleWithASoundForBothPlayers() {
        events.publish(new CountdownTicked(new Rivals(alice, bob), 1, 3, 0));

        for (FakePlayer player : List.of(alice, bob)) {
            assertEquals(List.of(new Title("COUNTDOWN_TITLE", "COUNTDOWN_SUBTITLE", 0, 20, 5)), player.titles);
            assertEquals(List.of(new Sound("COUNTDOWN", 1, 1)), player.sounds);
        }
    }

    @Test
    void scoreIsShownAboveTheHotbar() {
        events.publish(new RoundClockTicked(new Rivals(alice, bob), 1, 2, 12));

        assertEquals(List.of("SCORE"), alice.actionBars);
        assertEquals(List.of("SCORE"), bob.actionBars);
    }

    @Test
    void scorerAndOpponentSeeDifferentTitles() {
        events.publish(new PointScored(alice, bob, 1, 0));

        assertEquals("POINT_SCORED_TITLE", alice.titles.getFirst().title());
        assertEquals("POINT_LOST_TITLE", bob.titles.getFirst().title());
    }

    @Test
    void opponentHearsWhenTheirFlagIsBackHome() {
        events.publish(new GhostTouched(alice, bob, true));

        assertEquals("GHOST_TOUCHED", alice.titles.getFirst().subtitle());
        assertEquals(List.of("FLAG_RETURNED"), bob.received);
    }

    @Test
    void winnerOfAForfeitIsToldTheOpponentLeft() {
        events.publish(new MatchEnded(TestArenas.corridor("tunnel"), alice, bob, 2, 3, 60, true));

        assertEquals(List.of("MATCH_OPPONENT_LEFT"), alice.received);
        assertEquals("MATCH_WON_TITLE", alice.titles.getFirst().title());
        assertEquals("MATCH_LOST_TITLE", bob.titles.getFirst().title());
    }
}
