package dev.cingano.dejarun.command;

import dev.cingano.dejarun.api.platform.CommandSender;
import java.util.List;

/**
 * A subcommand of {@code /dejarun}. {@code args} are the words typed after its name.
 */
@FunctionalInterface
public interface Subcommand {

    void run(CommandSender sender, List<String> args);
}
