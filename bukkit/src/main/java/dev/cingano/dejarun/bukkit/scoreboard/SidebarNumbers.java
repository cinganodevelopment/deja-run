package dev.cingano.dejarun.bukkit.scoreboard;

import org.bukkit.scoreboard.Objective;

/**
 * The red numbers that Minecraft writes on the right of every line of a sidebar. Paper hides them with
 * {@code numberFormat(NumberFormat.blank())}, whose types the Spigot API does not know. Spigot cannot hide
 * them, so there they stay.
 */
final class SidebarNumbers {

    private static final String PAPER_SETTER = "numberFormat";
    private static final String PAPER_FORMAT = "io.papermc.paper.scoreboard.numbers.NumberFormat";

    private SidebarNumbers() {
    }

    static void hide(Objective objective) {
        Class<?> format;
        try {
            format = Class.forName(PAPER_FORMAT);
        } catch (ClassNotFoundException spigot) {
            return;
        }
        try {
            Object blank = format.getMethod("blank").invoke(null);
            Objective.class.getMethod(PAPER_SETTER, format).invoke(objective, blank);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot hide the numbers of the sidebar", e);
        }
    }
}
