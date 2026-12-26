package dev.cingano.dejarun.bukkit;

import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import java.util.OptionalDouble;
import org.bukkit.Location;
import org.bukkit.block.Block;

public final class BukkitWorld implements World {

    private final org.bukkit.World world;

    BukkitWorld(org.bukkit.World world) {
        this.world = world;
    }

    /**
     * The Bukkit world behind {@code world}. Every {@link World} the game gets comes from this platform.
     */
    public static org.bukkit.World unwrap(World world) {
        return ((BukkitWorld) world).world;
    }

    public static Location location(World world, Position position) {
        return new Location(
                unwrap(world),
                position.x(),
                position.y(),
                position.z(),
                position.yaw(),
                position.pitch());
    }

    @Override
    public String name() {
        return world.getName();
    }

    @Override
    public Position spawn() {
        Location spawn = world.getSpawnLocation();
        // The location is the corner of a block: players appear in the middle of it.
        return new Position(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, spawn.getYaw(), spawn.getPitch());
    }

    @Override
    public OptionalDouble floorBelow(double x, double y, double z) {
        int blockX = Location.locToBlock(x);
        int blockZ = Location.locToBlock(z);
        for (int height = Location.locToBlock(y); height >= world.getMinHeight(); height--) {
            Block block = world.getBlockAt(blockX, height, blockZ);
            if (block.getType().isSolid()) {
                return OptionalDouble.of(block.getBoundingBox().getMaxY());
            }
        }
        return OptionalDouble.empty();
    }
}
