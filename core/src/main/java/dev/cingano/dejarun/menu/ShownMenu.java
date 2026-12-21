package dev.cingano.dejarun.menu;

import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.ButtonBody;
import dev.cingano.dejarun.api.menu.Hologram;
import dev.cingano.dejarun.api.platform.Particles;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.config.EffectsConfig.MenuLook;
import dev.cingano.dejarun.config.SoundCue;
import dev.cingano.dejarun.menu.MenuFrame.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A menu in the world in front of its viewer: its title above rows of buttons, each row centered, and the
 * button the viewer points at. The pieces appear on the first tick, and only from then on a button can be
 * pointed at and pressed, so that a click that opened the menu cannot press one of its buttons too.
 */
final class ShownMenu {

    private final Player viewer;
    private final Position origin;
    private final MenuFrame frame;
    private final MenuSetup setup;
    private final List<Hologram> pieces;
    private final List<Pressable> buttons;
    private Pressable pointed;
    private boolean appeared;

    private ShownMenu(Player viewer, MenuFrame frame, MenuSetup setup, List<Hologram> pieces, List<Pressable> buttons) {
        this.viewer = viewer;
        this.origin = viewer.position();
        this.frame = frame;
        this.setup = setup;
        this.pieces = pieces;
        this.buttons = buttons;
    }

    /**
     * Puts {@code title} and {@code rows} of buttons, the top row first, on {@code frame}, centered on its
     * middle.
     */
    static ShownMenu show(Player viewer, MenuFrame frame, String title, List<Row> rows, MenuSetup setup) {
        MenuLook look = setup.look();
        double top = rows.size() * look.rowSpacing() / 2;
        var pieces = new ArrayList<Hologram>();
        var pressables = new ArrayList<Pressable>();
        pieces.add(setup.renderer().text(viewer, frame.world(), frame.at(new Point(0, top)), title));
        for (var row = 0; row < rows.size(); row++) {
            List<Button> buttons = rows.get(row).buttons();
            double width = rows.get(row).spacing();
            for (var column = 0; column < buttons.size(); column++) {
                var cell = new Point(
                        (column - (buttons.size() - 1) / 2.0) * width,
                        top - (row + 0.5) * look.rowSpacing());
                Button button = buttons.get(column);
                ButtonBody body = setup.renderer()
                        .button(viewer, frame.world(), frame.at(cell), button.icon(), button.label(), width);
                pieces.add(body);
                button.action().ifPresent(action -> pressables.add(new Pressable(body, cell, width, action)));
            }
        }
        return new ShownMenu(viewer, frame, setup, pieces, pressables);
    }

    Player viewer() {
        return viewer;
    }

    void tick() {
        if (!appeared) {
            appeared = true;
            for (Hologram piece : pieces) {
                piece.appear();
            }
        }
        Pressable now = frame.pointed(viewer.eyes()).flatMap(this::buttonAt).orElse(null);
        if (now == pointed) {
            return;
        }
        if (pointed != null) {
            pointed.body().highlight(false);
        }
        if (now != null) {
            point(now);
        }
        pointed = now;
    }

    /**
     * What pressing the button the viewer points at does, if they point at one.
     */
    Optional<Runnable> pointedAction() {
        return Optional.ofNullable(pointed).map(Pressable::action);
    }

    /**
     * Whether the viewer went to another world, or walked more than {@code distance} blocks away from where they
     * stood when the menu opened.
     */
    boolean isLeftBehind(double distance) {
        return !viewer.world().name().equals(frame.world().name())
                || viewer.position().horizontalDistance(origin) > distance;
    }

    void remove() {
        for (Hologram piece : pieces) {
            piece.remove();
        }
    }

    private Optional<Pressable> buttonAt(Point point) {
        MenuLook look = setup.look();
        for (Pressable button : buttons) {
            if (Math.abs(point.right() - button.cell().right()) <= button.width() / 2
                    && Math.abs(point.up() - button.cell().up()) <= look.rowSpacing() / 2) {
                return Optional.of(button);
            }
        }
        return Optional.empty();
    }

    private void point(Pressable button) {
        button.body().highlight(true);
        viewer.playSound(setup.sounds().get(SoundCue.BUTTON_POINTED));
        Particles sparks = setup.look().hoverParticles();
        if (sparks.count() > 0) {
            Point icon = new Point(button.cell().right(), button.cell().up() + setup.look().labelGap() / 2);
            Position at = frame.at(icon);
            viewer.showParticles(sparks, at.x(), at.y(), at.z());
        }
    }

    /**
     * A row of buttons whose middles are {@code spacing} blocks apart.
     */
    record Row(List<Button> buttons, double spacing) {
    }

    private record Pressable(ButtonBody body, Point cell, double width, Runnable action) {
    }
}
