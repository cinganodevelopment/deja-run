package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.ChatInput;
import dev.cingano.dejarun.api.platform.Player;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class FakeChatInput implements ChatInput {

    public final Set<UUID> captured = new HashSet<>();

    @Override
    public void capture(Player player) {
        captured.add(player.id());
    }

    @Override
    public void release(Player player) {
        captured.remove(player.id());
    }
}
