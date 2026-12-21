package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.Game;
import dev.cingano.dejarun.api.platform.CommandSender;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

public final class BukkitCommand implements TabExecutor {

    private final Game game;

    public BukkitCommand(Game game) {
        this.game = game;
    }

    @Override
    public boolean onCommand(org.bukkit.command.CommandSender sender, Command command, String label, String[] args) {
        game.command(wrap(sender), List.of(args));
        return true;
    }

    @Override
    public List<String> onTabComplete(
            org.bukkit.command.CommandSender sender,
            Command command,
            String label,
            String[] args) {
        return game.complete(wrap(sender), List.of(args));
    }

    private static CommandSender wrap(org.bukkit.command.CommandSender sender) {
        if (sender instanceof Player player) {
            return new BukkitPlayer(player);
        }
        return new BukkitSender(sender);
    }
}
