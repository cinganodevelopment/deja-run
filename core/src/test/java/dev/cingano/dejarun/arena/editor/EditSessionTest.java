package dev.cingano.dejarun.arena.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.Sound;
import dev.cingano.dejarun.api.platform.Title;
import dev.cingano.dejarun.api.platform.Tool;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.FakeWorld;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

class EditSessionTest {

    private final EditorFixture fixture = new EditorFixture();
    private final FakePlayer admin = new FakePlayer("Admin");
    private final EditSession session = EditSession.open(admin, "corridoio", ArenaConfig.empty("world"), fixture.setup);

    @Test
    void administratorHoldsTheToolsInPlaceOfTheInventory() {
        assertEquals(5, admin.tools.size());
        assertEquals(
                Optional.of(new Tool("test-run", "CLOCK", 4, "TOOL_TEST_RUN", "TOOL_TEST_RUN_DESCRIPTION")),
                admin.tool("test-run"));
    }

    @Test
    void openingIsAnnounced() {
        assertEquals(List.of("EDITOR_OPENED_TITLE"), admin.titles.stream().map(Title::title).toList());
        assertEquals(List.of("EDITOR_GUIDE"), admin.received);
        assertEquals(List.of("EDITOR_OPENED"), admin.sounds.stream().map(Sound::key).toList());
    }

    @Test
    void baseGoesInTheMiddleOfTheBlockOnTheFloor() {
        admin.position = new Position(3.2, 70.4, -4.7, 45, 30);

        session.place(Side.FIRST);

        assertEquals(Optional.of(new Position(3.5, FakeWorld.GROUND, -4.5, 45, 0)), session.arena().first());
        assertEquals("EDITOR_BASE_PLACED", admin.titles.getLast().subtitle());
    }

    @Test
    void basesFaceEachOther() {
        admin.position = new Position(0.5, 64, 0.5, 0, 0);
        session.place(Side.FIRST);
        admin.position = new Position(30.5, 64, 0.5, 0, 0);

        session.place(Side.SECOND);

        assertEquals(-90, session.arena().first().orElseThrow().yaw());
        assertEquals(90, session.arena().second().orElseThrow().yaw());
    }

    @Test
    void basesThatWouldOverlapAreRefused() {
        admin.position = new Position(0.5, 64, 0.5, 0, 0);
        session.place(Side.FIRST);
        admin.position = new Position(3.5, 64, 0.5, 0, 0);

        session.place(Side.SECOND);

        assertTrue(session.arena().second().isEmpty());
        assertEquals("EDITOR_BASES_TOO_CLOSE", admin.received.getLast());
    }

    @Test
    void baseNeedsAFloor() {
        admin.world = new FakeWorld("world", OptionalDouble.empty());

        session.place(Side.FIRST);

        assertTrue(session.arena().isEmpty());
        assertEquals("EDITOR_NO_FLOOR", admin.received.getLast());
    }

    @Test
    void baseCannotGoInAnotherWorld() {
        admin.world = new FakeWorld("nether");

        session.place(Side.FIRST);

        assertTrue(session.arena().isEmpty());
        assertEquals("EDITOR_OTHER_WORLD", admin.received.getLast());
    }

    @Test
    void guideSaysWhichBaseIsMissing() {
        ticks(20);
        admin.position = new Position(0.5, 64, 0.5, 0, 0);
        session.place(Side.FIRST);
        ticks(20);

        assertEquals(List.of("EDITOR_HINT_NO_BASES", "EDITOR_HINT_SECOND_BASE"), admin.actionBars);
    }

    @Test
    void guideSaysWhenTheCorridorIsShorterThanSuggested() {
        placeBases(10);

        ticks(20);

        assertEquals(List.of("EDITOR_HINT_TOO_SHORT"), admin.actionBars);
    }

    @Test
    void guideSaysWhenTheArenaIsReady() {
        placeBases(30);

        ticks(20);

        assertEquals(List.of("EDITOR_HINT_READY"), admin.actionBars);
    }

    @Test
    void testRunNeedsBothBases() {
        session.toggleTestRun();

        assertEquals("TEST_RUN_NEEDS_BASES", admin.received.getLast());
    }

    @Test
    void sameToolStartsAndStopsTheTestRun() {
        placeBases(30);

        session.toggleTestRun();
        session.toggleTestRun();

        assertEquals(new Position(0.5, 64, 0.5, -90, 0), admin.teleports.getLast());
        assertEquals("TEST_RUN_STOPPED", admin.received.getLast());
    }

    @Test
    void closingGivesTheInventoryBackAndTakesThePreviewAway() {
        placeBases(30);
        fixture.flags.clear();

        session.close();

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("LIGHT_BLUE removed", "ORANGE removed"), fixture.flags);
    }

    private void placeBases(double length) {
        admin.position = new Position(0.5, 64, 0.5, 0, 0);
        session.place(Side.FIRST);
        admin.position = new Position(0.5 + length, 64, 0.5, 0, 0);
        session.place(Side.SECOND);
    }

    private void ticks(int count) {
        for (var tick = 0; tick < count; tick++) {
            session.tick();
        }
    }
}
