package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.Game;
import dev.cingano.dejarun.event.PlayerJoined;
import dev.cingano.dejarun.event.PlayerLeft;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerListener implements Listener {

    private final Game game;

    public PlayerListener(Game game) {
        this.game = game;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        game.publish(new PlayerJoined(new BukkitPlayer(event.getPlayer())));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        game.publish(new PlayerLeft(new BukkitPlayer(event.getPlayer())));
    }
}
