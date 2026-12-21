package dev.cingano.dejarun.arena.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.match.Matches;
import dev.cingano.dejarun.api.platform.Player;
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
import dev.cingano.dejarun.fake.FakeMenus;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.fake.TestMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ArenaEditorTest {

    private static final Position FIRST = new Position(0.5, 64, 0.5, -90, 0);
    private static final Position SECOND = new Position(30.5, 64, 0.5, 90, 0);

    private final GameClock clock = new GameClock();
    private final Events events = new Events();
    private final Commands commands = new Commands(TestMessages.create());
    private final FakeDataFiles files = new FakeDataFiles();
    private final ArenaRegistry arenas = ArenaRegistry.load(files, 2, name -> Optional.empty());
    private final Playing matches = new Playing();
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
        commands.dispatch(admin, List.of("arena", "crea", "Corridoio"));

        assertEquals(5, admin.tools.size());
        assertTrue(arenas.isBusy("corridoio"));
    }

    @Test
    void arenaToEditIsPickedInAMenuWhenLeftOut() {
        arenas.save("corridoio", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST).withBase(Side.SECOND, SECOND));

        commands.dispatch(admin, List.of("arena", "modifica"));
        menus.press("corridoio");

        assertEquals("MENU_ARENA_PICK_EDIT", menus.last().title());
        assertTrue(editor.isPreparing(admin));
    }

    @Test
    void nameLeftOutIsAskedInTheChat() {
        commands.dispatch(admin, List.of("arena", "crea"));

        assertEquals(List.of("EDITOR_NAME_PROMPT"), admin.received);
        assertTrue(fixture.chat.captured.contains(admin.id()));
    }

    @Test
    void nameWrittenInTheChatCreatesTheArena() {
        commands.dispatch(admin, List.of("arena", "crea"));

        events.publish(new ChatTyped(admin, " Corridoio "));

        assertTrue(editor.isPreparing(admin));
        assertTrue(arenas.isBusy("corridoio"));
        assertFalse(fixture.chat.captured.contains(admin.id()));
    }

    @Test
    void writingAnnullaGivesUpTheNewArena() {
        commands.dispatch(admin, List.of("arena", "crea"));

        events.publish(new ChatTyped(admin, "Annulla"));

        assertFalse(editor.isPreparing(admin));
        assertEquals("EDITOR_NAME_CANCELLED", admin.received.getLast());
        assertFalse(fixture.chat.captured.contains(admin.id()));
    }

    @Test
    void waitForTheNameEndsWhenTheTimeRunsOut() {
        commands.dispatch(admin, List.of("arena", "crea"));

        for (var tick = 0; tick < TestConfigs.game().editor().nameTicks(); tick++) {
            clock.tick();
        }
        events.publish(new ChatTyped(admin, "corridoio"));

        assertFalse(editor.isPreparing(admin));
        assertEquals("EDITOR_NAME_EXPIRED", admin.received.getLast());
        assertFalse(fixture.chat.captured.contains(admin.id()));
    }

    @Test
    void chatOfAnAdministratorNotAskedIsLeftAlone() {
        events.publish(new ChatTyped(admin, "corridoio"));

        assertFalse(editor.isPreparing(admin));
        assertTrue(admin.received.isEmpty());
    }

    @Test
    void administratorWhoLeavesIsNoLongerAsked() {
        commands.dispatch(admin, List.of("arena", "crea"));

        events.publish(new PlayerLeft(admin));

        assertFalse(fixture.chat.captured.contains(admin.id()));
    }

    @Test
    void administratorIsPreparingUntilTheArenaIsSaved() {
        commands.dispatch(admin, List.of("arena", "crea", "corridoio"));
        assertTrue(editor.isPreparing(admin));
        placeBases();

        use("save");

        assertFalse(editor.isPreparing(admin));
    }

    @Test
    void nameThatCannotBeAFileIsRejected() {
        commands.dispatch(admin, List.of("arena", "crea", "../server"));

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("ARENA_INVALID_NAME"), admin.received);
    }

    @Test
    void existingArenaIsNotCreatedAgain() {
        arenas.save("corridoio", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena", "crea", "corridoio"));

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("ARENA_EXISTS"), admin.received);
    }

    @Test
    void editedArenaShowsTheBasesItHas() {
        arenas.save("corridoio", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena", "modifica", "corridoio"));

        assertEquals(List.of(FIRST), fixture.renderer.previews);
    }

    @Test
    void unknownArenaCannotBeEdited() {
        commands.dispatch(admin, List.of("arena", "modifica", "corridoio"));

        assertEquals(List.of("ARENA_UNKNOWN"), admin.received);
    }

    @Test
    void arenaIsEditedFromItsOwnWorld() {
        arenas.save("corridoio", ArenaConfig.empty("nether").withBase(Side.FIRST, FIRST));

        commands.dispatch(admin, List.of("arena", "modifica", "corridoio"));

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("ARENA_OTHER_WORLD"), admin.received);
    }

    @Test
    void playerInAMatchCannotPrepareAnArena() {
        matches.playing.add(admin);

        commands.dispatch(admin, List.of("arena", "crea", "corridoio"));

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("CHALLENGE_PLAYING"), admin.received);
    }

    @Test
    void arenaInUseCannotBeEdited() {
        arenas.save("corridoio", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));
        arenas.claim("corridoio");

        commands.dispatch(admin, List.of("arena", "modifica", "corridoio"));

        assertTrue(admin.tools.isEmpty());
        assertEquals(List.of("ARENA_BUSY"), admin.received);
    }

    @Test
    void oneArenaAtATime() {
        commands.dispatch(admin, List.of("arena", "crea", "corridoio"));

        commands.dispatch(admin, List.of("arena", "crea", "ponte"));

        assertEquals("EDITOR_ALREADY_OPEN", admin.received.getLast());
        assertFalse(arenas.isBusy("ponte"));
    }

    @Test
    void savedArenaIsWrittenAndTheInventoryGivenBack() {
        commands.dispatch(admin, List.of("arena", "crea", "corridoio"));
        placeBases();

        use("save");

        assertTrue(arenas.find("corridoio").orElseThrow().isComplete());
        assertTrue(files.files.containsKey("arenas/corridoio.yml"));
        assertTrue(admin.tools.isEmpty());
        assertFalse(arenas.isBusy("corridoio"));
        assertEquals("EDITOR_SAVED_READY", admin.titles.getLast().subtitle());
    }

    @Test
    void arenaWithOneBaseIsSavedAsIncomplete() {
        commands.dispatch(admin, List.of("arena", "crea", "corridoio"));
        admin.position = FIRST;
        use("first-base");

        use("save");

        assertFalse(arenas.find("corridoio").orElseThrow().isComplete());
        assertEquals("EDITOR_SAVED_INCOMPLETE", admin.titles.getLast().subtitle());
    }

    @Test
    void arenaWithoutBasesIsNotSaved() {
        commands.dispatch(admin, List.of("arena", "crea", "corridoio"));

        use("save");

        assertTrue(arenas.find("corridoio").isEmpty());
        assertEquals(5, admin.tools.size());
        assertEquals("EDITOR_NOTHING_TO_SAVE", admin.received.getLast());
    }

    @Test
    void cancelLeavesTheArenaAsItWas() {
        var arena = ArenaConfig.empty("world").withBase(Side.FIRST, FIRST);
        arenas.save("corridoio", arena);
        commands.dispatch(admin, List.of("arena", "modifica", "corridoio"));
        admin.position = SECOND;
        use("second-base");

        use("cancel");

        assertEquals(Optional.of(arena), arenas.find("corridoio"));
        assertTrue(admin.tools.isEmpty());
        assertFalse(arenas.isBusy("corridoio"));
        assertEquals("EDITOR_CLOSED", admin.received.getLast());
    }

    @Test
    void administratorWhoLeavesGetsTheInventoryBack() {
        commands.dispatch(admin, List.of("arena", "crea", "corridoio"));

        events.publish(new PlayerLeft(admin));

        assertTrue(admin.tools.isEmpty());
        assertFalse(arenas.isBusy("corridoio"));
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
        commands.dispatch(admin, List.of("arena", "crea", "corridoio"));
        placeBases();

        editor.stop();

        assertTrue(arenas.find("corridoio").isEmpty());
        assertTrue(admin.tools.isEmpty());
        assertEquals("EDITOR_CLOSED", admin.received.getLast());
    }

    @Test
    void previewMovesWithTheClock() {
        commands.dispatch(admin, List.of("arena", "crea", "corridoio"));
        placeBases();
        admin.dust.clear();

        clock.tick();

        assertFalse(admin.dust.isEmpty());
    }

    @Test
    void arenaNamesAreSuggestedForEditing() {
        arenas.save("corridoio", ArenaConfig.empty("world").withBase(Side.FIRST, FIRST));

        assertEquals(List.of("corridoio"), commands.complete(admin, List.of("arena", "modifica", "")));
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

    private static final class Playing implements Matches {

        private final List<Player> playing = new ArrayList<>();

        @Override
        public boolean play(Player first, Player second) {
            return false;
        }

        @Override
        public boolean isPlaying(Player player) {
            return playing.contains(player);
        }
    }
}
