package dev.cingano.dejarun.arena.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.FakePlayer.Dust;
import dev.cingano.dejarun.fake.FakeWorld;
import java.util.List;
import org.junit.jupiter.api.Test;

class PreviewTest {

    private static final Position FIRST = new Position(0.5, 64, 0.5, -90, 0);
    private static final Position SECOND = new Position(30.5, 64, 0.5, 90, 0);
    private static final ArenaConfig ONE_BASE = ArenaConfig.empty("world").withBase(Side.FIRST, FIRST);
    private static final ArenaConfig BOTH_BASES = ONE_BASE.withBase(Side.SECOND, SECOND);
    private static final double BASE_RADIUS = 2;
    private static final double LIFT = 0.1;

    private final EditorFixture fixture = new EditorFixture();
    private final FakePlayer admin = new FakePlayer("Admin");

    @Test
    void basesAlreadyThereShowTheirFlags() {
        new Preview(admin, FakePlayer.WORLD, BOTH_BASES, fixture.setup);

        assertEquals(List.of(FIRST, SECOND), fixture.renderer.previews);
    }

    @Test
    void ringAsWideAsTheBaseSurroundsIt() {
        var preview = new Preview(admin, FakePlayer.WORLD, ONE_BASE, fixture.setup);

        ticks(preview, 2);

        assertEquals(4, admin.dust.size());
        for (Dust dust : admin.dust) {
            assertEquals(DyeColor.LIGHT_BLUE, dust.color());
            assertEquals(BASE_RADIUS, Math.hypot(dust.x() - FIRST.x(), dust.z() - FIRST.z()), 1e-9);
            assertEquals(FIRST.y() + LIFT, dust.y());
        }
    }

    @Test
    void linesOfBothColorsJoinTheBases() {
        var preview = new Preview(admin, FakePlayer.WORLD, BOTH_BASES, fixture.setup);

        ticks(preview, 2);

        var between = 0;
        var orange = 0;
        for (Dust dust : admin.dust) {
            if (dust.x() > FIRST.x() + BASE_RADIUS && dust.x() < SECOND.x() - BASE_RADIUS) {
                between++;
                orange += dust.color() == DyeColor.ORANGE ? 1 : 0;
            }
        }
        assertEquals(12, between);
        assertEquals(6, orange);
    }

    @Test
    void placedBaseGetsASpiralUpToItsHeight() {
        var preview = new Preview(admin, FakePlayer.WORLD, ArenaConfig.empty("world"), fixture.setup);
        preview.update(ONE_BASE, Side.FIRST);

        preview.tick();
        List<Dust> start = List.copyOf(admin.dust);
        ticks(preview, 4);

        var top = 0.0;
        for (Dust dust : admin.dust) {
            top = Math.max(top, dust.y());
        }
        assertEquals(2, start.size());
        assertEquals(FIRST.y(), start.getFirst().y());
        assertEquals(FIRST.y() + 2, top);
    }

    @Test
    void spiralStopsAtTheTop() {
        var preview = new Preview(admin, FakePlayer.WORLD, ArenaConfig.empty("world"), fixture.setup);
        preview.update(ONE_BASE, Side.FIRST);
        ticks(preview, 6);
        admin.dust.clear();

        preview.tick();

        assertTrue(admin.dust.isEmpty());
    }

    @Test
    void movedBaseHasItsFlagPlacedAgain() {
        var preview = new Preview(admin, FakePlayer.WORLD, BOTH_BASES, fixture.setup);
        var moved = new Position(0.5, 64, 5.5, 0, 0);

        preview.update(BOTH_BASES.withBase(Side.FIRST, moved), Side.FIRST);

        assertEquals(List.of(FIRST, SECOND, moved), fixture.renderer.previews);
        assertEquals(List.of("LIGHT_BLUE removed"), fixture.flags);
    }

    @Test
    void previewIsHiddenWhileTheAdministratorIsInAnotherWorld() {
        var preview = new Preview(admin, FakePlayer.WORLD, BOTH_BASES, fixture.setup);
        admin.world = new FakeWorld("nether");

        ticks(preview, 2);

        assertTrue(admin.dust.isEmpty());
    }

    @Test
    void removedPreviewTakesTheFlagsAway() {
        var preview = new Preview(admin, FakePlayer.WORLD, BOTH_BASES, fixture.setup);

        preview.remove();

        assertEquals(List.of("LIGHT_BLUE removed", "ORANGE removed"), fixture.flags);
    }

    private static void ticks(Preview preview, int count) {
        for (var tick = 0; tick < count; tick++) {
            preview.tick();
        }
    }
}
