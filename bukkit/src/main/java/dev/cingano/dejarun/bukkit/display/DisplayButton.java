package dev.cingano.dejarun.bukkit.display;

import dev.cingano.dejarun.api.menu.ButtonBody;
import dev.cingano.dejarun.config.EffectsConfig.MenuLook;
import org.bukkit.Color;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;

/**
 * A button pointed at grows its icon, makes it glow and changes the background of its label.
 */
final class DisplayButton implements ButtonBody {

    private final ItemDisplay icon;
    private final TextDisplay label;
    private final Interaction box;
    private final MenuLook look;

    DisplayButton(ItemDisplay icon, TextDisplay label, Interaction box, MenuLook look) {
        this.icon = icon;
        this.label = label;
        this.box = box;
        this.look = look;
    }

    @Override
    public void appear() {
        DisplayRenderer.resize(icon, look.iconScale(), look.animationTicks());
        DisplayRenderer.resize(label, look.labelScale(), look.animationTicks());
    }

    @Override
    public void highlight(boolean pointed) {
        DisplayRenderer.resize(icon, pointed ? look.hoverScale() : look.iconScale(), look.animationTicks());
        icon.setGlowing(pointed);
        label.setBackgroundColor(Color.fromARGB(pointed ? look.hoverBackground() : look.labelBackground()));
    }

    @Override
    public void remove() {
        icon.remove();
        label.remove();
        box.remove();
    }
}
