package dev.cingano.dejarun.api.sidebar;

import java.util.List;

/**
 * The box of lines that one player sees on the right of the screen.
 */
public interface Sidebar {

    /**
     * Shows {@code title} above {@code lines}, the top line first. Chat colors are written with the {@code §}
     * sign. Minecraft shows at most 15 lines.
     */
    void update(String title, List<String> lines);

    /**
     * Takes the sidebar away and gives the player back the one they had before, if any.
     */
    void remove();
}
