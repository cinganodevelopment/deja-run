package dev.cingano.dejarun.stats;

import static dev.cingano.dejarun.command.Completion.firstArgument;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.Players;
import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.menu.Menu;
import dev.cingano.dejarun.api.menu.Menus;
import dev.cingano.dejarun.api.platform.CommandSender;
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
 * Shows the results of the matches: those of an online player, or the leaderboard. Players see them in a menu,
 * with the heads of the players, and the console in the chat. In the leaderboard the head of an online player
 * opens their results.
 */
public final class Statistics implements Feature {

    private final Commands commands;
    private final Messages messages;
    private final Ledger ledger;
    private final Players players;
    private final int leaderboardSize;
    private final Menus menus;
    private final MenuSettings settings;

    public Statistics(
            Commands commands,
            Messages messages,
            Ledger ledger,
            Players players,
            int leaderboardSize,
            Menus menus,
            MenuSettings settings) {
        this.commands = commands;
        this.messages = messages;
        this.ledger = ledger;
        this.players = players;
        this.leaderboardSize = leaderboardSize;
        this.menus = menus;
        this.settings = settings;
    }

    @Override
    public void start() {
        commands.register("stats", Permission.PLAY, this::show, firstArgument(players::playerNames));
        commands.register("top", Permission.PLAY, (sender, args) -> leaderboard(sender));
    }

    @Override
    public void stop() {
    }

    private void show(CommandSender sender, List<String> args) {
        if (args.size() == 1) {
            players.player(args.getFirst()).ifPresentOrElse(
                    player -> reply(sender, player),
                    () -> messages.send(sender, Message.STATS_OFFLINE, Map.of("player", args.getFirst())));
        } else if (args.isEmpty() && sender instanceof Player player) {
            reply(sender, player);
        } else {
            messages.send(sender, Message.STATS_USAGE);
        }
    }

    private void reply(CommandSender sender, Player player) {
        Optional<Results> results = ledger.find(player.id());
        if (results.isEmpty()) {
            messages.send(sender, Message.STATS_NONE, Map.of("player", player.name()));
        } else if (sender instanceof Player viewer) {
            menus.open(viewer, card(player.id(), player.name(), results.get()));
        } else {
            messages.send(sender, Message.STATS_PLAYER, values(player.name(), results.get()));
        }
    }

    private void leaderboard(CommandSender sender) {
        List<Standing> top = ledger.top(leaderboardSize);
        if (top.isEmpty()) {
            messages.send(sender, Message.LEADERBOARD_EMPTY);
        } else if (sender instanceof Player player) {
            menus.open(player, podium(player, top));
        } else {
            messages.send(sender, Message.LEADERBOARD_HEADER);
            for (var rank = 1; rank <= top.size(); rank++) {
                messages.send(sender, Message.LEADERBOARD_LINE, values(top.get(rank - 1), rank));
            }
        }
    }

    /**
     * The results of one player: their head, then a figure for matches played, matches won and points.
     */
    private Menu card(UUID id, String name, Results results) {
        Map<String, Object> values = values(name, results);
        return new Menu(messages.format(Message.MENU_STATS_TITLE, values), List.of(
                figure(new Icon.Head(id), Message.MENU_STATS_PLAYER, values),
                figure(settings.icon(MenuIcon.PLAYED), Message.MENU_STATS_PLAYED, values),
                figure(settings.icon(MenuIcon.WON), Message.MENU_STATS_WON, values),
                figure(settings.icon(MenuIcon.POINTS), Message.MENU_STATS_POINTS, values)));
    }

    private Button figure(Icon icon, Message label, Map<String, Object> values) {
        return new Button(icon, messages.format(label, values), Optional.empty());
    }

    private Menu podium(Player viewer, List<Standing> top) {
        var buttons = new ArrayList<Button>();
        for (var rank = 1; rank <= top.size(); rank++) {
            Standing standing = top.get(rank - 1);
            Optional<Runnable> openCard = ledger.find(standing.player())
                    .map(results -> () -> menus.open(viewer, card(standing.player(), standing.name(), results)));
            buttons.add(new Button(
                    new Icon.Head(standing.player()),
                    messages.format(Message.MENU_LEADERBOARD_ENTRY, values(standing, rank)),
                    openCard));
        }
        return new Menu(messages.format(Message.MENU_LEADERBOARD_TITLE, Map.of()), buttons);
    }

    private static Map<String, Object> values(Standing standing, int rank) {
        return Map.of("rank", rank, "player", standing.name(), "won", standing.won());
    }

    private static Map<String, Object> values(String name, Results results) {
        return Map.of("player", name, "played", results.played(), "won", results.won(), "points", results.points());
    }
}
