package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.api.platform.ChatPart;
import dev.cingano.dejarun.api.platform.CommandSender;
import java.util.ArrayList;
import java.util.List;

/**
 * The console of the server, which has every permission and only reads text.
 */
public final class FakeConsole implements CommandSender {

    public final List<String> received = new ArrayList<>();

    @Override
    public void send(String text) {
        received.add(text);
    }

    @Override
    public void send(List<ChatPart> parts) {
        var text = new StringBuilder();
        for (ChatPart part : parts) {
            text.append(part.text());
        }
        received.add(text.toString());
    }

    @Override
    public boolean hasPermission(String permission) {
        return true;
    }
}
