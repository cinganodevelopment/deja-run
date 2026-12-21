package dev.cingano.dejarun.menu;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Menu;
import dev.cingano.dejarun.api.menu.Menus;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.clock.Subscription;
import dev.cingano.dejarun.config.MenuIcon;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.config.SoundCue;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerClicked;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.menu.ShownMenu.Row;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The menus players see in the world in front of them, each one only by its viewer. The buttons grow into
 * place, the one pointed at stands out, and a click presses it. Pressing a button closes the menu, and so
 * does walking away. A menu has a row of buttons at the bottom to close it, to turn its pages and, when it
 * was opened by pressing a button of another menu, to go back to that one.
 */
public final class HologramMenus implements Menus, Feature {

    private final GameClock clock;
    private final Events events;
    private final MenuSetup setup;
    private final Map<UUID, Open> open = new HashMap<>();
    // The pages a viewer went through to reach the one whose button they are pressing.
    private final Map<UUID, List<Page>> pressing = new HashMap<>();
    private Subscription ticking;

    public HologramMenus(GameClock clock, Events events, MenuSetup setup) {
        this.clock = clock;
        this.events = events;
        this.setup = setup;
    }

    @Override
    public void start() {
        events.subscribe(PlayerClicked.class, event -> click(event.player()));
        events.subscribe(PlayerLeft.class, event -> close(event.player().id()));
        ticking = clock.onTick(this::tick);
    }

    @Override
    public void stop() {
        ticking.cancel();
        for (Open shown : open.values()) {
            shown.menu().remove();
        }
        open.clear();
    }

    @Override
    public void open(Player viewer, Menu menu) {
        show(viewer, new Page(menu, 0), pressing.getOrDefault(viewer.id(), List.of()));
    }

    private void show(Player viewer, Page page, List<Page> history) {
        close(viewer.id());
        var frame = MenuFrame.before(viewer, setup.look().distance());
        var menu = ShownMenu.show(viewer, frame, title(page), rows(viewer, page, history), setup);
        var trail = new ArrayList<>(history);
        trail.add(page);
        open.put(viewer.id(), new Open(menu, List.copyOf(trail)));
        viewer.playSound(setup.sounds().get(SoundCue.MENU_OPENED));
    }

    private String title(Page page) {
        int pages = pages(page.menu());
        if (pages == 1) {
            return page.menu().title();
        }
        return setup.messages().format(
                Message.MENU_PAGE,
                Map.of("title", page.menu().title(), "page", page.index() + 1, "pages", pages));
    }

    /**
     * The rows of buttons of {@code page}, then the row to move between menus. The rows of the page keep the
     * same spacing, from the widest label of the whole menu, so that its columns line up on every page.
     */
    private List<Row> rows(Player viewer, Page page, List<Page> history) {
        List<Button> buttons = page.menu().buttons();
        int columns = columns(page.menu());
        int size = columns * setup.settings().rows();
        int first = page.index() * size;
        int end = Math.min(buttons.size(), first + size);
        double spacing = spacing(buttons);
        var rows = new ArrayList<Row>();
        for (int start = first; start < end; start += columns) {
            rows.add(new Row(buttons.subList(start, Math.min(end, start + columns)), spacing));
        }
        List<Button> navigation = navigation(viewer, page, history);
        rows.add(new Row(navigation, spacing(navigation)));
        return rows;
    }

    /**
     * How far apart the middles of {@code buttons} stand in a row, so that their labels do not touch.
     */
    private double spacing(List<Button> buttons) {
        double widest = 0;
        for (Button button : buttons) {
            widest = Math.max(widest, setup.renderer().labelWidth(button.label()));
        }
        return Math.max(setup.look().spacing(), widest + setup.look().labelSpacing());
    }

    /**
     * How many buttons of {@code menu} go in a row: as many as the settings allow and the width of a row
     * holds, and at least one.
     */
    private int columns(Menu menu) {
        int fitting = (int) (setup.look().maxWidth() / spacing(menu.buttons()));
        return Math.clamp(fitting, 1, setup.settings().columns());
    }

    private List<Button> navigation(Player viewer, Page page, List<Page> history) {
        var buttons = new ArrayList<Button>();
        if (!history.isEmpty()) {
            List<Page> before = history.subList(0, history.size() - 1);
            buttons.add(button(MenuIcon.BACK, Message.MENU_BACK, () -> show(viewer, history.getLast(), before)));
        }
        if (page.index() > 0) {
            buttons.add(button(MenuIcon.PREVIOUS, Message.MENU_PREVIOUS, () -> show(viewer, page.turn(-1), history)));
        }
        buttons.add(button(MenuIcon.CLOSE, Message.MENU_CLOSE, () -> close(viewer.id())));
        if (page.index() < pages(page.menu()) - 1) {
            buttons.add(button(MenuIcon.NEXT, Message.MENU_NEXT, () -> show(viewer, page.turn(1), history)));
        }
        return buttons;
    }

    private Button button(MenuIcon icon, Message label, Runnable action) {
        return new Button(setup.settings().icon(icon), setup.messages().format(label, Map.of()), action);
    }

    private int pages(Menu menu) {
        int size = columns(menu) * setup.settings().rows();
        return Math.max(1, (menu.buttons().size() + size - 1) / size);
    }

    private void click(Player viewer) {
        Open shown = open.get(viewer.id());
        if (shown != null) {
            shown.menu().pointedAction().ifPresent(action -> press(shown, action));
        }
    }

    /**
     * Closes the menu and runs {@code action}. A menu that the action opens for the same viewer can go back
     * to this one.
     */
    private void press(Open shown, Runnable action) {
        Player viewer = shown.menu().viewer();
        close(viewer.id());
        viewer.playSound(setup.sounds().get(SoundCue.BUTTON_PRESSED));
        pressing.put(viewer.id(), shown.trail());
        action.run();
        pressing.remove(viewer.id());
    }

    private void tick() {
        for (Open shown : List.copyOf(open.values())) {
            if (shown.menu().isLeftBehind(setup.settings().closeDistance())) {
                close(shown.menu().viewer().id());
            } else {
                shown.menu().tick();
            }
        }
    }

    private void close(UUID viewer) {
        Open shown = open.remove(viewer);
        if (shown != null) {
            shown.menu().remove();
        }
    }

    /**
     * A menu being shown, and the pages its viewer went through to reach it, the page shown last.
     */
    private record Open(ShownMenu menu, List<Page> trail) {
    }

    private record Page(Menu menu, int index) {

        Page turn(int pages) {
            return new Page(menu, index + pages);
        }
    }
}
