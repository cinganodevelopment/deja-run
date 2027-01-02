package dev.cingano.dejarun.music;

import dev.cingano.dejarun.api.platform.Player;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Plays a song to many players, each from the moment they start listening.
 */
final class Jukebox {

    private final Song song;
    private final float volume;
    private final Map<UUID, SongPlayer> playing = new HashMap<>();

    Jukebox(Song song, float volume) {
        this.song = song;
        this.volume = volume;
    }

    /**
     * Starts the song for {@code player}, unless they are already listening to it.
     */
    void play(Player player) {
        playing.computeIfAbsent(player.id(), id -> new SongPlayer(song, player, volume));
    }

    void silence(Player player) {
        SongPlayer songPlayer = playing.remove(player.id());
        if (songPlayer != null) {
            songPlayer.stop();
        }
    }

    void tick() {
        playing.values().forEach(SongPlayer::tick);
    }

    void stop() {
        playing.values().forEach(SongPlayer::stop);
        playing.clear();
    }
}
