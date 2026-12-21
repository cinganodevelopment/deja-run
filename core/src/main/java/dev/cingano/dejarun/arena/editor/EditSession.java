package dev.cingano.dejarun.arena.editor;

import static dev.cingano.dejarun.clock.GameClock.TICKS_PER_SECOND;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.SavedState;
import dev.cingano.dejarun.api.platform.Tool;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.EditorTool;
import dev.cingano.dejarun.config.GameConfig.Range;
import dev.cingano.dejarun.config.GameConfig.ToolItem;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.config.SoundCue;
import dev.cingano.dejarun.message.Messages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * One administrator preparing one arena: the arena as it will be saved, the tools they hold in place of
 * their inventory, the preview and, while it lasts, the test run.
 */
final class EditSession {

    private static final double BLOCK_CENTER = 0.5;

    private final Player admin;
    private final String name;
    private final World world;
    private final EditorSetup setup;
    private final Messages messages;
    private final SavedState inventory;
    private final Preview preview;
    private ArenaConfig arena;
    private TestRun testRun;
    private int ticks;

    private EditSession(Player admin, String name, ArenaConfig arena, EditorSetup setup, SavedState inventory) {
        this.admin = admin;
        this.name = name;
        this.world = admin.world();
        this.arena = arena;
        this.setup = setup;
        this.messages = setup.messages();
        this.inventory = inventory;
        this.preview = new Preview(admin, world, arena, setup);
    }

    /**
     * Gives {@code admin} the tools and shows them the preview of {@code arena}, which is in the world they
     * are in.
     */
    static EditSession open(Player admin, String name, ArenaConfig arena, EditorSetup setup) {
        var session = new EditSession(admin, name, arena, setup, admin.holdTools(tools(setup)));
        var messages = setup.messages();
        messages.title(admin, Message.EDITOR_OPENED_TITLE, Message.EDITOR_OPENED_SUBTITLE, Map.of("arena", name));
        messages.send(admin, Message.EDITOR_GUIDE);
        admin.playSound(setup.effects().sounds().get(SoundCue.EDITOR_OPENED));
        return session;
    }

    Player admin() {
        return admin;
    }

    String name() {
        return name;
    }

    ArenaConfig arena() {
        return arena;
    }

    /**
     * Puts the base of {@code side} where the admin stands, in the middle of the block and on the floor.
     * Once both bases are there, each one looks towards the other.
     */
    void place(Side side) {
        stopTestRun();
        Optional<Position> spot = spot();
        Optional<Position> other = arena.base(side.opposite());
        double apart = 2 * setup.config().baseRadius();
        if (spot.isPresent() && other.isPresent() && spot.get().horizontalDistance(other.get()) <= apart) {
            messages.send(admin, Message.EDITOR_BASES_TOO_CLOSE, Map.of("distance", (int) Math.ceil(apart)));
        } else if (spot.isPresent()) {
            arena = facingEachOther(arena.withBase(side, spot.get()));
            preview.update(arena, side);
            messages.subtitle(admin, Message.EDITOR_BASE_PLACED, Map.of("base", side == Side.FIRST ? 1 : 2));
            admin.playSound(setup.effects().sounds().get(SoundCue.BASE_PLACED));
        }
    }

    /**
     * Starts a test run, or stops the one going on.
     */
    void toggleTestRun() {
        if (testRun != null) {
            stopTestRun();
            messages.send(admin, Message.TEST_RUN_STOPPED);
        } else if (!arena.isComplete()) {
            messages.send(admin, Message.TEST_RUN_NEEDS_BASES);
        } else {
            testRun = TestRun.start(admin, world, arena, preview.flag(Side.SECOND), setup);
        }
    }

    void tick() {
        ticks++;
        preview.tick();
        if (testRun != null && testRun.tick()) {
            testRun = null;
        } else if (testRun == null && ticks % TICKS_PER_SECOND == 0) {
            guide();
        }
    }

    /**
     * Takes the preview away and gives the admin back their inventory.
     */
    void close() {
        stopTestRun();
        preview.remove();
        inventory.restore();
    }

    private void stopTestRun() {
        if (testRun != null) {
            testRun.stop();
            testRun = null;
        }
    }

    /**
     * Where a base would go if placed now, or empty, after telling the admin why, if it cannot go there.
     */
    private Optional<Position> spot() {
        Position here = admin.position();
        if (!admin.world().name().equals(arena.world())) {
            messages.send(admin, Message.EDITOR_OTHER_WORLD, Map.of("arena", name, "world", arena.world()));
            return Optional.empty();
        }
        OptionalDouble floor = admin.world().floorBelow(here.x(), here.y(), here.z());
        if (floor.isEmpty()) {
            messages.send(admin, Message.EDITOR_NO_FLOOR);
            return Optional.empty();
        }
        return Optional.of(new Position(
                Math.floor(here.x()) + BLOCK_CENTER,
                floor.getAsDouble(),
                Math.floor(here.z()) + BLOCK_CENTER,
                here.yaw(),
                0));
    }

    /**
     * Tells the admin what is missing, or how long the corridor is, above the hotbar.
     */
    private void guide() {
        if (arena.isEmpty()) {
            messages.actionBar(admin, Message.EDITOR_HINT_NO_BASES, Map.of());
        } else if (arena.first().isEmpty()) {
            messages.actionBar(admin, Message.EDITOR_HINT_FIRST_BASE, Map.of());
        } else if (arena.second().isEmpty()) {
            messages.actionBar(admin, Message.EDITOR_HINT_SECOND_BASE, Map.of());
        } else {
            var length = (int) Math.round(arena.first().get().horizontalDistance(arena.second().get()));
            Range suggested = setup.config().editor().corridorLength();
            Message hint = Message.EDITOR_HINT_READY;
            if (length < suggested.min()) {
                hint = Message.EDITOR_HINT_TOO_SHORT;
            } else if (length > suggested.max()) {
                hint = Message.EDITOR_HINT_TOO_LONG;
            }
            messages.actionBar(admin, hint, Map.of("length", length, "min", suggested.min(), "max", suggested.max()));
        }
    }

    private static ArenaConfig facingEachOther(ArenaConfig arena) {
        if (!arena.isComplete()) {
            return arena;
        }
        Position first = arena.first().get();
        Position second = arena.second().get();
        return arena.withBase(Side.FIRST, facing(first, second)).withBase(Side.SECOND, facing(second, first));
    }

    // Minecraft measures the yaw from the south, the positive z, turning towards the west, the negative x.
    private static Position facing(Position from, Position to) {
        var yaw = (float) Math.toDegrees(Math.atan2(from.x() - to.x(), to.z() - from.z()));
        return new Position(from.x(), from.y(), from.z(), yaw, 0);
    }

    private static List<Tool> tools(EditorSetup setup) {
        var tools = new ArrayList<Tool>();
        for (Map.Entry<EditorTool, ToolItem> tool : setup.config().editor().tools().entrySet()) {
            tools.add(new Tool(
                    tool.getKey().key(),
                    tool.getValue().material(),
                    tool.getValue().slot(),
                    setup.messages().format(tool.getKey().label(), Map.of()),
                    setup.messages().format(tool.getKey().description(), Map.of())));
        }
        return tools;
    }
}
