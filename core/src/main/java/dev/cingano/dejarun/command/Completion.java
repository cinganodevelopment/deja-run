package dev.cingano.dejarun.command;

import dev.cingano.dejarun.api.platform.CommandSender;
import java.util.List;
import java.util.function.Supplier;

/**
 * The words that can be typed as the arguments of a subcommand, offered when the sender presses Tab.
 */
@FunctionalInterface
public interface Completion {

    /**
     * The words for the argument at {@code index}, 0 being the first word after the name of the subcommand.
     */
    List<String> words(CommandSender sender, int index);

    /**
     * Offers {@code words} for the first argument, and nothing after it.
     */
    static Completion firstArgument(Supplier<List<String>> words) {
        return (sender, index) -> index == 0 ? words.get() : List.of();
    }
}
