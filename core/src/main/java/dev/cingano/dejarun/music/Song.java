package dev.cingano.dejarun.music;

import static dev.cingano.dejarun.clock.GameClock.TICKS_PER_SECOND;

import dev.cingano.dejarun.api.platform.Sound;
import java.util.ArrayList;
import java.util.List;

/**
 * A song ready to be played: what sounds at every step, and how many steps go by in a minute.
 */
public record Song(String id, String title, String author, int stepsPerMinute, List<List<Sound>> steps) {

    static final int TICKS_PER_MINUTE = 60 * TICKS_PER_SECOND;

    public Song {
        if (steps.isEmpty()) {
            throw new IllegalArgumentException(id + " has no notes");
        }
        if (stepsPerMinute < 1 || stepsPerMinute > TICKS_PER_MINUTE) {
            throw new IllegalArgumentException(
                    id + " has " + stepsPerMinute + " steps per minute, not from 1 to " + TICKS_PER_MINUTE);
        }
        steps = steps.stream().map(List::copyOf).toList();
    }

    public static Builder named(String id, String title, String author, int beatsPerMinute) {
        return new Builder(id, title, author, beatsPerMinute);
    }

    /**
     * Puts the tracks of a song together. They all start at the first step, and the song lasts as long as the
     * longest one. The same instrument can have more than one track.
     */
    public static final class Builder {

        private final String id;
        private final String title;
        private final String author;
        private final int beatsPerMinute;
        private final List<List<Sound>> steps = new ArrayList<>();
        private int stepsPerBeat = 1;

        private Builder(String id, String title, String author, int beatsPerMinute) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.beatsPerMinute = beatsPerMinute;
        }

        public Builder stepsPerBeat(int value) {
            stepsPerBeat = value;
            return this;
        }

        public Builder track(Instrument instrument, String score) {
            return track(instrument, 1, score);
        }

        /**
         * Adds a track written as {@link ScoreNotation} says. {@code volume} goes from 0 to 1.
         */
        public Builder track(Instrument instrument, float volume, String score) {
            List<List<Sound>> track = ScoreNotation.read(instrument, volume, score);
            while (steps.size() < track.size()) {
                steps.add(new ArrayList<>());
            }
            for (int step = 0; step < track.size(); step++) {
                steps.get(step).addAll(track.get(step));
            }
            return this;
        }

        public Song build() {
            return new Song(id, title, author, beatsPerMinute * stepsPerBeat, steps);
        }
    }
}
