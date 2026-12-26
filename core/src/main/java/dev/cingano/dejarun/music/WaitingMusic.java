package dev.cingano.dejarun.music;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.clock.Subscription;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.lobby.event.WaitingOver;
import dev.cingano.dejarun.lobby.event.WaitingTicked;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Plays a song to each player who waits in the lobby, until their match starts or they leave.
 */
public final class WaitingMusic implements Feature {

    private final GameClock clock;
    private final Events events;
    private final Song song;
    private final float volume;
    private final Map<UUID, SongPlayer> playing = new HashMap<>();
    private Subscription ticking;

    public WaitingMusic(GameClock clock, Events events, Song song, float volume) {
        this.clock = clock;
        this.events = events;
        this.song = song;
        this.volume = volume;
    }

    @Override
    public void start() {
        events.subscribe(WaitingTicked.class, event -> play(event.player()));
        events.subscribe(WaitingOver.class, event -> silence(event.player()));
        ticking = clock.onTick(this::tick);
    }

    @Override
    public void stop() {
        ticking.cancel();
        playing.values().forEach(SongPlayer::stop);
        playing.clear();
    }

    private void tick() {
        playing.values().forEach(SongPlayer::tick);
    }

    private void play(Player player) {
        playing.computeIfAbsent(player.id(), id -> new SongPlayer(song, player, volume));
    }

    private void silence(Player player) {
        SongPlayer songPlayer = playing.remove(player.id());
        if (songPlayer != null) {
            songPlayer.stop();
        }
    }
}
