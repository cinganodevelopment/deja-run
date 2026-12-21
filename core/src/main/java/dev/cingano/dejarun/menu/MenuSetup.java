package dev.cingano.dejarun.menu;

import dev.cingano.dejarun.api.menu.MenuRenderer;
import dev.cingano.dejarun.api.platform.Sound;
import dev.cingano.dejarun.config.EffectsConfig.MenuLook;
import dev.cingano.dejarun.config.GameConfig.MenuSettings;
import dev.cingano.dejarun.config.SoundCue;
import dev.cingano.dejarun.message.Messages;
import java.util.Map;

/**
 * What every menu needs besides its viewer and its buttons: how its pieces appear in the world, how it is
 * laid out and looks, its sounds and its texts.
 */
public record MenuSetup(
        MenuRenderer renderer,
        MenuSettings settings,
        MenuLook look,
        Map<SoundCue, Sound> sounds,
        Messages messages) {
}
