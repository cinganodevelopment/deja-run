package dev.cingano.dejarun.arena;

import static dev.cingano.dejarun.command.Completion.firstArgument;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.platform.CommandSender;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.command.Permission;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.message.Messages;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * The commands that look after the arenas already prepared: list them, go to one, change the name players see,
 * delete one. Players see the arenas in a menu, the console in the chat, and a player who leaves out the name of
 * the arena picks it in a menu.
 */
public final class ArenaCommands implements Feature {

    static final String CONFIRM = "confirm";

    private final Commands commands;
    private final Messages messages;
    private final ArenaRegistry arenas;
    private final Function<String, Optional<World>> worlds;
    private final ArenaMenus menus;

    /**
     * {@code worlds} finds a loaded world by its name.
     */
    public ArenaCommands(
            Commands commands,
            Messages messages,
            ArenaRegistry arenas,
            Function<String, Optional<World>> worlds,
            ArenaMenus menus) {
        this.commands = commands;
        this.messages = messages;
        this.arenas = arenas;
        this.worlds = worlds;
        this.menus = menus;
    }

    @Override
    public void start() {
        commands.register("arena", Permission.ADMIN, (sender, args) -> overview(sender));
        commands.register("arena list", Permission.ADMIN, (sender, args) -> list(sender));
        commands.register("arena delete", Permission.ADMIN, this::delete, firstArgument(arenas::names));
        commands.register("arena rename", Permission.ADMIN, this::rename, firstArgument(arenas::names));
        commands.registerForPlayers("arena tp", Permission.ADMIN, this::visit, firstArgument(arenas::names));
    }

    @Override
    public void stop() {
    }

    private void overview(CommandSender sender) {
        list(sender);
        if (!(sender instanceof Player)) {
            messages.send(sender, Message.ARENA_USAGE);
        }
    }

    private void list(CommandSender sender) {
        if (sender instanceof Player admin) {
            menus.overview(admin);
            return;
        }
        messages.send(sender, Message.ARENA_LIST_HEADER);
        if (arenas.all().isEmpty()) {
            messages.send(sender, Message.ARENA_LIST_EMPTY);
        }
        for (Map.Entry<String, ArenaConfig> arena : arenas.all().entrySet()) {
            String state = arena.getValue().isComplete() ? "" : messages.format(Message.ARENA_INCOMPLETE, Map.of());
            messages.send(sender, Message.ARENA_LIST_ENTRY, Map.of("arena", arena.getKey(), "state", state));
        }
    }

    /**
     * Asks to confirm first, with a button that runs the command again followed by the confirmation word: in a
     * menu for a player, in the chat for the console.
     */
    private void delete(CommandSender sender, List<String> args) {
        boolean confirmed = args.size() == 2 && args.get(1).equalsIgnoreCase(CONFIRM);
        if (args.isEmpty() && sender instanceof Player admin) {
            menus.pick(admin, Message.MENU_ARENA_PICK_DELETE, "delete");
            return;
        }
        if (args.size() != 1 && !confirmed) {
            messages.send(sender, Message.ARENA_USAGE);
            return;
        }
        String name = args.getFirst().toLowerCase(Locale.ROOT);
        if (arenas.find(name).isEmpty()) {
            messages.send(sender, Message.ARENA_UNKNOWN, Map.of("arena", name));
        } else if (arenas.isBusy(name)) {
            messages.send(sender, Message.ARENA_BUSY, Map.of("arena", name));
        } else if (!confirmed && sender instanceof Player admin) {
            menus.confirmDeletion(admin, name);
        } else if (!confirmed) {
            messages.send(sender, Message.ARENA_DELETE_CONFIRM, Map.of("arena", name));
        } else {
            arenas.delete(name);
            messages.send(sender, Message.ARENA_DELETED, Map.of("arena", name));
        }
    }

    /**
     * Without the new name it tells the one players see now, with a button to write another.
     */
    private void rename(CommandSender sender, List<String> args) {
        if (args.isEmpty() && sender instanceof Player admin) {
            menus.pick(admin, Message.MENU_ARENA_PICK_RENAME, "rename");
            return;
        }
        if (args.isEmpty()) {
            messages.send(sender, Message.ARENA_USAGE);
            return;
        }
        String name = args.getFirst().toLowerCase(Locale.ROOT);
        Optional<ArenaConfig> arena = arenas.find(name);
        if (arena.isEmpty()) {
            messages.send(sender, Message.ARENA_UNKNOWN, Map.of("arena", name));
        } else if (args.size() == 1) {
            messages.send(sender, Message.ARENA_DISPLAY_NAME, displayName(name));
        } else if (arenas.isBusy(name)) {
            messages.send(sender, Message.ARENA_BUSY, Map.of("arena", name));
        } else {
            arenas.save(name, arena.get().withDisplayName(String.join(" ", args.subList(1, args.size()))));
            messages.send(sender, Message.ARENA_RENAMED, displayName(name));
        }
    }

    private Map<String, String> displayName(String arena) {
        return Map.of("arena", arena, "display-name", arenas.displayName(arena));
    }

    private void visit(Player player, List<String> args) {
        if (args.isEmpty()) {
            menus.pick(player, Message.MENU_ARENA_PICK_VISIT, "tp");
            return;
        }
        if (args.size() != 1) {
            messages.send(player, Message.ARENA_USAGE);
            return;
        }
        String name = args.getFirst().toLowerCase(Locale.ROOT);
        Optional<ArenaConfig> arena = arenas.find(name);
        if (arena.isEmpty()) {
            messages.send(player, Message.ARENA_UNKNOWN, Map.of("arena", name));
            return;
        }
        Optional<World> world = worlds.apply(arena.get().world());
        if (world.isEmpty()) {
            messages.send(player, Message.ARENA_WORLD_MISSING, Map.of("arena", name, "world", arena.get().world()));
            return;
        }
        Position base = arena.get().first().or(() -> arena.get().second()).orElseThrow();
        player.teleport(world.get(), base);
        messages.send(player, Message.ARENA_VISITED, Map.of("arena", name));
    }
}
