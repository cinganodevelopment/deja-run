package dev.cingano.dejarun.api.sidebar;

import dev.cingano.dejarun.api.platform.Player;

/**
 * How sidebars appear on the screen of a player.
 */
public interface SidebarRenderer {

    /**
     * Shows {@code viewer} an empty sidebar that only they can see, in place of the one they had, if any.
     * Ghosts look the same to them as without it.
     */
    Sidebar show(Player viewer);
}
