package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.api.platform.ChatPart;
import dev.cingano.dejarun.api.platform.CommandSender;
import java.util.List;

final class BukkitSender implements CommandSender {

    private final org.bukkit.command.CommandSender sender;

    BukkitSender(org.bukkit.command.CommandSender sender) {
        this.sender = sender;
    }

    @Override
    public void send(String text) {
        sender.sendMessage(text);
    }

    @Override
    public void send(List<ChatPart> parts) {
        sender.sendMessage(ChatButtons.text(parts));
    }

    @Override
    public boolean hasPermission(String permission) {
        return sender.hasPermission(permission);
    }
}
