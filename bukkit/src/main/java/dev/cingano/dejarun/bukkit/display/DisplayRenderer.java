package dev.cingano.dejarun.bukkit.display;

import dev.cingano.dejarun.api.menu.ButtonBody;
import dev.cingano.dejarun.api.menu.Hologram;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.menu.MenuRenderer;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.bukkit.BukkitPlayer;
import dev.cingano.dejarun.bukkit.BukkitWorld;
import dev.cingano.dejarun.config.EffectsConfig.MenuLook;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;

/**
 * Menus made of display entities that only their viewer sees, always turned towards them and lit as in full
 * daylight. A title is a text display. A button is an item display above a text display, with an interaction
 * entity over the whole cell to catch the clicks, so that a click on the button does not reach the block
 * behind it.
 */
public final class DisplayRenderer implements MenuRenderer {

    // Minecraft draws text 40 pixels to the block and 10 pixels to the line, with a pixel of background on
    // either side.
    private static final double PIXELS_PER_BLOCK = 40;
    private static final double LINE_HEIGHT = 10 / PIXELS_PER_BLOCK;
    private static final int BACKGROUND_EDGES = 2;
    // Wide enough that a label goes to a new line only where its text does.
    private static final int LINE_WIDTH = 400;
    private static final int FULL_LIGHT = 15;
    private static final int RGB = 0xFFFFFF;
    private static final NamespacedKey BUTTON = NamespacedKey.fromString("dejarun:menu-button");

    private final Plugin plugin;
    private final MenuLook look;

    /**
     * {@code plugin} shows the pieces of a menu to their viewer, as Bukkit wants for an entity hidden from
     * everyone else.
     */
    public DisplayRenderer(Plugin plugin, MenuLook look) {
        this.plugin = plugin;
        this.look = look;
    }

    /**
     * Whether {@code entity} catches the clicks on a menu button.
     */
    public static boolean isButton(Entity entity) {
        return entity instanceof Interaction box
                && box.getPersistentDataContainer().has(BUTTON, PersistentDataType.BYTE);
    }

    @Override
    public Hologram text(Player viewer, World world, Position position, String text) {
        TextDisplay display = spawn(viewer, world, position, 0, TextDisplay.class, created -> write(created, text, 0));
        return new DisplayText(display, look);
    }

    /**
     * The middle of the icon is half the label gap above the middle of the cell, and the top of the label half
     * the gap below it.
     */
    @Override
    public ButtonBody button(Player viewer, World world, Position position, Icon icon, String label, double width) {
        double half = look.labelGap() / 2;
        ItemDisplay item = spawn(viewer, world, position, half, ItemDisplay.class, created -> hold(created, icon));
        double height = label.split("\n", -1).length * LINE_HEIGHT * look.labelScale();
        int background = look.labelBackground();
        TextDisplay text = spawn(
                viewer,
                world,
                position,
                -half - height,
                TextDisplay.class,
                created -> write(created, label, background));
        Interaction box = spawn(
                viewer,
                world,
                position,
                -look.rowSpacing() / 2,
                Interaction.class,
                created -> catchClicks(created, width));
        return new DisplayButton(item, text, box, look);
    }

    @Override
    public double labelWidth(String label) {
        var widest = 0;
        for (String line : label.split("\n", -1)) {
            widest = Math.max(widest, TextWidth.pixels(line));
        }
        return (widest + BACKGROUND_EDGES) / PIXELS_PER_BLOCK * look.labelScale();
    }

    /**
     * Scales {@code display} to {@code scale} in {@code ticks} ticks, starting from the size it has now.
     */
    static void resize(Display display, float scale, int ticks) {
        Transformation now = display.getTransformation();
        display.setTransformation(new Transformation(
                now.getTranslation(),
                now.getLeftRotation(),
                new Vector3f(scale),
                now.getRightRotation()));
        display.setInterpolationDuration(ticks);
        display.setInterpolationDelay(0);
    }

    private <E extends Entity> E spawn(
            Player viewer,
            World world,
            Position position,
            double lift,
            Class<E> type,
            Consumer<E> prepare) {
        Location location = BukkitWorld.location(world, position).add(0, lift, 0);
        E entity = location.getWorld().spawn(location, type, created -> hide(created, prepare));
        BukkitPlayer.unwrap(viewer).showEntity(plugin, entity);
        return entity;
    }

    /**
     * An item is drawn as in the inventory. A head is drawn as in an item frame instead, facing the viewer:
     * the inventory shows it turned to one side.
     */
    private void hold(ItemDisplay display, Icon icon) {
        light(display);
        display.setItemStack(item(icon));
        display.setItemDisplayTransform(icon instanceof Icon.Head
                ? ItemDisplay.ItemDisplayTransform.FIXED
                : ItemDisplay.ItemDisplayTransform.GUI);
        display.setGlowColorOverride(Color.fromRGB(look.glowColor() & RGB));
    }

    private void write(TextDisplay display, String text, int background) {
        light(display);
        display.setText(text);
        display.setAlignment(TextDisplay.TextAlignment.CENTER);
        display.setLineWidth(LINE_WIDTH);
        display.setShadowed(true);
        display.setDefaultBackground(false);
        display.setBackgroundColor(Color.fromARGB(background));
    }

    private void catchClicks(Interaction box, double width) {
        box.setInteractionWidth((float) width);
        box.setInteractionHeight((float) look.rowSpacing());
        box.setResponsive(false);
        box.getPersistentDataContainer().set(BUTTON, PersistentDataType.BYTE, (byte) 1);
    }

    private ItemStack item(Icon icon) {
        return switch (icon) {
            case Icon.Item item -> new ItemStack(Material.getMaterial(item.material()));
            case Icon.Head head -> head(head.owner());
        };
    }

    private ItemStack head(UUID owner) {
        var head = new ItemStack(Material.PLAYER_HEAD);
        var meta = (SkullMeta) head.getItemMeta();
        meta.setOwningPlayer(plugin.getServer().getOfflinePlayer(owner));
        head.setItemMeta(meta);
        return head;
    }

    /**
     * Starts the piece hidden from everyone, its viewer will be shown it, and too small to see until it
     * appears.
     */
    private static <E extends Entity> void hide(E entity, Consumer<E> prepare) {
        entity.setPersistent(false);
        entity.setVisibleByDefault(false);
        prepare.accept(entity);
    }

    private static void light(Display display) {
        display.setBillboard(Display.Billboard.CENTER);
        display.setBrightness(new Display.Brightness(FULL_LIGHT, FULL_LIGHT));
        resize(display, 0, 0);
    }
}
