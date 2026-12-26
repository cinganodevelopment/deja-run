package dev.cingano.dejarun.arena.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.arena.ArenaMenus;
import dev.cingano.dejarun.arena.ArenaRegistry;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.command.Commands;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.event.ChatTyped;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.event.ToolUsed;
import dev.cingano.dejarun.fake.FakeDataFiles;
import dev.cingano.dejarun.fake.FakeMatches;
import dev.cingano.dejarun.fake.FakeMenus;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.fake.TestMessages;
import dev.cingano.dejarun.match.event.Rivals;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ArenaEditorTest {

    private static final Position FIRST = new Position(0.5, 64, 0.5, -90, 0);
    private static final Position SECOND = new Position(30.5, 64, 0.5, 90, 0);

    private final GameClock clock = new GameClock();
    private final Events events = new Events();
    private final Commands commands = new Commands(TestMessages.create());
    private final FakeDataFiles files = new FakeDataFiles();
    private final ArenaRegistry arenas = ArenaRegistry.load(files, 2, name -> Optional.empty(), () -> 0);
    private final FakeMatches matches = new FakeMatches(events);
    private final EditorFixture fixture = new EditorFixture();
    private final FakeMenus menus = new FakeMenus();
    private final ArenaEditor editor = new ArenaEditor(
            clock,
            events,
            commands,
            arenas,
            matches,
            fixture.setup,
            new ArenaMenus(
                    commands,
                    menus,
                    TestMessages.create(Map.of(Message.MENU_ARENA, "{arena}")),
                    arenas,
                    TestConfigs.game().menu()));
    private final FakePlayer admin = new FakePlayer("Admin");

    @BeforeEach
    void start() {
        editor.start();
    }

    @Test
    void newArenaIsPreparedWithTheTools() {
        commands.dispatch(admin, List.of("arena", "create", "Corridor"));

        assertEquals(5, admin.tools.size());
        assertTrue(arenas.isBusy("corridor"));
    }

    @Test
    void arenaToEditIsPickedInAMenuWhenLeftOut() {
        arenas.save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND));

        commands.dispatch(admin, List.of("arena", "edit"));
        menus.press("corridor");

        assertEquals("MENU_ARENA_PICK_EDIT", menus.last().title());
        assertEquals(Set.of(admin.id()), editor.preparing());
    }

    @Test
    void nameLeftOutIsAskedInTheChat() {
        commands.dispatch(admin, List.of("arena", "create"));

        assertEquals(List.of("EDITOR_NAME_PROMPT"), admin.received);
        assertTrue(fixture.chat.captured.contains(admin.id()));
    }

    @Test
    void nameWrittenInTheChatCreatesTheArena() {
        commands.dispatch(admin, List.of("arena", "create"));

        events.publish(new ChatTyped(admin, " Corridor "));

        assertEquals(Set.of(admin.id()), editor.preparing());
        assertTrue(arenas.isBusy("corridor"));
        assertFalse(fixture.chat.captured.contains(admin.id()));
    }

    @Test
    void writingAnnullaGivesUpTheNewArena() {
        commands.dispatch(admin, List.of("arena", "create"));

        events.publish(new ChatTyped(admin, "Cancel"));

        assertEquals(Set.of(), editor.preparing());
        assertEquals("EDITOR_NAME_CANCELLED", admin.received.getLast());
        assertFalse(fixture.chat.captured.contains(admin.id()));
    }

    @Test
    void waitForTheNameEndsWhenTheTimeRunsOut() {
        commands.dispatch(admin, List.of("arena", "create"));

        for (var tick = 0; tick < TestConfigs.game().editor().nameTicks(); tick++) {
            clock.tick();
        }
        events.publish(new ChatTyped(admin, "corridor"));

        assertEquals(Set.of(), editor.preparing());
        assertEquals("EDITOR_NAME_EXPIRED", admin.received.getLast());
        assertFalse(fixture.chat.captured.contains(admin.id()));
    }

    @Test
    void chatOfAnAdministratorNotAskedIsLeftAlone() {
        events.publish(new ChatTyped(admin, "corridor"));

        assertEquals(Set.of(), editor.preparing());
        assertTrue(admin.received.isEmpty());
    }

    @Test
    void administratorWhoLeavesIsNoLongerAsked() {
        commands.dispatch(admin, List.of("arena", "create"));

        events.publish(new PlayerLeft(admin));

        assertFalse(fixture.chat.captured.contains(admin.id()));
    }

    @Test
    void administratorIsPreparingUntilTheArenaIsSaved() {
        commands.dispatch(admin, List.of("arena", "create", "corridor"));
        assertEquals(Set.of(admin.id()), editor.preparing());
        placeBases();

        use("save");

        assertEquals(Set.of(), editor.preparing());
    }

    @Test
    void nameThatCannotBeAFileIsRejected() {
        commands.dispatch(admin, List.of("arena", "create", "../server"));

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("ARENA_INVALID_NAME"), admin.received);
    }

    @Test
    void existingArenaIsNotCreatedAgain() {
        arenas.save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena", "create", "corridor"));

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("ARENA_EXISTS"), admin.received);
    }

    @Test
    void editedArenaShowsTheBasesItHas() {
        arenas.save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena", "edit", "corridor"));

        assertEquals(List.of(FIRST), fixture.renderer.previews);
    }

    @Test
    void movingTheBasesKeepsTheDisplayName() {
        arenas.save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST).withDisplayName("Canyon"));
        commands.dispatch(admin, List.of("arena", "edit", "corridor"));

        placeBases();
        use("save");

        assertEquals("Canyon", arenas.displayName("corridor"));
    }

    @Test
    void unknownArenaCannotBeEdited() {
        commands.dispatch(admin, List.of("arena", "edit", "corridor"));

        assertEquals(List.of("ARENA_UNKNOWN"), admin.received);
    }

    @Test
    void arenaIsEditedFromItsOwnWorld() {
        arenas.save("corridor", ArenaConfig.empty("nether").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena", "edit", "corridor"));

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("ARENA_OTHER_WORLD"), admin.received);
    }

    @Test
    void playerInAMatchCannotPrepareAnArena() {
        matches.playing.put("tunnel", new Rivals(admin, new FakePlayer("Bob")));

        commands.dispatch(admin, List.of("arena", "create", "corridor"));

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("MATCH_PLAYING"), admin.received);
    }

    @Test
    void arenaInUseCannotBeEdited() {
        arenas.save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));
        arenas.claim("corridor");

        commands.dispatch(admin, List.of("arena", "edit", "corridor"));

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("ARENA_BUSY"), admin.received);
    }

    @Test
    void oneArenaAtATime() {
        commands.dispatch(admin, List.of("arena", "create", "corridor"));

        commands.dispatch(admin, List.of("arena", "create", "tunnel"));

        assertEquals("EDITOR_ALREADY_OPEN", admin.received.getLast());
        assertFalse(arenas.isBusy("tunnel"));
    }

    @Test
    void savedArenaIsWrittenAndTheInventoryGivenBack() {
        commands.dispatch(admin, List.of("arena", "create", "corridor"));
        placeBases();

        use("save");

        assertTrue(arenas.find("corridor").orElseThrow().isComplete());
        assertTrue(files.files.containsKey("arenas/corridor.yml"));
        assertTrue(admin.tools.isEmpty());
        assertFalse(arenas.isBusy("corridor"));
        assertEquals("EDITOR_SAVED_READY", admin.titles.getLast().subtitle());
    }

    @Test
    void arenaWithOneBaseIsSavedAsIncomplete() {
        commands.dispatch(admin, List.of("arena", "create", "corridor"));
        admin.position = FIRST;
        use("first-base");

        use("save");

        assertFalse(arenas.find("corridor").orElseThrow().isComplete());
        assertEquals("EDITOR_SAVED_INCOMPLETE", admin.titles.getLast().subtitle());
    }

    @Test
    void arenaWithoutBasesIsNotSaved() {
        commands.dispatch(admin, List.of("arena", "create", "corridor"));

        use("save");

        assertTrue(arenas.find("corridor").isEmpty());
        assertEquals(5, admin.tools.size());
        assertEquals("EDITOR_NOTHING_TO_SAVE", admin.received.getLast());
    }

    @Test
    void cancelLeavesTheArenaAsItWas() {
        var arena = ArenaConfig.empty("world").withBase(Side.FIRST, FIRST);
        arenas.save("corridor", arena);
        commands.dispatch(admin, List.of("arena", "edit", "corridor"));
        admin.position = SECOND;
        use("second-base");

        use("cancel");

        assertEquals(Optional.of(arena), arenas.find("corridor"));
        assertTrue(admin.tools.isEmpty());
        assertFalse(arenas.isBusy("corridor"));
        assertEquals("EDITOR_CLOSED", admin.received.getLast());
    }

    @Test
    void administratorWhoLeavesGetsTheInventoryBack() {
        commands.dispatch(admin, List.of("arena", "create", "corridor"));

        events.publish(new PlayerLeft(admin));

        assertTrue(admin.tools.isEmpty());
        assertFalse(arenas.isBusy("corridor"));
    }

    @Test
    void toolsOfSomeoneNotPreparingAnArenaDoNothing() {
        admin.position = FIRST;

        use("first-base");

        assertTrue(admin.received.isEmpty());
        assertTrue(admin.titles.isEmpty());
    }

    @Test
    void stoppingClosesEveryPreparationWithoutSaving() {
        commands.dispatch(admin, List.of("arena", "create", "corridor"));
        placeBases();

        editor.stop();

        assertTrue(arenas.find("corridor").isEmpty());
        assertTrue(admin.tools.isEmpty());
        assertEquals("EDITOR_CLOSED", admin.received.getLast());
    }

    @Test
    void previewMovesWithTheClock() {
        commands.dispatch(admin, List.of("arena", "create", "corridor"));
        placeBases();
        admin.dust.clear();

        clock.tick();

        assertFalse(admin.dust.isEmpty());
    }

    @Test
    void arenaNamesAreSuggestedForEditing() {
        arenas.save("corridor", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        assertEquals(List.of("corridor"), commands.complete(admin, List.of("arena", "edit", "")));
    }

    private void placeBases() {
        admin.position = FIRST;
        use("first-base");
        admin.position = SECOND;
        use("second-base");
    }

    private void use(String tool) {
        events.publish(new ToolUsed(admin, tool));
    }
}
