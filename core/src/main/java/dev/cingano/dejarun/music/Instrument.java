package dev.cingano.dejarun.music;

import dev.cingano.dejarun.api.platform.Sound;
import java.util.Locale;

/**
 * What a track is played with: a note block, the {@code DRUMS}, whose notes are {@code KICK}, {@code SNARE} and
 * {@code HAT}, or {@code SPECIAL}, whose notes are Minecraft sounds such as {@code entity.villager.no}. There is no
 * violin in Minecraft, so {@code VIOLIN} is the guitar, the closest to plucked strings.
 */
public enum Instrument {

    PIANO(noteBlock("harp")),
    BASS(noteBlock("bass")),
    GUITAR(noteBlock("guitar")),
    VIOLIN(noteBlock("guitar")),
    FLUTE(noteBlock("flute")),
    BELL(noteBlock("bell")),
    CHIME(noteBlock("chime")),
    PLING(noteBlock("pling")),
    XYLOPHONE(noteBlock("xylophone")),
    BIT(noteBlock("bit")),
    BANJO(noteBlock("banjo")),
    COW_BELL(noteBlock("cow_bell")),
    IRON_XYLOPHONE(noteBlock("iron_xylophone")),
    DIDGERIDOO(noteBlock("didgeridoo")),
    DRUMS((note, volume) -> new Sound(drum(note), volume, 1)),
    SPECIAL((note, volume) -> new Sound(note.toLowerCase(Locale.ROOT), volume, 1));

    private final Timbre timbre;

    Instrument(Timbre timbre) {
        this.timbre = timbre;
    }

    Sound sound(String note, float volume) {
        return timbre.sound(note, volume);
    }

    private static Timbre noteBlock(String name) {
        return (note, volume) -> new Sound("block.note_block." + name, volume, ScoreNotation.pitch(note));
    }

    private static String drum(String note) {
        return switch (note.toUpperCase(Locale.ROOT)) {
            case "KICK" -> "block.note_block.basedrum";
            case "SNARE" -> "block.note_block.snare";
            case "HAT" -> "block.note_block.hat";
            default -> throw new IllegalArgumentException(note + " is not KICK, SNARE or HAT");
        };
    }

    private interface Timbre {

        Sound sound(String note, float volume);
    }
}
