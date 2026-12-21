package dev.cingano.dejarun.arena.editor;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.flag.Flag;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.EffectsConfig.ArenaPreview;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * What the administrator preparing an arena sees of it, and nobody else: the flags on the bases, a ring of
 * dust as wide as each base, two lines of dust flowing from base to base, and a spiral rising around a base
 * just placed. The dust has the colors of the flags.
 */
final class Preview {

    // Just above the floor, so that the dust does not sink into it.
    private static final double LIFT = 0.1;
    private static final int SPIRAL_TURNS = 2;

    private final Player admin;
    private final World world;
    private final EditorSetup setup;
    private final ArenaPreview look;
    private final Map<Side, Flag> flags = new EnumMap<>(Side.class);
    private ArenaConfig arena;
    private Side rising;
    private int risen;
    private int ticks;
    private int frames;

    Preview(Player admin, World world, ArenaConfig arena, EditorSetup setup) {
        this.admin = admin;
        this.world = world;
        this.arena = arena;
        this.setup = setup;
        this.look = setup.effects().arenaPreview();
        for (Side side : Side.values()) {
            arena.base(side).ifPresent(base -> placeFlag(side, base));
        }
    }

    Flag flag(Side side) {
        return flags.get(side);
    }

    /**
     * Shows {@code arena}, whose base of {@code placed} has just been placed, and starts the spiral around
     * it. The flags of the bases that moved or turned are placed again.
     */
    void update(ArenaConfig arena, Side placed) {
        for (Side side : Side.values()) {
            Optional<Position> base = arena.base(side);
            if (base.isPresent() && !base.equals(this.arena.base(side))) {
                moveFlag(side, base.get());
            }
        }
        this.arena = arena;
        rising = placed;
        risen = 0;
    }

    void tick() {
        ticks++;
        if (!admin.world().name().equals(world.name())) {
            return;
        }
        if (rising != null) {
            rise();
        }
        if (ticks % look.refreshTicks() == 0) {
            frames++;
            for (Side side : Side.values()) {
                arena.base(side).ifPresent(base -> ring(side, base));
            }
            if (arena.isComplete()) {
                lines(arena.first().get(), arena.second().get());
            }
        }
    }

    void remove() {
        for (Flag flag : flags.values()) {
            flag.remove();
        }
        flags.clear();
    }

    private void moveFlag(Side side, Position base) {
        Flag moved = flags.get(side);
        if (moved != null) {
            moved.remove();
        }
        placeFlag(side, base);
    }

    private void placeFlag(Side side, Position base) {
        flags.put(side, setup.flags().preview(admin, world, base, setup.config().flagColor(side)));
    }

    // Every frame the ring turns by half the gap between two of its points, so that it seems to spin.
    private void ring(Side side, Position center) {
        double gap = 2 * Math.PI / look.ringPoints();
        double radius = setup.config().baseRadius();
        for (var point = 0; point < look.ringPoints(); point++) {
            double angle = (point + frames / 2.0) * gap;
            dust(side, center.x() + radius * Math.cos(angle), center.y() + LIFT, center.z() + radius * Math.sin(angle));
        }
    }

    /**
     * Two lines of dust, each of the color of the base it leaves from, that move half a gap every frame
     * towards the other base, like the two runners of a round.
     */
    private void lines(Position first, Position second) {
        double length = first.horizontalDistance(second);
        double gap = look.lineSpacing();
        for (double along = frames * gap / 2 % gap; along < length; along += gap) {
            dustBetween(Side.FIRST, first, second, along / length);
            dustBetween(Side.SECOND, second, first, along / length);
        }
    }

    private void rise() {
        Position center = arena.base(rising).orElseThrow();
        double progress = (double) risen / look.riseTicks();
        double angle = progress * SPIRAL_TURNS * 2 * Math.PI;
        double x = setup.config().baseRadius() * Math.cos(angle);
        double z = setup.config().baseRadius() * Math.sin(angle);
        double y = center.y() + progress * look.riseHeight();
        dust(rising, center.x() + x, y, center.z() + z);
        dust(rising, center.x() - x, y, center.z() - z);
        risen++;
        if (risen > look.riseTicks()) {
            rising = null;
        }
    }

    private void dustBetween(Side side, Position from, Position to, double fraction) {
        dust(
                side,
                from.x() + (to.x() - from.x()) * fraction,
                from.y() + (to.y() - from.y()) * fraction + LIFT,
                from.z() + (to.z() - from.z()) * fraction);
    }

    private void dust(Side side, double x, double y, double z) {
        admin.showDust(setup.config().flagColor(side), look.dustSize(), x, y, z);
    }
}
