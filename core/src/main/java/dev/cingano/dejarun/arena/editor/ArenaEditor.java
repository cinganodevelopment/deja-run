package dev.cingano.dejarun.arena.editor;

import static dev.cingano.dejarun.command.Completion.firstArgument;

import dev.cingano.dejarun.Feature;
import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.arena.ArenaMenus;
import dev.cingano.dejarun.arena.ArenaRegistry;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.clock.Subscription;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.command.Permission;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.EditorTool;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.config.SoundCue;
import dev.cingano.dejarun.event.ChatTyped;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.event.ToolUsed;
import dev.cingano.dejarun.message.Messages;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * How an administrator prepares an arena: {@code /dejarun arena create} or {@code edit} hands them tools
 * in place of their inventory, and they walk the corridor placing the bases, try a run and save, with a
 * preview of the arena around them. {@code edit} without a name shows the arenas in a menu, to pick one,
 * and {@code create} without a name asks for it in the chat.
 */
public final class ArenaEditor implements Feature {

    private final GameClock clock;
    private final Events events;
    private final Commands commands;
    private final ArenaRegistry arenas;
    private final Matches matches;
    private final EditorSetup setup;
    private final ArenaMenus menus;
    private final Messages messages;
    private final NamePrompt names;
    private final Map<UUID, EditSession> sessions = new HashMap<>();
    private Subscription ticking;

    public ArenaEditor(
            GameClock clock,
            Events events,
            Commands commands,
            ArenaRegistry arenas,
            Matches matches,
            EditorSetup setup,
            ArenaMenus menus) {
        this.clock = clock;
        this.events = events;
        this.commands = commands;
        this.arenas = arenas;
        this.matches = matches;
        this.setup = setup;
        this.menus = menus;
        this.messages = setup.messages();
        this.names = new NamePrompt(setup.chat(), messages, setup.config().editor().nameTicks());
    }

    @Override
    public void start() {
        commands.registerForPlayers("arena create", Permission.ADMIN, this::create);
        commands.registerForPlayers("arena edit", Permission.ADMIN, this::edit, firstArgument(arenas::names));
        events.subscribe(ToolUsed.class, this::toolUsed);
        events.subscribe(ChatTyped.class, this::named);
        events.subscribe(PlayerLeft.class, event -> leave(event.player()));
        ticking = clock.onTick(this::tick);
    }

    /**
     * Closes every preparation without saving it.
     */
    @Override
    public void stop() {
        ticking.cancel();
        names.clear();
        for (EditSession session : List.copyOf(sessions.values())) {
            cancel(session);
        }
    }

    /**
     * The accounts of who is preparing an arena at the moment.
     */
    public Set<UUID> preparing() {
        return Set.copyOf(sessions.keySet());
    }

    private void create(Player admin, List<String> args) {
        if (args.isEmpty()) {
            names.ask(admin);
            return;
        }
        if (args.size() != 1) {
            messages.send(admin, Message.ARENA_USAGE);
            return;
        }
        String name = args.getFirst().toLowerCase(Locale.ROOT);
        if (!ArenaRegistry.isValidName(name)) {
            messages.send(admin, Message.ARENA_INVALID_NAME, Map.of("arena", name));
        } else if (arenas.find(name).isPresent()) {
            messages.send(admin, Message.ARENA_EXISTS, Map.of("arena", name));
        } else {
            open(admin, name, ArenaConfig.empty(admin.world().name()));
        }
    }

    private void edit(Player admin, List<String> args) {
        if (args.isEmpty()) {
            menus.pick(admin, Message.MENU_ARENA_PICK_EDIT, "edit");
            return;
        }
        if (args.size() != 1) {
            messages.send(admin, Message.ARENA_USAGE);
            return;
        }
        String name = args.getFirst().toLowerCase(Locale.ROOT);
        Optional<ArenaConfig> arena = arenas.find(name);
        if (arena.isEmpty()) {
            messages.send(admin, Message.ARENA_UNKNOWN, Map.of("arena", name));
        } else if (!arena.get().world().equals(admin.world().name())) {
            messages.send(admin, Message.ARENA_OTHER_WORLD, Map.of("arena", name, "world", arena.get().world()));
        } else {
            open(admin, name, arena.get());
        }
    }

    private void open(Player admin, String name, ArenaConfig arena) {
        EditSession open = sessions.get(admin.id());
        if (open != null) {
            messages.send(admin, Message.EDITOR_ALREADY_OPEN, Map.of("arena", open.name()));
        } else if (matches.isPlaying(admin)) {
            messages.send(admin, Message.MATCH_PLAYING);
        } else if (!arenas.claim(name)) {
            messages.send(admin, Message.ARENA_BUSY, Map.of("arena", name));
        } else {
            sessions.put(admin.id(), EditSession.open(admin, name, arena, setup));
        }
    }

    private void named(ChatTyped event) {
        names.answer(event.player(), event.text()).ifPresent(name -> create(event.player(), List.of(name)));
    }

    private void toolUsed(ToolUsed event) {
        EditSession session = sessions.get(event.player().id());
        Optional<EditorTool> tool = EditorTool.byKey(event.tool());
        if (session == null || tool.isEmpty()) {
            return;
        }
        switch (tool.get()) {
            case FIRST_BASE -> session.place(Side.FIRST);
            case SECOND_BASE -> session.place(Side.SECOND);
            case TEST_RUN -> session.toggleTestRun();
            case SAVE -> save(session);
            case CANCEL -> cancel(session);
        }
    }

    private void save(EditSession session) {
        ArenaConfig arena = session.arena();
        Player admin = session.admin();
        if (arena.isEmpty()) {
            messages.send(admin, Message.EDITOR_NOTHING_TO_SAVE);
            return;
        }
        arenas.save(session.name(), arena);
        close(session);
        Message subtitle = arena.isComplete() ? Message.EDITOR_SAVED_READY : Message.EDITOR_SAVED_INCOMPLETE;
        var values = Map.of("arena", session.name(), "base", arena.first().isEmpty() ? 1 : 2);
        messages.title(admin, Message.EDITOR_SAVED_TITLE, subtitle, values);
        admin.playSound(setup.effects().sounds().get(SoundCue.ARENA_SAVED));
    }

    private void cancel(EditSession session) {
        close(session);
        messages.send(session.admin(), Message.EDITOR_CLOSED, Map.of("arena", session.name()));
    }

    private void leave(Player player) {
        names.forget(player);
        EditSession session = sessions.get(player.id());
        if (session != null) {
            close(session);
        }
    }

    private void close(EditSession session) {
        sessions.remove(session.admin().id());
        session.close();
        arenas.release(session.name());
    }

    private void tick() {
        names.tick();
        for (EditSession session : sessions.values()) {
            session.tick();
        }
    }
}
