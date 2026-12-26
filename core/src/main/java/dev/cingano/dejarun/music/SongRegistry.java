package dev.cingano.dejarun.music;

import dev.cingano.dejarun.api.platform.Sound;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * The songs of the plugin by their id.
 */
public final class SongRegistry {

    private final Map<String, Song> songs;

    private SongRegistry(Map<String, Song> songs) {
        this.songs = songs;
    }

    /**
     * Composes every song. {@code isSound} tells which sound keys the server has.
     */
    public static SongRegistry of(List<SongFile> files, Predicate<String> isSound) {
        var songs = new TreeMap<String, Song>();
        for (SongFile file : files) {
            Song song = file.compose();
            checkSounds(song, isSound);
            if (songs.putIfAbsent(song.id(), song) != null) {
                throw new IllegalArgumentException("Two songs have the id " + song.id());
            }
        }
        return new SongRegistry(songs);
    }

    public Set<String> ids() {
        return Collections.unmodifiableSet(songs.keySet());
    }

    public Song song(String id) {
        return songs.get(id);
    }

    private static void checkSounds(Song song, Predicate<String> isSound) {
        for (List<Sound> step : song.steps()) {
            for (Sound sound : step) {
                if (!isSound.test(sound.key())) {
                    throw new IllegalArgumentException(song.id() + " has an unknown sound, " + sound.key());
                }
            }
        }
    }
}
