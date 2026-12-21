package dev.cingano.dejarun.bukkit.display;

import dev.cingano.dejarun.api.menu.Hologram;
import dev.cingano.dejarun.config.EffectsConfig.MenuLook;
import org.bukkit.entity.TextDisplay;

final class DisplayText implements Hologram {

    private final TextDisplay display;
    private final MenuLook look;

    DisplayText(TextDisplay display, MenuLook look) {
        this.display = display;
        this.look = look;
    }

    @Override
    public void appear() {
        DisplayRenderer.resize(display, look.titleScale(), look.animationTicks());
    }

    @Override
    public void remove() {
        display.remove();
    }
}
