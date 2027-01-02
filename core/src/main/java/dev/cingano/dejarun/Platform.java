package dev.cingano.dejarun;

import dev.cingano.dejarun.api.flag.FlagRenderer;
import dev.cingano.dejarun.api.ghost.GhostRenderer;
import dev.cingano.dejarun.api.menu.MenuRenderer;
import dev.cingano.dejarun.api.platform.CommandSender;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.api.sidebar.SidebarRenderer;
import dev.cingano.dejarun.config.EffectsConfig.MenuLook;
import dev.cingano.dejarun.config.GameConfig.InstanceSettings;
import dev.cingano.dejarun.config.GameConfig.LedgerSettings;
import dev.cingano.dejarun.config.GhostsConfig;
import dev.cingano.dejarun.instance.Instance;
import dev.cingano.dejarun.stats.Ledger;
import java.util.Map;
import java.util.Optional;

/**
 * What the game needs from the server it runs on.
 */
public interface Platform extends Players {

    /**
     * The values of a configuration file of the plugin folder by their dotted path, such as
     * {@code ghost-trail.enabled}. Keys missing from the file come from the copy in the jar.
     */
    Map<String, Object> loadConfig(String file);

    DataFiles dataFiles();

    /**
     * The console of the server, where administrators read what happens.
     */
    CommandSender console();

    /**
     * The lines players write in the chat when the game asks them for something.
     */
    ChatInput chatInput();

    /**
     * Whether {@code type} names a particle of this server that needs no extra data.
     */
    boolean isSimpleParticle(String type);

    /**
     * Whether {@code key} names a sound of this server, such as {@code entity.experience_orb.pickup}.
     */
    boolean isSound(String key);

    /**
     * Whether {@code material} names an item of this server, such as {@code CLOCK}.
     */
    boolean isItem(String material);

    /**
     * The loaded world with this name.
     */
    Optional<World> world(String name);

    /**
     * This server as one of the instances of the network, which tells its manager that the results are saved as
     * {@code settings} says.
     */
    Instance instance(InstanceSettings settings);

    /**
     * The results of the players, kept as {@code settings} says.
     */
    Ledger ledger(LedgerSettings settings);

    /**
     * Asks the proxy to move {@code player} to its server called {@code server}. The player leaves a moment
     * later, or stays if the proxy cannot move them.
     */
    void connect(Player player, String server);

    /**
     * Ghosts shown as {@code Mannequin} entities, the look chosen with {@code implementation: mannequin}.
     */
    GhostRenderer mannequins(GhostsConfig config);

    /**
     * Flags shown as banners: floating over their base, and on the head of whoever carries them.
     */
    FlagRenderer banners();

    /**
     * Sidebars on the right of the screen, each one seen by a single player.
     */
    SidebarRenderer sidebars();

    /**
     * Menus made of holograms floating in the world, each piece seen by a single player and looking as
     * {@code look} says.
     */
    MenuRenderer holograms(MenuLook look);
}
