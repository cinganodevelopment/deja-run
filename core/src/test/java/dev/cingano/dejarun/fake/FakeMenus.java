package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Menu;
import dev.cingano.dejarun.api.menu.Menus;
import dev.cingano.dejarun.api.platform.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * Menus that are only remembered, with the player they were opened for.
 */
public final class FakeMenus implements Menus {

    public final List<Menu> opened = new ArrayList<>();
    public final List<Player> viewers = new ArrayList<>();

    @Override
    public void open(Player viewer, Menu menu) {
        opened.add(menu);
        viewers.add(viewer);
    }

    public Menu last() {
        return opened.getLast();
    }

    public List<String> labels() {
        return last().buttons().stream().map(Button::label).toList();
    }

    /**
     * Presses the button of the last menu that has {@code label}.
     */
    public void press(String label) {
        for (Button button : last().buttons()) {
            if (button.label().equals(label)) {
                button.action().orElseThrow().run();
                return;
            }
        }
        throw new AssertionError("No button " + label + " in " + labels());
    }
}
