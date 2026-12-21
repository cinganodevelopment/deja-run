package dev.cingano.dejarun.command;

import dev.cingano.dejarun.api.platform.Player;
import java.util.List;

/**
 * A subcommand of {@code /dejarun} that only a player can run. {@code args} are the words typed after its
 * name.
 */
@FunctionalInterface
public interface PlayerSubcommand {

    void run(Player player, List<String> args);
}
