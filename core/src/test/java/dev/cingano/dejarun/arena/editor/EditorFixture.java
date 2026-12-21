package dev.cingano.dejarun.arena.editor;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.flag.FlagBody;
import dev.cingano.dejarun.api.ghost.GhostSpawner;
import dev.cingano.dejarun.api.ghost.Ghosts;
import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.fake.FakeChatInput;
import dev.cingano.dejarun.fake.FakeFlagRenderer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.fake.TestMessages;
import dev.cingano.dejarun.flag.RenderedFlagPlacer;
import dev.cingano.dejarun.ghost.PlayerRecorder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The setup of the arena editor for tests, with flags that log what happens to them and a replay that
 * records what it is asked to show.
 */
final class EditorFixture {

    final List<String> flags = new ArrayList<>();
    final FakeFlagRenderer renderer = new FakeFlagRenderer(LoggedFlag::new);
    final Replay replay = new Replay();
    final FakeChatInput chat = new FakeChatInput();
    final EditorSetup setup;

    EditorFixture() {
        this(Map.of());
    }

    EditorFixture(Map<Message, String> texts) {
        setup = new EditorSetup(
                TestConfigs.game(),
                TestConfigs.effects(),
                TestMessages.create(texts),
                new RenderedFlagPlacer(renderer),
                new PlayerRecorder(),
                replay,
                chat);
    }

    private final class LoggedFlag implements FlagBody {

        private final DyeColor color;

        LoggedFlag(DyeColor color) {
            this.color = color;
        }

        @Override
        public void carry(Player carrier) {
            flags.add(color + " carried by " + carrier.name());
        }

        @Override
        public void standAtBase() {
            flags.add(color + " at base");
        }

        @Override
        public void remove() {
            flags.add(color + " removed");
        }
    }

    static final class Replay implements GhostSpawner, Ghosts {

        final List<Run> runs = new ArrayList<>();
        final List<Integer> shown = new ArrayList<>();
        boolean removed;

        @Override
        public Ghosts spawn(World world, List<Run> spawned, Side runner, Player viewer, DyeColor flag) {
            runs.addAll(spawned);
            return this;
        }

        @Override
        public void show(int tick) {
            shown.add(tick);
        }

        @Override
        public void remove() {
            removed = true;
        }
    }
}
