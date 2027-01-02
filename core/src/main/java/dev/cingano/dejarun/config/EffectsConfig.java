package dev.cingano.dejarun.config;

import dev.cingano.dejarun.api.platform.Particles;
import dev.cingano.dejarun.api.platform.Sound;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The look and sound of the game, from {@code effects.yml}: the trail of the ghosts, the preview shown while
 * preparing an arena, the menus, the music of the lobby and of the matches, and a sound for every moment that has
 * one.
 */
public record EffectsConfig(
        GhostTrail ghostTrail,
        ArenaPreview arenaPreview,
        MenuLook menu,
        Music lobbyMusic,
        Music matchMusic,
        Map<SoundCue, Sound> sounds) {

    public static final String FILE = "effects.yml";

    // The sizes Minecraft accepts for dust.
    private static final double MIN_DUST_SIZE = 0.01;
    private static final double MAX_DUST_SIZE = 4;
    private static final double MIN_LINE_SPACING = 0.1;
    private static final double MIN_SPACING = 0.1;
    private static final double MIN_SCALE = 0.01;

    public EffectsConfig {
        sounds = Map.copyOf(sounds);
    }

    /**
     * Reads {@code effects.yml}. {@code isSimpleParticle} tells which particle names the server has and
     * can show without extra data, {@code isSound} which sound keys it has. {@code songs} are the ids of the
     * songs there are.
     */
    public static EffectsConfig from(
            Map<String, Object> values,
            Predicate<String> isSimpleParticle,
            Predicate<String> isSound,
            Set<String> songs) {
        var section = new ConfigSection(FILE, values);
        return new EffectsConfig(
                ghostTrail(section, isSimpleParticle),
                arenaPreview(section),
                menu(section, isSimpleParticle),
                music(section, "lobby-music", songs),
                music(section, "match-music", songs),
                sounds(section, isSound));
    }

    private static GhostTrail ghostTrail(ConfigSection section, Predicate<String> isSimpleParticle) {
        return new GhostTrail(
                section.flag("ghost-trail.enabled"),
                particle(section, "ghost-trail.particle", isSimpleParticle),
                section.wholeNumber("ghost-trail.count", 1),
                section.wholeNumber("ghost-trail.fade", 0),
                section.number("ghost-trail.spread", 0),
                section.number("ghost-trail.speed", 0));
    }

    private static ArenaPreview arenaPreview(ConfigSection section) {
        return new ArenaPreview(
                (float) section.number("arena-preview.dust-size", MIN_DUST_SIZE, MAX_DUST_SIZE),
                section.wholeNumber("arena-preview.ring-points", 1),
                section.number("arena-preview.line-spacing", MIN_LINE_SPACING),
                section.wholeNumber("arena-preview.refresh-ticks", 1),
                section.wholeNumber("arena-preview.rise-ticks", 1),
                section.number("arena-preview.rise-height", 0));
    }

    private static MenuLook menu(ConfigSection section, Predicate<String> isSimpleParticle) {
        double spread = section.number("menu.hover-particles.spread", 0);
        return new MenuLook(
                section.number("menu.distance", 1),
                section.number("menu.spacing", MIN_SPACING),
                section.number("menu.label-spacing", 0),
                section.number("menu.max-width", MIN_SPACING),
                section.number("menu.row-spacing", MIN_SPACING),
                section.number("menu.label-gap", 0),
                (float) section.number("menu.icon-scale", MIN_SCALE),
                (float) section.number("menu.hover-scale", MIN_SCALE),
                (float) section.number("menu.label-scale", MIN_SCALE),
                (float) section.number("menu.title-scale", MIN_SCALE),
                section.wholeNumber("menu.animation-ticks", 1),
                section.color("menu.glow-color"),
                section.color("menu.label-background"),
                section.color("menu.hover-background"),
                new Particles(
                        particle(section, "menu.hover-particles.particle", isSimpleParticle),
                        section.wholeNumber("menu.hover-particles.count", 0),
                        spread,
                        spread,
                        spread,
                        section.number("menu.hover-particles.speed", 0)));
    }

    private static Music music(ConfigSection section, String path, Set<String> songs) {
        String song = section.text(path + ".song");
        if (!songs.contains(song)) {
            throw section.invalid(path + ".song", "one of the songs of the plugin: " + String.join(", ", songs));
        }
        return new Music(
                section.flag(path + ".enabled"),
                song,
                (float) section.number(path + ".volume", 0));
    }

    private static String particle(ConfigSection section, String path, Predicate<String> isSimpleParticle) {
        if (section.value(path) instanceof String particle && isSimpleParticle.test(particle)) {
            return particle;
        }
        throw section.invalid(path, "a particle that needs no extra data, such as SMOKE");
    }

    private static Map<SoundCue, Sound> sounds(ConfigSection section, Predicate<String> isSound) {
        var sounds = new EnumMap<SoundCue, Sound>(SoundCue.class);
        for (SoundCue cue : SoundCue.values()) {
            sounds.put(cue, new Sound(
                    sound(section, cue.path() + ".sound", isSound),
                    (float) section.number(cue.path() + ".volume", 0),
                    (float) section.number(cue.path() + ".pitch", 0.5)));
        }
        return sounds;
    }

    private static String sound(ConfigSection section, String path, Predicate<String> isSound) {
        if (section.value(path) instanceof String sound && isSound.test(sound)) {
            return sound;
        }
        throw section.invalid(path, "a Minecraft sound such as entity.experience_orb.pickup");
    }

    /**
     * The trail of particles behind ghosts. The ghost of the last round leaves {@code count} particles per
     * tick, and every round older leaves {@code fade} fewer, down to one.
     */
    public record GhostTrail(boolean enabled, String particle, int count, int fade, double spread, double speed) {

        public int countForAge(int age) {
            return Math.max(1, count - age * fade);
        }
    }

    /**
     * The preview an administrator sees while preparing an arena, made of dust of the flag colors: a ring as
     * wide as the base around each base and a line between the two, redrawn every {@code refreshTicks}
     * ticks, and a spiral that rises {@code riseHeight} blocks around a base in {@code riseTicks} ticks when
     * the base is placed.
     */
    public record ArenaPreview(
            float dustSize,
            int ringPoints,
            double lineSpacing,
            int refreshTicks,
            int riseTicks,
            double riseHeight) {
    }

    /**
     * How menus look. A menu stands {@code distance} blocks in front of the eyes of its viewer. In a row the
     * middles of two buttons are at least {@code spacing} blocks apart, and further apart when their labels
     * are wide, so that the widest one keeps {@code labelSpacing} blocks from the next. A row is at most
     * {@code maxWidth} blocks wide, so wide labels leave room for fewer buttons in it. The rows are
     * {@code rowSpacing} blocks apart. In its cell a button has the middle of its icon {@code labelGap}
     * blocks above the top of its label. Icons, labels and titles are drawn at their own scale. A button
     * pointed at grows its icon to {@code hoverScale}, makes it glow in {@code glowColor}, gives off
     * {@code hoverParticles} (none if their count is 0) and changes the background of its label from
     * {@code labelBackground} to {@code hoverBackground}. Growing and shrinking take {@code animationTicks}
     * ticks. Colors have their opacity in the highest byte.
     */
    public record MenuLook(
            double distance,
            double spacing,
            double labelSpacing,
            double maxWidth,
            double rowSpacing,
            double labelGap,
            float iconScale,
            float hoverScale,
            float labelScale,
            float titleScale,
            int animationTicks,
            int glowColor,
            int labelBackground,
            int hoverBackground,
            Particles hoverParticles) {
    }

    /**
     * A song, by its id, that players hear in the lobby or during a match.
     */
    public record Music(boolean enabled, String song, float volume) {
    }
}
