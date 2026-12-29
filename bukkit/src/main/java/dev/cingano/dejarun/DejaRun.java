package dev.cingano.dejarun;

import dev.cingano.dejarun.bukkit.BuildListener;
import dev.cingano.dejarun.bukkit.BukkitCommand;
import dev.cingano.dejarun.bukkit.BukkitPlatform;
import dev.cingano.dejarun.bukkit.ChatCapture;
import dev.cingano.dejarun.bukkit.ChatListener;
import dev.cingano.dejarun.bukkit.PlayerListener;
import dev.cingano.dejarun.bukkit.ToolListener;
import dev.cingano.dejarun.bukkit.display.ButtonListener;
import dev.cingano.dejarun.bukkit.instance.EblInstance;
import it.eblcraft.instance.api.InstanceApi;
import org.bukkit.plugin.java.JavaPlugin;

public final class DejaRun extends JavaPlugin {

    private Game game;

    @Override
    public void onEnable() {
        var chat = new ChatCapture();
        // Missing when EBLInstanceAPI stopped on a broken configuration.
        InstanceApi instances = getServer().getServicesManager().load(InstanceApi.class);
        if (instances == null) {
            throw new IllegalStateException("EBLInstanceAPI is not running: check its config.yml");
        }
        game = Game.assemble(new BukkitPlatform(this, chat, EblInstance.open(instances, getLogger())));
        game.start();
        getServer().getScheduler().runTaskTimer(this, game::tick, 1, 1);
        var command = new BukkitCommand(game);
        getCommand("dejarun").setExecutor(command);
        getCommand("dejarun").setTabCompleter(command);
        getServer().getPluginManager().registerEvents(new PlayerListener(game), this);
        getServer().getPluginManager().registerEvents(new BuildListener(), this);
        getServer().getPluginManager().registerEvents(new ToolListener(game), this);
        getServer().getPluginManager().registerEvents(new ButtonListener(game), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this, game, chat), this);
    }

    @Override
    public void onDisable() {
        // Still null if onEnable stopped on a broken configuration file.
        if (game != null) {
            game.stop();
        }
    }
}
