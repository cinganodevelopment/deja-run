package dev.cingano.dejarun.menu;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.menu.Menu;
import dev.cingano.dejarun.api.menu.Menus;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.config.GameConfig.MenuSettings;
import dev.cingano.dejarun.config.MenuIcon;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.message.Messages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * The menu that {@code /dejarun} alone opens for a player: a button for each subcommand they can use at that
 * moment, which runs it. Outside a match they can challenge someone, or accept a challenge they received;
 * in a match they can only leave it, after confirming.
 */
public final class MainMenu implements Feature {

    private final Commands commands;
    private final Menus menus;
    private final Messages messages;
    private final MenuSettings settings;
    private final Matches matches;
    private final Function<Player, Optional<Player>> challengers;

    /**
     * {@code challengers} tells who challenged a player, if their challenge is still waiting.
     */
    public MainMenu(
            Commands commands,
            Menus menus,
            Messages messages,
            MenuSettings settings,
            Matches matches,
            Function<Player, Optional<Player>> challengers) {
        this.commands = commands;
        this.menus = menus;
        this.messages = messages;
        this.settings = settings;
        this.matches = matches;
        this.challengers = challengers;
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
            add(buttons, player, MenuIcon.CHALLENGE, Message.MENU_MAIN_CHALLENGE, "sfida");
            challengers.apply(player).ifPresent(challenger -> buttons.add(accept(player, challenger)));
        }
        add(buttons, player, MenuIcon.STATS, Message.MENU_MAIN_STATS, "statistiche");
        add(buttons, player, MenuIcon.LEADERBOARD, Message.MENU_MAIN_LEADERBOARD, "classifica");
        if (!playing) {
            add(buttons, player, MenuIcon.ARENAS, Message.MENU_MAIN_ARENAS, "arena");
        }
        add(buttons, player, MenuIcon.RELOAD, Message.MENU_MAIN_RELOAD, "reload");
        add(buttons, player, MenuIcon.HELP, Message.MENU_MAIN_HELP, "aiuto");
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

    private Button accept(Player player, Player challenger) {
        String label = messages.format(Message.MENU_MAIN_ACCEPT, Map.of("player", challenger.name()));
        return new Button(new Icon.Head(challenger.id()), label, () -> run(player, "accetta"));
    }

    private void confirm(Player player) {
        Icon icon = settings.icon(MenuIcon.ABANDON);
        var leave = button(icon, Message.MENU_ABANDON_CONFIRM, () -> run(player, "abbandona"));
        menus.open(player, new Menu(messages.format(Message.MENU_ABANDON_TITLE, Map.of()), List.of(leave)));
    }

    private Button button(Icon icon, Message label, Runnable action) {
        return new Button(icon, messages.format(label, Map.of()), action);
    }

    private void run(Player player, String subcommand) {
        commands.dispatch(player, List.of(subcommand));
    }
}
