package dev.cingano.dejarun.api.menu;

import dev.cingano.dejarun.api.platform.Player;

/**
 * The menus that players see in the world in front of them, each one seen only by the player who opened it.
 */
public interface Menus {

    /**
     * Shows {@code menu} in front of {@code viewer}, in place of the menu they had open, if any. A menu with
     * more buttons than fit at once has pages.
     */
    void open(Player viewer, Menu menu);
}
