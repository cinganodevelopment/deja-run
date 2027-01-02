package dev.cingano.dejarun.music;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.clock.Subscription;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.lobby.event.WaitingOver;
import dev.cingano.dejarun.lobby.event.WaitingTicked;

/**
 * Plays a song to each player who waits in the lobby, until their match starts or they leave.
 */
public final class WaitingMusic implements Feature {

    private final GameClock clock;
    private final Events events;
    private final Jukebox jukebox;
    private Subscription ticking;

    public WaitingMusic(GameClock clock, Events events, Song song, float volume) {
        this.clock = clock;
        this.events = events;
        this.jukebox = new Jukebox(song, volume);
    }

    @Override
    public void start() {
        events.subscribe(WaitingTicked.class, event -> jukebox.play(event.player()));
        events.subscribe(WaitingOver.class, event -> jukebox.silence(event.player()));
        ticking = clock.onTick(jukebox::tick);
    }

    @Override
    public void stop() {
        ticking.cancel();
        jukebox.stop();
    }
}
