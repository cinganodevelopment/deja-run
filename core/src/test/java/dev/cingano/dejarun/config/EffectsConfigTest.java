package dev.cingano.dejarun.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.cingano.dejarun.api.platform.Particles;
import dev.cingano.dejarun.api.platform.Sound;
import dev.cingano.dejarun.config.EffectsConfig.ArenaPreview;
import dev.cingano.dejarun.config.EffectsConfig.GhostTrail;
import dev.cingano.dejarun.config.EffectsConfig.MenuLook;
import dev.cingano.dejarun.config.EffectsConfig.Music;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class EffectsConfigTest {

    private static final Predicate<String> SIMPLE_PARTICLES = Set.of("SMOKE", "SOUL")::contains;
    private static final Predicate<String> SOUNDS = Set.of("block.note_block.hat", "entity.player.levelup")::contains;
    private static final Set<String> SONGS = Set.of("waltz");

    @Test
    void readsTheTrail() {
        var config = EffectsConfig.from(effects(true, "SOUL", 3, 0.2), SIMPLE_PARTICLES, SOUNDS, SONGS);

        assertEquals(new GhostTrail(true, "SOUL", 3, 1, 0.2, 0), config.ghostTrail());
    }

    @Test
    void wholeNumberSpreadIsAccepted() {
        var config = EffectsConfig.from(effects(true, "SMOKE", 1, 1), SIMPLE_PARTICLES, SOUNDS, SONGS);

        assertEquals(1.0, config.ghostTrail().spread());
    }

    @Test
    void disabledTrailIsRead() {
        var config = EffectsConfig.from(effects(false, "SMOKE", 2, 0.2), SIMPLE_PARTICLES, SOUNDS, SONGS);

        assertFalse(config.ghostTrail().enabled());
    }

    @Test
    void particleTheServerCannotShowIsRejected() {
        Map<String, Object> values = effects(true, "DUST", 2, 0.2);

        assertThrows(InvalidConfigException.class, () -> EffectsConfig.from(values, SIMPLE_PARTICLES, SOUNDS, SONGS));
    }

    @Test
    void countBelowOneIsRejected() {
        Map<String, Object> values = effects(true, "SMOKE", 0, 0.2);

        assertThrows(InvalidConfigException.class, () -> EffectsConfig.from(values, SIMPLE_PARTICLES, SOUNDS, SONGS));
    }

    @Test
    void negativeSpreadIsRejected() {
        Map<String, Object> values = effects(true, "SMOKE", 2, -1);

        assertThrows(InvalidConfigException.class, () -> EffectsConfig.from(values, SIMPLE_PARTICLES, SOUNDS, SONGS));
    }

    @Test
    void olderGhostsLeaveFewerParticlesDownToOne() {
        var trail = new GhostTrail(true, "SMOKE", 4, 1, 0.2, 0);

        assertEquals(4, trail.countForAge(0));
        assertEquals(2, trail.countForAge(2));
        assertEquals(1, trail.countForAge(9));
    }

    @Test
    void readsTheArenaPreview() {
        var config = EffectsConfig.from(effects(true, "SMOKE", 2, 0.2), SIMPLE_PARTICLES, SOUNDS, SONGS);

        assertEquals(new ArenaPreview(1.5f, 24, 1, 4, 20, 2.5), config.arenaPreview());
    }

    @Test
    void dustTooBigForMinecraftIsRejected() {
        var values = effects(true, "SMOKE", 2, 0.2);
        values.put("arena-preview.dust-size", 5);

        assertThrows(InvalidConfigException.class, () -> EffectsConfig.from(values, SIMPLE_PARTICLES, SOUNDS, SONGS));
    }

    @Test
    void readsTheMenuWithColorsAsNumbers() {
        var config = EffectsConfig.from(effects(true, "SMOKE", 2, 0.2), SIMPLE_PARTICLES, SOUNDS, SONGS);

        var expected = new MenuLook(
                3.5,
                1,
                0.25,
                6,
                1.2,
                0.45,
                0.5f,
                0.7f,
                0.7f,
                1.2f,
                4,
                0xFF36B9F4,
                0x60000000,
                0xA036B9F4,
                new Particles("SOUL", 6, 0.2, 0.2, 0.2, 0));
        assertEquals(expected, config.menu());
    }

    @Test
    void colorMustBeWrittenInHexadecimal() {
        var values = effects(true, "SMOKE", 2, 0.2);
        values.put("menu.glow-color", "skyblue");

        var error = assertThrows(
                InvalidConfigException.class,
                () -> EffectsConfig.from(values, SIMPLE_PARTICLES, SOUNDS, SONGS));

        assertEquals(
                "effects.yml: menu.glow-color must be a color such as #36B9F4, or #8036B9F4 with its opacity first, "
                        + "found skyblue",
                error.getMessage());
    }

    @Test
    void menuWithoutSparksIsAccepted() {
        var values = effects(true, "SMOKE", 2, 0.2);
        values.put("menu.hover-particles.count", 0);

        assertEquals(0, EffectsConfig.from(values, SIMPLE_PARTICLES, SOUNDS, SONGS).menu().hoverParticles().count());
    }

    @Test
    void readsTheMusicOfTheLobbyAndOfTheMatches() {
        var config = EffectsConfig.from(effects(true, "SMOKE", 2, 0.2), SIMPLE_PARTICLES, SOUNDS, SONGS);

        assertEquals(new Music(true, "waltz", 0.5f), config.lobbyMusic());
        assertEquals(new Music(false, "waltz", 1), config.matchMusic());
    }

    @Test
    void songThePluginDoesNotHaveIsRejected() {
        var values = effects(true, "SMOKE", 2, 0.2);
        values.put("lobby-music.song", "tango");

        var error = assertThrows(
                InvalidConfigException.class,
                () -> EffectsConfig.from(values, SIMPLE_PARTICLES, SOUNDS, SONGS));

        assertEquals(
                "effects.yml: lobby-music.song must be one of the songs of the plugin: waltz, found tango",
                error.getMessage());
    }

    @Test
    void readsEverySound() {
        var config = EffectsConfig.from(effects(true, "SMOKE", 2, 0.2), SIMPLE_PARTICLES, SOUNDS, SONGS);

        assertEquals(new Sound("entity.player.levelup", 1, 1.5f), config.sounds().get(SoundCue.MATCH_WON));
        assertEquals(SoundCue.values().length, config.sounds().size());
    }

    @Test
    void soundTheServerDoesNotHaveIsRejected() {
        var values = effects(true, "SMOKE", 2, 0.2);
        values.put("sounds.countdown.sound", "block.note_block.cowbell");

        var error = assertThrows(
                InvalidConfigException.class,
                () -> EffectsConfig.from(values, SIMPLE_PARTICLES, SOUNDS, SONGS));

        assertEquals(
                "effects.yml: sounds.countdown.sound must be a Minecraft sound such as "
                        + "entity.experience_orb.pickup, found block.note_block.cowbell",
                error.getMessage());
    }

    private static Map<String, Object> effects(boolean enabled, String particle, int count, Number spread) {
        var values = new HashMap<String, Object>(Map.of(
                "ghost-trail.enabled", enabled,
                "ghost-trail.particle", particle,
                "ghost-trail.count", count,
                "ghost-trail.fade", 1,
                "ghost-trail.spread", spread,
                "ghost-trail.speed", 0));
        values.putAll(Map.of(
                "arena-preview.dust-size", 1.5,
                "arena-preview.ring-points", 24,
                "arena-preview.line-spacing", 1,
                "arena-preview.refresh-ticks", 4,
                "arena-preview.rise-ticks", 20,
                "arena-preview.rise-height", 2.5));
        values.putAll(menu());
        values.putAll(Map.of("lobby-music.enabled", true, "lobby-music.song", "waltz", "lobby-music.volume", 0.5));
        values.putAll(Map.of("match-music.enabled", false, "match-music.song", "waltz", "match-music.volume", 1));
        for (SoundCue cue : SoundCue.values()) {
            values.put(cue.path() + ".sound", "block.note_block.hat");
            values.put(cue.path() + ".volume", 1);
            values.put(cue.path() + ".pitch", 1.0);
        }
        values.put("sounds.match-won.sound", "entity.player.levelup");
        values.put("sounds.match-won.pitch", 1.5);
        return values;
    }

    private static Map<String, Object> menu() {
        return Map.ofEntries(
                Map.entry("menu.distance", 3.5),
                Map.entry("menu.spacing", 1),
                Map.entry("menu.label-spacing", 0.25),
                Map.entry("menu.max-width", 6.0),
                Map.entry("menu.row-spacing", 1.2),
                Map.entry("menu.label-gap", 0.45),
                Map.entry("menu.icon-scale", 0.5),
                Map.entry("menu.hover-scale", 0.7),
                Map.entry("menu.label-scale", 0.7),
                Map.entry("menu.title-scale", 1.2),
                Map.entry("menu.animation-ticks", 4),
                Map.entry("menu.glow-color", "#36B9F4"),
                Map.entry("menu.label-background", "#60000000"),
                Map.entry("menu.hover-background", "#a036b9f4"),
                Map.entry("menu.hover-particles.particle", "SOUL"),
                Map.entry("menu.hover-particles.count", 6),
                Map.entry("menu.hover-particles.spread", 0.2),
                Map.entry("menu.hover-particles.speed", 0));
    }
}
