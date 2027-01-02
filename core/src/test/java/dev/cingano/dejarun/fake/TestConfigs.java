package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Particles;
import dev.cingano.dejarun.api.platform.Sound;
import dev.cingano.dejarun.config.EditorTool;
import dev.cingano.dejarun.config.EffectsConfig;
import dev.cingano.dejarun.config.EffectsConfig.ArenaPreview;
import dev.cingano.dejarun.config.EffectsConfig.GhostTrail;
import dev.cingano.dejarun.config.EffectsConfig.MenuLook;
import dev.cingano.dejarun.config.EffectsConfig.Music;
import dev.cingano.dejarun.config.GameConfig;
import dev.cingano.dejarun.config.GameConfig.ContactBox;
import dev.cingano.dejarun.config.GameConfig.EditorSettings;
import dev.cingano.dejarun.config.GameConfig.InstanceSettings;
import dev.cingano.dejarun.config.GameConfig.LedgerSettings;
import dev.cingano.dejarun.config.GameConfig.LobbySettings;
import dev.cingano.dejarun.config.GameConfig.MenuSettings;
import dev.cingano.dejarun.config.GameConfig.Range;
import dev.cingano.dejarun.config.GameConfig.RoundTimes;
import dev.cingano.dejarun.config.GameConfig.ToolItem;
import dev.cingano.dejarun.config.MenuIcon;
import dev.cingano.dejarun.config.SoundCue;
import java.util.EnumMap;
import java.util.Map;

public final class TestConfigs {

    private TestConfigs() {
    }

    /**
     * Points to win: 2. Countdown 1 second, rounds of at most 5 seconds, pause 1 second. Bases of radius 2,
     * a countdown of 3 seconds in the lobby, 5 to wait for a party, 1 before going to the hub and 2 to get there.
     * Results are tried again after 5 seconds, and so is the manager of the instances, without a token. Players see a
     * sidebar and the console a log. Arenas are expected to be 25 to 35 blocks long, with rounds of 2 to 4 seconds,
     * and the name of a new arena is awaited 3 seconds.
     * Menus have pages of 2 rows of 3 buttons and close 4 blocks away, and every icon is the name of its button.
     */
    public static GameConfig game() {
        return new GameConfig(
                2,
                new RoundTimes(20, 100, 20),
                2,
                new ContactBox(0.6, 1.8),
                DyeColor.LIGHT_BLUE,
                DyeColor.ORANGE,
                new LobbySettings(60, 100, "hub", 20, 40),
                10,
                new LedgerSettings("Capture", "Take the flag", "BANNER", "Played", "Won", "Points", 100),
                new InstanceSettings("", 100),
                true,
                true,
                new EditorSettings(tools(), new Range(25, 35), new Range(40, 80), 60),
                new MenuSettings(3, 2, 4, icons()));
    }

    /**
     * No ghost trail and no music. The preview has rings of 4 points and a dot every 5 blocks
     * between the bases, redrawn every 2 ticks, and a spiral that rises 2 blocks in 4 ticks. Menus stand 3
     * blocks away, with buttons at least 1 block apart and labels 0.2 apart, in rows at most 5 blocks wide and
     * 1.2 blocks apart. Every sound is the name of its moment.
     */
    public static EffectsConfig effects() {
        var sounds = new EnumMap<SoundCue, Sound>(SoundCue.class);
        for (SoundCue cue : SoundCue.values()) {
            sounds.put(cue, new Sound(cue.name(), 1, 1));
        }
        return new EffectsConfig(
                new GhostTrail(false, "SMOKE", 1, 0, 0, 0),
                new ArenaPreview(1, 4, 5, 2, 4, 2),
                new MenuLook(
                        3,
                        1,
                        0.2,
                        5,
                        1.2,
                        0.4,
                        0.5f,
                        0.7f,
                        0.7f,
                        1.2f,
                        4,
                        0xFF36B9F4,
                        0x60000000,
                        0xA036B9F4,
                        new Particles("ELECTRIC_SPARK", 6, 0.2, 0.2, 0.2, 0)),
                new Music(false, "song", 1),
                new Music(false, "song", 1),
                sounds);
    }

    private static Map<MenuIcon, String> icons() {
        var icons = new EnumMap<MenuIcon, String>(MenuIcon.class);
        for (MenuIcon icon : MenuIcon.values()) {
            icons.put(icon, icon.name());
        }
        return icons;
    }

    private static Map<EditorTool, ToolItem> tools() {
        return Map.of(
                EditorTool.FIRST_BASE, new ToolItem("LIGHT_BLUE_BANNER", 0),
                EditorTool.SECOND_BASE, new ToolItem("ORANGE_BANNER", 1),
                EditorTool.TEST_RUN, new ToolItem("CLOCK", 4),
                EditorTool.SAVE, new ToolItem("LIME_DYE", 7),
                EditorTool.CANCEL, new ToolItem("BARRIER", 8));
    }
}
