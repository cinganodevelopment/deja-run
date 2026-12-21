package dev.cingano.dejarun.ghost.trail;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.ghost.GhostBody;
import dev.cingano.dejarun.api.ghost.GhostLook;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.config.EffectsConfig.GhostTrail;
import dev.cingano.dejarun.fake.FakePlayer;
import org.junit.jupiter.api.Test;

class TrailRendererTest {

    private static final Position START = new Position(0, 64, 0, 0, 0);

    private final TrailRenderer renderer = new TrailRenderer(
            (world, position, look) -> new SilentBody(),
            new GhostTrail(true, "SMOKE", 4, 1, 0.2, 0));
    private final FakePlayer viewer = new FakePlayer();

    @Test
    void ghostOfTheLastRoundLeavesTheFullTrail() {
        GhostBody ghost = ghostOfAge(0);

        ghost.moveTo(new Step(START, false));

        assertEquals(4, viewer.particles.getFirst().count());
    }

    @Test
    void olderGhostsLeaveAThinnerTrail() {
        GhostBody ghost = ghostOfAge(2);

        ghost.moveTo(new Step(START, false));

        assertEquals(2, viewer.particles.getFirst().count());
    }

    @Test
    void trailNeverDisappearsCompletely() {
        GhostBody ghost = ghostOfAge(7);

        ghost.moveTo(new Step(START, false));

        assertEquals(1, viewer.particles.getFirst().count());
    }

    private GhostBody ghostOfAge(int age) {
        return renderer.spawn(FakePlayer.WORLD, START, new GhostLook(viewer, Side.SECOND, age, DyeColor.ORANGE));
    }

    private static final class SilentBody implements GhostBody {

        @Override
        public void moveTo(Step step) {
        }

        @Override
        public void remove() {
        }
    }
}
