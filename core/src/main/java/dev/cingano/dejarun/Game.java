package dev.cingano.dejarun;

import static dev.cingano.dejarun.clock.GameClock.TICKS_PER_SECOND;

import dev.cingano.dejarun.api.ghost.GhostRenderer;
import dev.cingano.dejarun.api.menu.Menus;
import dev.cingano.dejarun.api.platform.CommandSender;
import dev.cingano.dejarun.api.sidebar.SidebarRenderer;
import dev.cingano.dejarun.arena.ArenaCommands;
import dev.cingano.dejarun.arena.ArenaMenus;
import dev.cingano.dejarun.arena.ArenaRegistry;
import dev.cingano.dejarun.arena.editor.ArenaEditor;
import dev.cingano.dejarun.arena.editor.EditorSetup;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.command.Permission;
import dev.cingano.dejarun.config.EffectsConfig;
import dev.cingano.dejarun.config.GameConfig;
import dev.cingano.dejarun.config.GhostsConfig;
import dev.cingano.dejarun.config.InvalidConfigException;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.config.MessagesConfig;
import dev.cingano.dejarun.console.MatchLog;
import dev.cingano.dejarun.contact.BoxContact;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.GameEvent;
import dev.cingano.dejarun.flag.RenderedFlagPlacer;
import dev.cingano.dejarun.ghost.PlayerRecorder;
import dev.cingano.dejarun.ghost.RenderedGhostSpawner;
import dev.cingano.dejarun.ghost.trail.TrailRenderer;
import dev.cingano.dejarun.hud.Hud;
import dev.cingano.dejarun.lobby.Lobby;
import dev.cingano.dejarun.lobby.LobbySetup;
import dev.cingano.dejarun.lobby.LobbySpawn;
import dev.cingano.dejarun.match.MatchRegistry;
import dev.cingano.dejarun.match.MatchSetup;
import dev.cingano.dejarun.menu.HologramMenus;
import dev.cingano.dejarun.menu.MainMenu;
import dev.cingano.dejarun.menu.MenuSetup;
import dev.cingano.dejarun.message.Messages;
import dev.cingano.dejarun.music.MatchMusic;
import dev.cingano.dejarun.music.SongRegistry;
import dev.cingano.dejarun.music.WaitingMusic;
import dev.cingano.dejarun.music.song.LaserCircuit;
import dev.cingano.dejarun.music.song.SoftSteps;
import dev.cingano.dejarun.sidebar.MatchSidebars;
import dev.cingano.dejarun.sidebar.WaitingSidebars;
import dev.cingano.dejarun.stats.Ledger;
import dev.cingano.dejarun.stats.ResultSaver;
import dev.cingano.dejarun.stats.Statistics;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * The whole game, built from the configuration files. The platform drives it from outside: it calls
 * {@link #tick()} once per server tick and passes on commands, their completions and server events.
 * {@code /dejarun reload} builds it again from the files.
 */
public final class Game {

    private final Platform platform;
    private final SongRegistry songs;
    private Parts parts;

    private Game(Platform platform) {
        this.platform = platform;
        this.songs = SongRegistry.of(List.of(new LaserCircuit(), new SoftSteps()), platform::isSound);
    }

    public static Game assemble(Platform platform) {
        var game = new Game(platform);
        game.parts = game.build();
        return game;
    }

    public void start() {
        for (Feature feature : parts.features()) {
            feature.start();
        }
    }

    public void stop() {
        for (Feature feature : parts.features().reversed()) {
            feature.stop();
        }
    }

    public void tick() {
        parts.clock().tick();
    }

    public void command(CommandSender sender, List<String> args) {
        parts.commands().dispatch(sender, args);
    }

    /**
     * The words that can complete the last of {@code args}, the words typed after {@code /dejarun}.
     */
    public List<String> complete(CommandSender sender, List<String> args) {
        return parts.commands().complete(sender, args);
    }

    public void publish(GameEvent event) {
        parts.events().publish(event);
    }

    private Parts build() {
        var config = GameConfig.from(platform.loadConfig(GameConfig.FILE), platform::isItem);
        var effects = EffectsConfig.from(
                platform.loadConfig(EffectsConfig.FILE),
                platform::isSimpleParticle,
                platform::isSound,
                songs.ids());
        var messages = new Messages(MessagesConfig.from(platform.loadConfig(MessagesConfig.FILE)));
        return build(config, effects, messages);
    }

    private Parts build(GameConfig config, EffectsConfig effects, Messages messages) {
        var clock = new GameClock();
        var events = new Events();
        var commands = new Commands(messages);
        var menus = new HologramMenus(clock, events, menuSetup(config, effects, messages));
        var arenas = loadArenas(config);
        var arenaMenus = new ArenaMenus(commands, menus, messages, arenas, config.menu());
        var setup = matchSetup(config, effects, events);
        var matches = new MatchRegistry(clock, events, setup);
        var editing = editorSetup(config, effects, messages, setup);
        var editor = new ArenaEditor(clock, events, commands, arenas, matches, editing, arenaMenus);
        var features = new ArrayList<Feature>(List.of(
                menus,
                new ArenaCommands(commands, messages, arenas, platform::world, arenaMenus),
                editor,
                matches));
        features.addAll(views(config, effects, events, messages));
        features.addAll(music(effects, clock, events));
        var lobby = lobbySetup(config);
        features.add(new Lobby(clock, events, commands, messages, arenas, matches, lobby, editor::preparing));
        var ledger = platform.ledger(config.ledger());
        var saver = new ResultSaver(clock, events, ledger);
        features.add(saver);
        features.addAll(forPlayers(config, commands, messages, menus, matches, ledger));
        commands.register("reload", Permission.ADMIN, (sender, args) -> reload(sender, messages));
        return new Parts(clock, events, commands, matches, saver, features);
    }

    private ArenaRegistry loadArenas(GameConfig config) {
        var random = RandomGenerator.getDefault();
        return ArenaRegistry.load(platform.dataFiles(), config.baseRadius(), platform::world, random);
    }

    private MenuSetup menuSetup(GameConfig config, EffectsConfig effects, Messages messages) {
        var renderer = platform.holograms(effects.menu());
        return new MenuSetup(renderer, config.menu(), effects.menu(), effects.sounds(), messages);
    }

    private MatchSetup matchSetup(GameConfig config, EffectsConfig effects, Events events) {
        var spawner = new RenderedGhostSpawner(renderer(effects));
        var flags = new RenderedFlagPlacer(platform.banners());
        var contact = new BoxContact(config.contact());
        return new MatchSetup(config, events, new PlayerRecorder(), spawner, contact, flags);
    }

    private EditorSetup editorSetup(GameConfig config, EffectsConfig effects, Messages messages, MatchSetup match) {
        return new EditorSetup(
                config,
                effects,
                messages,
                match.flags(),
                match.recorder(),
                match.spawner(),
                platform.chatInput());
    }

    private LobbySetup lobbySetup(GameConfig config) {
        var spawn = LobbySpawn.load(platform.dataFiles(), platform::world);
        String hub = config.lobby().hub();
        return new LobbySetup(
                platform,
                platform.instance(config.instance()),
                spawn,
                player -> platform.connect(player, hub),
                config.lobby(),
                config.pointsToWin());
    }

    /**
     * The features that players use on their own, outside a match: the main menu and the statistics.
     */
    private List<Feature> forPlayers(
            GameConfig config,
            Commands commands,
            Messages messages,
            Menus menus,
            MatchRegistry matches,
            Ledger ledger) {
        return List.of(
                new MainMenu(commands, menus, messages, config.menu(), matches),
                new Statistics(
                        commands,
                        messages,
                        ledger,
                        platform,
                        config.leaderboardSize(),
                        menus,
                        config.menu()));
    }

    /**
     * The features that show what happens: messages and sounds, the sidebars, and the log in the console.
     */
    private List<Feature> views(GameConfig config, EffectsConfig effects, Events events, Messages messages) {
        var views = new ArrayList<Feature>();
        views.add(new Hud(events, messages, effects.sounds()));
        if (config.sidebar()) {
            int roundSeconds = config.round().maxTicks() / TICKS_PER_SECOND;
            SidebarRenderer renderer = platform.sidebars();
            views.add(new WaitingSidebars(events, messages, renderer, config.pointsToWin()));
            views.add(new MatchSidebars(events, messages, renderer, roundSeconds));
        }
        if (config.matchLog()) {
            views.add(new MatchLog(events, messages, platform.console()));
        }
        return views;
    }

    private List<Feature> music(EffectsConfig effects, GameClock clock, Events events) {
        var music = new ArrayList<Feature>();
        var lobby = effects.lobbyMusic();
        if (lobby.enabled()) {
            music.add(new WaitingMusic(clock, events, songs.song(lobby.song()), lobby.volume()));
        }
        var match = effects.matchMusic();
        if (match.enabled()) {
            music.add(new MatchMusic(clock, events, songs.song(match.song()), match.volume()));
        }
        return music;
    }

    private GhostRenderer renderer(EffectsConfig effects) {
        var ghosts = GhostsConfig.from(platform.loadConfig(GhostsConfig.FILE));
        GhostRenderer renderer = switch (ghosts.implementation()) {
            case MANNEQUIN -> platform.mannequins(ghosts);
        };
        if (effects.ghostTrail().enabled()) {
            return new TrailRenderer(renderer, effects.ghostTrail());
        }
        return renderer;
    }

    /**
     * Builds the game again from the files. Only between matches and with their results saved, so that a match
     * never changes its rules halfway, and a broken file leaves the game as it was.
     */
    private void reload(CommandSender sender, Messages messages) {
        if (!parts.matches().isEmpty() || parts.saver().isSaving()) {
            messages.send(sender, Message.RELOAD_BUSY);
            return;
        }
        Parts fresh;
        try {
            fresh = build();
        } catch (InvalidConfigException e) {
            messages.send(sender, Message.RELOAD_FAILED, Map.of("error", e.getMessage()));
            return;
        }
        stop();
        parts = fresh;
        start();
        messages.send(sender, Message.RELOADED);
    }

    private record Parts(
            GameClock clock,
            Events events,
            Commands commands,
            MatchRegistry matches,
            ResultSaver saver,
            List<Feature> features) {
    }
}
