package dev.cingano.dejarun.command;

import dev.cingano.dejarun.api.platform.CommandSender;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.message.Messages;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * The subcommands of {@code /dejarun}. Each feature registers its own, with the permission needed to run it
 * and, when it takes arguments, the words that can complete them. {@code /dejarun aiuto} shows the help, with
 * the parts of the permissions the sender has, and so does {@code /dejarun} alone, unless a feature takes it
 * over for players.
 */
public final class Commands {

    private static final Completion NO_WORDS = (sender, index) -> List.of();

    private final Messages messages;
    private final Map<String, Entry> entries = new HashMap<>();
    private PlayerSubcommand main = (player, args) -> help(player);

    public Commands(Messages messages) {
        this.messages = messages;
        register("aiuto", Permission.PLAY, (sender, args) -> help(sender));
    }

    /**
     * Registers a subcommand by its name, which can have more than one word, such as {@code arena lista}.
     */
    public void register(String path, Permission permission, Subcommand action) {
        register(path, permission, action, NO_WORDS);
    }

    public void register(String path, Permission permission, Subcommand action, Completion completion) {
        entries.put(path, new Entry(List.of(path.split(" ")), permission, action, completion));
    }

    public void registerForPlayers(String path, Permission permission, PlayerSubcommand action) {
        registerForPlayers(path, permission, action, NO_WORDS);
    }

    public void registerForPlayers(
            String path,
            Permission permission,
            PlayerSubcommand action,
            Completion completion) {
        register(path, permission, (sender, args) -> runAsPlayer(sender, args, action), completion);
    }

    /**
     * Sets what {@code /dejarun} alone does for a player. The console gets the help.
     */
    public void registerMain(PlayerSubcommand action) {
        main = action;
    }

    /**
     * Whether {@code sender} is allowed to run the subcommand named {@code path}, which has to exist.
     */
    public boolean allows(CommandSender sender, String path) {
        return sender.hasPermission(entries.get(path).permission().node());
    }

    /**
     * Runs the subcommand with the longest name that the arguments start with, passing it the words after
     * its name. Without arguments it runs what {@code /dejarun} alone does.
     */
    public void dispatch(CommandSender sender, List<String> args) {
        if (args.isEmpty()) {
            if (sender instanceof Player player) {
                main.run(player, args);
            } else {
                help(sender);
            }
            return;
        }
        for (var words = args.size(); words > 0; words--) {
            Entry entry = entries.get(String.join(" ", args.subList(0, words)).toLowerCase(Locale.ROOT));
            if (entry != null) {
                run(sender, entry, args.subList(words, args.size()));
                return;
            }
        }
        messages.send(sender, Message.UNKNOWN_COMMAND, Map.of("command", args.getFirst()));
    }

    /**
     * The words that can take the place of the last of {@code args}, the words typed so far, the last one
     * empty or half typed: the next word of the names of the subcommands, or an argument of the subcommand
     * already named. Only the subcommands the sender is allowed to run count.
     */
    public List<String> complete(CommandSender sender, List<String> args) {
        int last = args.size() - 1;
        List<String> typed = args.stream().map(word -> word.toLowerCase(Locale.ROOT)).toList();
        var words = new TreeSet<String>();
        for (Entry entry : entries.values()) {
            if (!sender.hasPermission(entry.permission().node())) {
                continue;
            }
            List<String> path = entry.path();
            if (path.size() > last && path.subList(0, last).equals(typed.subList(0, last))) {
                words.add(path.get(last));
            } else if (path.size() <= last && typed.subList(0, path.size()).equals(path)) {
                words.addAll(entry.completion().words(sender, last - path.size()));
            }
        }
        words.removeIf(word -> !word.toLowerCase(Locale.ROOT).startsWith(typed.get(last)));
        return List.copyOf(words);
    }

    private void help(CommandSender sender) {
        messages.send(sender, Message.HELP_HEADER);
        for (Permission permission : Permission.values()) {
            if (sender.hasPermission(permission.node())) {
                messages.send(sender, permission.help());
            }
        }
        messages.send(sender, Message.HELP_FOOTER);
    }

    private void run(CommandSender sender, Entry entry, List<String> args) {
        if (sender.hasPermission(entry.permission().node())) {
            entry.action().run(sender, List.copyOf(args));
        } else {
            messages.send(sender, Message.NO_PERMISSION);
        }
    }

    private void runAsPlayer(CommandSender sender, List<String> args, PlayerSubcommand action) {
        if (sender instanceof Player player) {
            action.run(player, args);
        } else {
            messages.send(sender, Message.PLAYERS_ONLY);
        }
    }

    private record Entry(List<String> path, Permission permission, Subcommand action, Completion completion) {
    }
}
