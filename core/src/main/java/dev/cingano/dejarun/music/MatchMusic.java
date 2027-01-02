package dev.cingano.dejarun.music;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.clock.Subscription;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.MatchStarted;
import java.util.List;

/**
 * Plays a song to the two players of every match, from its beginning to its end.
 */
public final class MatchMusic implements Feature {

    private final GameClock clock;
    private final Events events;
    private final Jukebox jukebox;
    private Subscription ticking;

    public MatchMusic(GameClock clock, Events events, Song song, float volume) {
        this.clock = clock;
        this.events = events;
        this.jukebox = new Jukebox(song, volume);
    }

    @Override
    public void start() {
        events.subscribe(MatchStarted.class, event -> event.rivals().both().forEach(jukebox::play));
        events.subscribe(MatchEnded.class, event -> List.of(event.winner(), event.loser()).forEach(jukebox::silence));
        ticking = clock.onTick(jukebox::tick);
    }

    @Override
    public void stop() {
        ticking.cancel();
        jukebox.stop();
    }
}
