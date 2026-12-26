package dev.cingano.dejarun.music;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Sound;

/**
 * Plays a song to one player, from the beginning and over and over.
 */
final class SongPlayer {

    private final Song song;
    private final Player listener;
    private final float volume;
    private int step;
    // Counted in steps per minute, so that a song keeps its tempo even if its steps are not a whole number of ticks.
    private int progress = Song.TICKS_PER_MINUTE;

    SongPlayer(Song song, Player listener, float volume) {
        this.song = song;
        this.listener = listener;
        this.volume = volume;
    }

    void tick() {
        if (progress >= Song.TICKS_PER_MINUTE) {
            progress -= Song.TICKS_PER_MINUTE;
            for (Sound sound : song.steps().get(step)) {
                listener.playMusic(new Sound(sound.key(), sound.volume() * volume, sound.pitch()));
            }
            step = (step + 1) % song.steps().size();
        }
        progress += song.stepsPerMinute();
    }

    void stop() {
        listener.stopMusic();
    }
}
