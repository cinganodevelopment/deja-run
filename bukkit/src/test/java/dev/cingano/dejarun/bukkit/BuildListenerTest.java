package dev.cingano.dejarun.bukkit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.junit.jupiter.api.Test;

class BuildListenerTest {

    private static final Block BLOCK = null;

    private final BuildListener listener = new BuildListener();

    @Test
    void whoCannotBuildLeavesTheBlocksAsTheyAre() {
        Player player = player("dejarun.play");
        var broken = new BlockBreakEvent(BLOCK, player);
        var placed = new BlockPlaceEvent(BLOCK, null, BLOCK, null, player, true, null);
        var emptied = new PlayerBucketEmptyEvent(player, BLOCK, BLOCK, BlockFace.UP, Material.WATER_BUCKET, null);
        var filled = new PlayerBucketFillEvent(player, BLOCK, BLOCK, BlockFace.UP, Material.BUCKET, null);

        listener.onBreak(broken);
        listener.onPlace(placed);
        listener.onBucketEmpty(emptied);
        listener.onBucketFill(filled);

        assertTrue(broken.isCancelled());
        assertTrue(placed.isCancelled());
        assertTrue(emptied.isCancelled());
        assertTrue(filled.isCancelled());
    }

    @Test
    void whoCanBuildIsLeftAlone() {
        var broken = new BlockBreakEvent(BLOCK, player("dejarun.build"));

        listener.onBreak(broken);

        assertFalse(broken.isCancelled());
    }

    private static Player player(String permission) {
        return (Player) Proxy.newProxyInstance(
                BuildListenerTest.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (proxy, method, args) -> method.getName().equals("hasPermission") && permission.equals(args[0]));
    }
}
