package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.api.platform.ChatPart;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Particles;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.SavedState;
import dev.cingano.dejarun.api.platform.Sound;
import dev.cingano.dejarun.api.platform.Title;
import dev.cingano.dejarun.api.platform.Tool;
import dev.cingano.dejarun.api.platform.World;
import java.util.List;
import java.util.UUID;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class BukkitPlayer implements Player {

    private static final int FULL_FOOD = 20;

    private final org.bukkit.entity.Player player;

    public BukkitPlayer(org.bukkit.entity.Player player) {
        this.player = player;
    }

    /**
     * The Bukkit player behind {@code player}. Every {@link Player} the game gets comes from this platform.
     */
    public static org.bukkit.entity.Player unwrap(Player player) {
        return ((BukkitPlayer) player).player;
    }

    @Override
    public UUID id() {
        return player.getUniqueId();
    }

    @Override
    public String name() {
        return player.getName();
    }

    @Override
    public World world() {
        return new BukkitWorld(player.getWorld());
    }

    @Override
    public Position position() {
        return positionOf(player.getLocation());
    }

    @Override
    public Position eyes() {
        return positionOf(player.getEyeLocation());
    }

    @Override
    public void teleport(World world, Position position) {
        player.teleport(BukkitWorld.location(world, position));
    }

    @Override
    public void send(String text) {
        player.sendMessage(text);
    }

    @Override
    public void send(List<ChatPart> parts) {
        player.spigot().sendMessage(ChatButtons.components(parts));
    }

    @Override
    public boolean hasPermission(String permission) {
        return player.hasPermission(permission);
    }

    @Override
    public void showParticles(Particles particles, double x, double y, double z) {
        player.spawnParticle(
                Particle.valueOf(particles.type()),
                x,
                y,
                z,
                particles.count(),
                particles.spreadX(),
                particles.spreadY(),
                particles.spreadZ(),
                particles.speed());
    }

    @Override
    public void showDust(DyeColor color, float size, double x, double y, double z) {
        var dust = new Particle.DustOptions(org.bukkit.DyeColor.valueOf(color.name()).getColor(), size);
        player.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, dust);
    }

    @Override
    public void showTitle(Title title) {
        player.sendTitle(title.title(), title.subtitle(), title.fadeIn(), title.stay(), title.fadeOut());
    }

    @Override
    public void showActionBar(String text) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacy(text));
    }

    @Override
    public void playSound(Sound sound) {
        player.playSound(player.getLocation(), sound.key(), sound.volume(), sound.pitch());
    }

    @Override
    public void playMusic(Sound sound) {
        player.playSound(player, sound.key(), SoundCategory.RECORDS, sound.volume(), sound.pitch());
    }

    @Override
    public void stopMusic() {
        player.stopSound(SoundCategory.RECORDS);
    }

    @Override
    public SavedState prepareForMatch() {
        var saved = new PlayerSnapshot(player);
        player.getInventory().clear();
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        // Sprinting and jumping still drain food from an invulnerable player.
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.SATURATION,
                PotionEffect.INFINITE_DURATION,
                0,
                false,
                false,
                false));
        player.setGameMode(GameMode.ADVENTURE);
        player.setAllowFlight(false);
        player.setInvulnerable(true);
        player.setCanPickupItems(false);
        player.setFoodLevel(FULL_FOOD);
        player.setFireTicks(0);
        player.setFallDistance(0);
        return saved;
    }

    @Override
    public SavedState holdTools(List<Tool> tools) {
        var saved = new InventorySnapshot(player);
        player.getInventory().clear();
        for (Tool tool : tools) {
            player.getInventory().setItem(tool.slot(), ToolItems.create(tool));
        }
        return saved;
    }

    private static Position positionOf(Location location) {
        return new Position(location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
    }
}
