package dev.cingano.dejarun.menu;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.menu.Menu;
import dev.cingano.dejarun.api.menu.Menus;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.command.Permission;
import dev.cingano.dejarun.config.GameConfig.MenuSettings;
import dev.cingano.dejarun.config.MenuIcon;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.message.Messages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The menu that {@code /dejarun} alone opens for a player: a button for each subcommand they can use at that
 * moment, which runs it. From the lobby they can go back to the hub, and leaving a match has to be confirmed
 * first. Admins also find the credits of the plugin.
 */
public final class MainMenu implements Feature {

    /**
     * The credits are written here rather than in {@code messages.yml}, so that a server cannot change or
     * remove them. The head is the one of the Minecraft account VoxiByte.
     */
    private static final UUID AUTHOR = UUID.fromString("e6859a64-74da-4a21-9e81-a372ac5f36c7");
    private static final String AUTHOR_LABEL = "§fCingano Development\n§7aka VoxiByte";

    private final Commands commands;
    private final Menus menus;
    private final Messages messages;
    private final MenuSettings settings;
    private final Matches matches;

    public MainMenu(Commands commands, Menus menus, Messages messages, MenuSettings settings, Matches matches) {
        this.commands = commands;
        this.menus = menus;
        this.messages = messages;
        this.settings = settings;
        this.matches = matches;
    }

    @Override
    public void start() {
        commands.registerMain((player, args) -> open(player));
    }

    @Override
    public void stop() {
    }

    private void open(Player player) {
        menus.open(player, new Menu(messages.format(Message.MENU_MAIN_TITLE, Map.of()), buttons(player)));
    }

    private List<Button> buttons(Player player) {
        var buttons = new ArrayList<Button>();
        boolean playing = matches.isPlaying(player);
        if (playing) {
            buttons.add(button(settings.icon(MenuIcon.ABANDON), Message.MENU_MAIN_ABANDON, () -> confirm(player)));
        } else {
            add(buttons, player, MenuIcon.HUB, Message.MENU_MAIN_HUB, "leave");
        }
        add(buttons, player, MenuIcon.STATS, Message.MENU_MAIN_STATS, "stats");
        add(buttons, player, MenuIcon.LEADERBOARD, Message.MENU_MAIN_LEADERBOARD, "top");
        if (!playing) {
            add(buttons, player, MenuIcon.ARENAS, Message.MENU_MAIN_ARENAS, "arena");
        }
        add(buttons, player, MenuIcon.RELOAD, Message.MENU_MAIN_RELOAD, "reload");
        add(buttons, player, MenuIcon.HELP, Message.MENU_MAIN_HELP, "help");
        if (player.hasPermission(Permission.ADMIN.node())) {
            buttons.add(button(settings.icon(MenuIcon.CREDITS), Message.MENU_MAIN_CREDITS, () -> credits(player)));
        }
        return buttons;
    }

    /**
     * Adds a button that runs the subcommand {@code name}, if {@code player} is allowed to.
     */
    private void add(List<Button> buttons, Player player, MenuIcon icon, Message label, String name) {
        if (commands.allows(player, name)) {
            buttons.add(button(settings.icon(icon), label, () -> run(player, name)));
        }
    }

    private void confirm(Player player) {
        Icon icon = settings.icon(MenuIcon.ABANDON);
        var leave = button(icon, Message.MENU_ABANDON_CONFIRM, () -> run(player, "leave"));
        menus.open(player, new Menu(messages.format(Message.MENU_ABANDON_TITLE, Map.of()), List.of(leave)));
    }

    private void credits(Player player) {
        var author = new Button(new Icon.Head(AUTHOR), AUTHOR_LABEL, Optional.empty());
        menus.open(player, new Menu(messages.format(Message.MENU_CREDITS_TITLE, Map.of()), List.of(author)));
    }

    private Button button(Icon icon, Message label, Runnable action) {
        return new Button(icon, messages.format(label, Map.of()), action);
    }

    private void run(Player player, String subcommand) {
        commands.dispatch(player, List.of(subcommand));
    }
}
