package dev.cingano.dejarun.api.menu;

import java.util.Optional;

/**
 * A button of a menu: {@code icon} above {@code label}. Pressing it closes the menu and runs {@code action},
 * which can open another menu. A button without an action only shows something, such as a figure of the
 * statistics, and cannot be pointed at or pressed. Chat colors in the label are written with the {@code §}
 * sign, and the label can have more than one line.
 */
public record Button(Icon icon, String label, Optional<Runnable> action) {

    /**
     * A button that runs {@code action} when pressed.
     */
    public Button(Icon icon, String label, Runnable action) {
        this(icon, label, Optional.of(action));
    }
}
