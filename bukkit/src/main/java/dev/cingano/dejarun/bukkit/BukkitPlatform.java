package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.ChatInput;
import dev.cingano.dejarun.DataFiles;
import dev.cingano.dejarun.Platform;
import dev.cingano.dejarun.api.flag.FlagRenderer;
import dev.cingano.dejarun.api.ghost.GhostRenderer;
import dev.cingano.dejarun.api.menu.MenuRenderer;
import dev.cingano.dejarun.api.platform.CommandSender;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.api.sidebar.SidebarRenderer;
import dev.cingano.dejarun.bukkit.banner.BannerRenderer;
import dev.cingano.dejarun.bukkit.display.DisplayRenderer;
import dev.cingano.dejarun.bukkit.instance.EblInstance;
import dev.cingano.dejarun.bukkit.instance.ResultExport;
import dev.cingano.dejarun.bukkit.mannequin.MannequinRenderer;
import dev.cingano.dejarun.bukkit.scoreboard.ScoreboardRenderer;
import dev.cingano.dejarun.bukkit.scoreboard.Scoreboards;
import dev.cingano.dejarun.bukkit.stats.EblLedger;
import dev.cingano.dejarun.config.EffectsConfig.MenuLook;
import dev.cingano.dejarun.config.GameConfig.InstanceSettings;
import dev.cingano.dejarun.config.GameConfig.LedgerSettings;
import dev.cingano.dejarun.config.GhostsConfig;
import dev.cingano.dejarun.instance.Instance;
import dev.cingano.dejarun.stats.Ledger;
import it.eblcraft.stats.api.EBLStatsAPI;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.configuration.Configuration;
import org.bukkit.plugin.java.JavaPlugin;

public final class BukkitPlatform implements Platform {

    private final JavaPlugin plugin;
    private final YamlConfigs configs;
    private final DataFiles dataFiles;
    private final Scoreboards scoreboards;
    private final ChatCapture chat;
    private final EblInstance instance;
    private final ProxyChannel proxy;

    public BukkitPlatform(JavaPlugin plugin, ChatCapture chat, EblInstance instance) {
        this.plugin = plugin;
        this.chat = chat;
        this.instance = instance;
        this.proxy = new ProxyChannel(plugin);
        this.configs = new YamlConfigs(plugin);
        this.dataFiles = new YamlDataFiles(plugin.getDataFolder());
        this.scoreboards = new Scoreboards(plugin.getServer().getScoreboardManager());
    }

    @Override
    public Map<String, Object> loadConfig(String file) {
        return configs.load(file);
    }

    @Override
    public DataFiles dataFiles() {
        return dataFiles;
    }

    @Override
    public CommandSender console() {
        return new BukkitSender(plugin.getServer().getConsoleSender());
    }

    @Override
    public ChatInput chatInput() {
        return chat;
    }

    @Override
    public boolean isSimpleParticle(String type) {
        return simpleParticle(type);
    }

    @Override
    public boolean isSound(String key) {
        NamespacedKey sound = NamespacedKey.fromString(key);
        return sound != null && Registry.SOUNDS.get(sound) != null;
    }

    @Override
    public boolean isItem(String material) {
        Material item = Material.getMaterial(material);
        return item != null && item.isItem();
    }

    @Override
    public List<String> playerNames() {
        return plugin.getServer().getOnlinePlayers().stream().map(org.bukkit.entity.Player::getName).toList();
    }

    @Override
    public Optional<Player> player(String name) {
        return Optional.ofNullable(plugin.getServer().getPlayerExact(name)).map(BukkitPlayer::new);
    }

    @Override
    public Optional<World> world(String name) {
        return Optional.ofNullable(plugin.getServer().getWorld(name)).map(BukkitWorld::new);
    }

    @Override
    public Instance instance(InstanceSettings settings) {
        Configuration instances = plugin.getServer().getPluginManager().getPlugin("EBLInstanceAPI").getConfig();
        if (instances.getBoolean("bridge.enabled")) {
            var export = new ResultExport(
                    URI.create(instances.getString("bridge.url")),
                    instance.id(),
                    settings.token(),
                    later(settings.retryTicks()),
                    plugin.getLogger());
            instance.confirmWith(export::confirm);
        }
        return instance;
    }

    @Override
    public Ledger ledger(LedgerSettings settings) {
        return EblLedger.open(
                EBLStatsAPI::get,
                settings,
                instance::match,
                instance::unsaved,
                later(settings.retryTicks()),
                plugin.getLogger());
    }

    @Override
    public void connect(Player player, String server) {
        proxy.connect(BukkitPlayer.unwrap(player), server);
    }

    @Override
    public GhostRenderer mannequins(GhostsConfig config) {
        return new MannequinRenderer(scoreboards, config);
    }

    @Override
    public FlagRenderer banners() {
        return new BannerRenderer(plugin);
    }

    @Override
    public SidebarRenderer sidebars() {
        return new ScoreboardRenderer(scoreboards);
    }

    @Override
    public MenuRenderer holograms(MenuLook look) {
        return new DisplayRenderer(plugin, look);
    }

    private Executor later(int ticks) {
        return task -> plugin.getServer().getScheduler().runTaskLater(plugin, task, ticks);
    }

    static boolean simpleParticle(String type) {
        for (Particle particle : Particle.values()) {
            if (particle.getDataType() == Void.class && particle.name().equals(type)) {
                return true;
            }
        }
        return false;
    }
}
