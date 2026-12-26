package dev.cingano.dejarun.music;

import dev.cingano.dejarun.api.platform.Sound;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How scores are written. Steps are divided by spaces, commas or bars. A step is a note such as {@code F#4}, more
 * notes together such as {@code A4+C#5}, or a rest, {@code -} or {@code REST}. {@code F#4*3} is a note followed by
 * two empty steps. A note without its octave is in the fourth.
 */
final class ScoreNotation {

    private static final Pattern STEP = Pattern.compile("[^\\s,|]+");
    private static final Pattern HELD = Pattern.compile("([^*]+)\\*([1-9]\\d{0,3})");
    private static final Pattern NOTE = Pattern.compile("([A-Ga-g])([#b]?)(\\d?)");
    private static final int SEMITONES_PER_OCTAVE = 12;
    // From C to the notes A, B, C, D, E, F and G of the same octave.
    private static final int[] SEMITONES = {9, 11, 0, 2, 4, 5, 7};
    // Note blocks have the pitch of F#4, and Minecraft can move it by an octave at most.
    private static final int NATURAL = 4 * SEMITONES_PER_OCTAVE + 6;

    private ScoreNotation() {
    }

    /**
     * The sounds of every step of {@code score}.
     */
    static List<List<Sound>> read(Instrument instrument, float volume, String score) {
        var steps = new ArrayList<List<Sound>>();
        for (MatchResult step : STEP.matcher(score).results().toList()) {
            Matcher held = HELD.matcher(step.group());
            boolean isHeld = held.matches();
            String notes = isHeld ? held.group(1) : step.group();
            int length = isHeld ? Integer.parseInt(held.group(2)) : 1;
            try {
                steps.add(sounds(instrument, volume, notes));
            } catch (IllegalArgumentException e) {
                int number = steps.size() + 1;
                throw new IllegalArgumentException(instrument + ", step " + number + ": " + e.getMessage(), e);
            }
            for (int empty = 1; empty < length; empty++) {
                steps.add(List.of());
            }
        }
        return steps;
    }

    static float pitch(String note) {
        Matcher parts = NOTE.matcher(note);
        if (!parts.matches()) {
            throw new IllegalArgumentException(note + " is not a note such as F#4");
        }
        int octave = parts.group(3).isEmpty() ? 4 : Integer.parseInt(parts.group(3));
        int accidental = switch (parts.group(2)) {
            case "#" -> 1;
            case "b" -> -1;
            default -> 0;
        };
        int semitone = SEMITONES[Character.toUpperCase(note.charAt(0)) - 'A'];
        int distance = octave * SEMITONES_PER_OCTAVE + semitone + accidental - NATURAL;
        if (Math.abs(distance) > SEMITONES_PER_OCTAVE) {
            throw new IllegalArgumentException(note + " is not between F#3 and F#5");
        }
        return (float) Math.pow(2, (double) distance / SEMITONES_PER_OCTAVE);
    }

    private static List<Sound> sounds(Instrument instrument, float volume, String notes) {
        if (notes.equals("-") || notes.equalsIgnoreCase("REST")) {
            return List.of();
        }
        var sounds = new ArrayList<Sound>();
        for (String note : notes.split("\\+", -1)) {
            sounds.add(instrument.sound(note, volume));
        }
        return sounds;
    }
}
