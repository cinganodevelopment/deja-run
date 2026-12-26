package dev.cingano.dejarun.arena;

import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Menu;
import dev.cingano.dejarun.api.menu.Menus;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.GameConfig.MenuSettings;
import dev.cingano.dejarun.config.MenuIcon;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.message.Messages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The menus of the arenas: every arena with its state, what can be done with one of them, and the
 * confirmation before deleting one. They call the arenas by the name players see, and their buttons run the
 * subcommands of {@code /dejarun arena}.
 */
public final class ArenaMenus {

    private final Commands commands;
    private final Menus menus;
    private final Messages messages;
    private final ArenaRegistry arenas;
    private final MenuSettings settings;

    public ArenaMenus(Commands commands, Menus menus, Messages messages, ArenaRegistry arenas, MenuSettings settings) {
        this.commands = commands;
        this.menus = menus;
        this.messages = messages;
        this.arenas = arenas;
        this.settings = settings;
    }

    /**
     * Shows every arena under {@code title}: pressing one runs {@code /dejarun arena <subcommand> <arena>}.
     * Without arenas it says so in the chat.
     */
    public void pick(Player admin, Message title, String subcommand) {
        if (arenas.all().isEmpty()) {
            messages.send(admin, Message.ARENA_LIST_EMPTY);
            return;
        }
        List<Button> buttons = arenaButtons(arena -> run(admin, subcommand, arena));
        menus.open(admin, new Menu(messages.format(title, Map.of()), buttons));
    }

    /**
     * Every arena, each leading to what can be done with it, and a button to prepare a new one.
     */
    void overview(Player admin) {
        var buttons = new ArrayList<>(arenaButtons(arena -> () -> actions(admin, arena)));
        buttons.add(button(MenuIcon.NEW_ARENA, Message.MENU_ARENA_NEW, Map.of(), run(admin, "create")));
        menus.open(admin, new Menu(messages.format(Message.MENU_ARENAS_TITLE, Map.of()), buttons));
    }

    void confirmDeletion(Player admin, String arena) {
        Map<String, String> values = shown(arena);
        Runnable confirmed = run(admin, "delete", arena, ArenaCommands.CONFIRM);
        var delete = button(MenuIcon.DELETE, Message.MENU_ARENA_DELETE_CONFIRM, values, confirmed);
        menus.open(admin, new Menu(messages.format(Message.MENU_ARENA_DELETE_TITLE, values), List.of(delete)));
    }

    private void actions(Player admin, String arena) {
        Map<String, String> values = shown(arena);
        List<Button> buttons = List.of(
                button(MenuIcon.EDIT, Message.MENU_ARENA_EDIT, values, run(admin, "edit", arena)),
                button(MenuIcon.VISIT, Message.MENU_ARENA_VISIT, values, run(admin, "tp", arena)),
                button(MenuIcon.RENAME, Message.MENU_ARENA_RENAME, values, run(admin, "rename", arena)),
                button(MenuIcon.DELETE, Message.MENU_ARENA_DELETE, values, () -> confirmDeletion(admin, arena)));
        menus.open(admin, new Menu(messages.format(Message.MENU_ARENA_ACTIONS_TITLE, values), buttons));
    }

    /**
     * A button for every arena, in alphabetical order, that does what {@code pressed} gives for its name.
     */
    private List<Button> arenaButtons(Function<String, Runnable> pressed) {
        var buttons = new ArrayList<Button>();
        for (Map.Entry<String, ArenaConfig> arena : arenas.all().entrySet()) {
            String name = arena.getKey();
            boolean complete = arena.getValue().isComplete();
            MenuIcon icon = complete ? MenuIcon.ARENA : MenuIcon.INCOMPLETE_ARENA;
            buttons.add(button(icon, label(name, complete), shown(name), pressed.apply(name)));
        }
        return buttons;
    }

    private Map<String, String> shown(String arena) {
        return Map.of("arena", arenas.displayName(arena));
    }

    private Message label(String arena, boolean complete) {
        if (arenas.isBusy(arena)) {
            return Message.MENU_ARENA_BUSY;
        }
        return complete ? Message.MENU_ARENA : Message.MENU_ARENA_INCOMPLETE;
    }

    private Button button(MenuIcon icon, Message label, Map<String, String> values, Runnable action) {
        return new Button(settings.icon(icon), messages.format(label, values), action);
    }

    private Runnable run(Player admin, String... words) {
        var args = new ArrayList<String>(List.of("arena"));
        args.addAll(List.of(words));
        return () -> commands.dispatch(admin, args);
    }
}
