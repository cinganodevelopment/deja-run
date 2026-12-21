package dev.cingano.dejarun.stats;

import static dev.cingano.dejarun.command.Completion.firstArgument;

import dev.cingano.dejarun.Feature;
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
import dev.cingano.dejarun.config.StatsConfig.PlayerStats;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.message.Messages;
import dev.cingano.dejarun.stats.Ledger.Line;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps the results of every match and shows them: a player's own, or the leaderboard. Players see them in a
 * menu, with the heads of the players, and the console in the chat. In the leaderboard a head opens the
 * results of its player.
 */
public final class Statistics implements Feature {

    private final Events events;
    private final Commands commands;
    private final Messages messages;
    private final Ledger ledger;
    private final int leaderboardSize;
    private final Menus menus;
    private final MenuSettings settings;

    public Statistics(
            Events events,
            Commands commands,
            Messages messages,
            Ledger ledger,
            int leaderboardSize,
            Menus menus,
            MenuSettings settings) {
        this.events = events;
        this.commands = commands;
        this.messages = messages;
        this.ledger = ledger;
        this.leaderboardSize = leaderboardSize;
        this.menus = menus;
        this.settings = settings;
    }

    @Override
    public void start() {
        events.subscribe(MatchEnded.class, ledger::record);
        commands.register("statistiche", Permission.PLAY, this::show, firstArgument(ledger::names));
        commands.register("classifica", Permission.PLAY, (sender, args) -> leaderboard(sender));
    }

    @Override
    public void stop() {
    }

    private void show(CommandSender sender, List<String> args) {
        if (args.size() == 1) {
            reply(sender, args.getFirst(), ledger.find(args.getFirst()));
        } else if (args.isEmpty() && sender instanceof Player player) {
            reply(sender, player.name(), ledger.find(player.id()));
        } else {
            messages.send(sender, Message.STATS_USAGE);
        }
    }

    private void reply(CommandSender sender, String name, Optional<Line> line) {
        if (line.isEmpty()) {
            messages.send(sender, Message.STATS_NONE, Map.of("player", name));
        } else if (sender instanceof Player player) {
            menus.open(player, card(line.get()));
        } else {
            messages.send(sender, Message.STATS_PLAYER, values(line.get().stats()));
        }
    }

    private void leaderboard(CommandSender sender) {
        List<Line> top = ledger.top(leaderboardSize);
        if (top.isEmpty()) {
            messages.send(sender, Message.LEADERBOARD_EMPTY);
        } else if (sender instanceof Player player) {
            menus.open(player, podium(player, top));
        } else {
            messages.send(sender, Message.LEADERBOARD_HEADER);
            for (var rank = 1; rank <= top.size(); rank++) {
                messages.send(sender, Message.LEADERBOARD_LINE, ranked(top.get(rank - 1), rank));
            }
        }
    }

    /**
     * The results of one player: their head, then a figure for matches played, matches won and points.
     */
    private Menu card(Line line) {
        Map<String, Object> values = values(line.stats());
        return new Menu(messages.format(Message.MENU_STATS_TITLE, values), List.of(
                figure(new Icon.Head(line.id()), Message.MENU_STATS_PLAYER, values),
                figure(settings.icon(MenuIcon.PLAYED), Message.MENU_STATS_PLAYED, values),
                figure(settings.icon(MenuIcon.WON), Message.MENU_STATS_WON, values),
                figure(settings.icon(MenuIcon.POINTS), Message.MENU_STATS_POINTS, values)));
    }

    private Button figure(Icon icon, Message label, Map<String, Object> values) {
        return new Button(icon, messages.format(label, values), Optional.empty());
    }

    private Menu podium(Player viewer, List<Line> top) {
        var buttons = new ArrayList<Button>();
        for (var rank = 1; rank <= top.size(); rank++) {
            Line line = top.get(rank - 1);
            buttons.add(new Button(
                    new Icon.Head(line.id()),
                    messages.format(Message.MENU_LEADERBOARD_ENTRY, ranked(line, rank)),
                    () -> menus.open(viewer, card(line))));
        }
        return new Menu(messages.format(Message.MENU_LEADERBOARD_TITLE, Map.of()), buttons);
    }

    private static Map<String, Object> ranked(Line line, int rank) {
        var values = new HashMap<>(values(line.stats()));
        values.put("rank", rank);
        return values;
    }

    private static Map<String, Object> values(PlayerStats player) {
        return Map.of(
                "player", player.name(),
                "played", player.played(),
                "won", player.won(),
                "points", player.points());
    }
}
