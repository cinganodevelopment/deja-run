package dev.cingano.dejarun.api.menu;

import java.util.List;

/**
 * A menu as its viewer sees it: {@code title} above {@code buttons}, laid out in rows. Chat colors in the
 * title are written with the {@code §} sign, and the title can have more than one line.
 */
public record Menu(String title, List<Button> buttons) {

    /**
     * Copies {@code buttons}, so later changes to that list do not reach the menu.
     */
    public Menu {
        buttons = List.copyOf(buttons);
    }
}
