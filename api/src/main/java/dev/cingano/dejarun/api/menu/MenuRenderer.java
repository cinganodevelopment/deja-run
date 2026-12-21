package dev.cingano.dejarun.api.menu;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;

/**
 * How the pieces of a menu appear in the world. Each piece is seen only by its viewer, and is too small to
 * see until it appears.
 */
public interface MenuRenderer {

    /**
     * Creates {@code text} for {@code viewer}, standing on {@code position}, such as the title of a menu.
     * Chat colors are written with the {@code §} sign.
     */
    Hologram text(Player viewer, World world, Position position, String text);

    /**
     * Creates a button for {@code viewer}, {@code icon} above {@code label}, filling the cell of the menu
     * whose middle is {@code position} and which is {@code width} blocks wide, where the viewer can click it.
     * Chat colors in the label are written with the {@code §} sign.
     */
    ButtonBody button(Player viewer, World world, Position position, Icon icon, String label, double width);

    /**
     * How many blocks wide the longest line of {@code label} is, as a button shows it.
     */
    double labelWidth(String label);
}
