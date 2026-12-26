package dev.cingano.dejarun.bukkit;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The messages the proxy listens to on the channel of BungeeCord, which Velocity understands too.
 */
final class ProxyChannel {

    private static final String CHANNEL = "BungeeCord";

    private final Plugin plugin;

    ProxyChannel(Plugin plugin) {
        this.plugin = plugin;
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
    }

    void connect(Player player, String server) {
        player.sendPluginMessage(plugin, CHANNEL, connectMessage(server));
    }

    static byte[] connectMessage(String server) {
        var bytes = new ByteArrayOutputStream();
        try (var message = new DataOutputStream(bytes)) {
            message.writeUTF("Connect");
            message.writeUTF(server);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }
}
