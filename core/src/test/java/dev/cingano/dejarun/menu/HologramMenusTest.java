package dev.cingano.dejarun.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.menu.Button;
import dev.cingano.dejarun.api.menu.Icon;
import dev.cingano.dejarun.api.menu.Menu;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.Sound;
import dev.cingano.dejarun.clock.GameClock;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.config.SoundCue;
import dev.cingano.dejarun.event.Events;
import dev.cingano.dejarun.event.PlayerClicked;
import dev.cingano.dejarun.event.PlayerLeft;
import dev.cingano.dejarun.fake.FakeMenuRenderer;
import dev.cingano.dejarun.fake.FakeMenuRenderer.Piece;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.fake.TestConfigs;
import dev.cingano.dejarun.fake.TestMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HologramMenusTest {

    private static final Icon ICON = new Icon.Item("CLOCK");

    private final GameClock clock = new GameClock();
    private final Events events = new Events();
    private final FakeMenuRenderer renderer = new FakeMenuRenderer();
    private final HologramMenus menus = new HologramMenus(clock, events, new MenuSetup(
            renderer,
            TestConfigs.game().menu(),
            TestConfigs.effects().menu(),
            TestConfigs.effects().sounds(),
            TestMessages.create(Map.of(Message.MENU_PAGE, "{title} {page}/{pages}"))));
    private final FakePlayer viewer = new FakePlayer();
    private final List<String> pressed = new ArrayList<>();

    @BeforeEach
    void start() {
        menus.start();
    }

    @Test
    void menuShowsItsTitleAboveItsButtonsAndAButtonToCloseIt() {
        menus.open(viewer, menu("Menu", "Uno", "Due"));

        assertEquals(List.of("Menu", "Uno", "Due", "MENU_CLOSE"), renderer.shownTexts());
        assertTrue(renderer.piece("Menu").position.y() > renderer.piece("Uno").position.y());
        assertTrue(renderer.piece("Uno").position.y() > renderer.piece("MENU_CLOSE").position.y());
        assertEquals(List.of(sound(SoundCue.MENU_OPENED)), viewer.sounds);
    }

    @Test
    void buttonsOfARowStandSideBySideFromLeftToRight() {
        menus.open(viewer, menu("Menu", "Uno", "Due"));

        assertEquals(renderer.piece("Uno").position.y(), renderer.piece("Due").position.y());
        // The viewer looks south, where their right is west.
        assertTrue(renderer.piece("Uno").position.x() > renderer.piece("Due").position.x());
    }

    @Test
    void wideLabelsMoveTheButtonsApart() {
        menus.open(viewer, menu("Menu", "Gianluigi_Buffon", "Uno"));

        Position first = renderer.piece("Gianluigi_Buffon").position;
        Position second = renderer.piece("Uno").position;
        assertEquals(1.8, Math.hypot(first.x() - second.x(), first.z() - second.z()), 1e-9);
        assertEquals(1.8, renderer.piece("Uno").width, 1e-9);
    }

    @Test
    void wideLabelsLeaveRoomForFewerButtonsInARow() {
        menus.open(viewer, menu("Menu", "Gianluigi_Buffon", "Uno", "Due", "Tre"));

        assertEquals(renderer.piece("Uno").position.y(), renderer.piece("Gianluigi_Buffon").position.y());
        assertTrue(renderer.piece("Uno").position.y() > renderer.piece("Due").position.y());
    }

    @Test
    void buttonsToMoveBetweenMenusKeepTheirOwnSpacing() {
        menus.open(viewer, menu("Menu", "Uno"));

        assertEquals(1, renderer.piece("Uno").width, 1e-9);
        assertEquals(1.2, renderer.piece("MENU_CLOSE").width, 1e-9);
    }

    @Test
    void piecesAppearOnTheFirstTick() {
        menus.open(viewer, menu("Menu", "Uno"));
        assertFalse(renderer.piece("Uno").appeared);

        clock.tick();

        assertTrue(renderer.shown().stream().allMatch(piece -> piece.appeared));
    }

    @Test
    void buttonPointedAtStandsOutWithASoundAndSparks() {
        menus.open(viewer, menu("Menu", "Uno", "Due"));

        point("Due");

        assertTrue(renderer.piece("Due").highlighted);
        assertFalse(renderer.piece("Uno").highlighted);
        assertEquals(sound(SoundCue.BUTTON_POINTED), viewer.sounds.getLast());
        assertEquals(1, viewer.particles.size());
    }

    @Test
    void buttonNoLongerPointedAtGoesBackAsItWas() {
        menus.open(viewer, menu("Menu", "Uno", "Due"));
        point("Due");

        point("Uno");

        assertFalse(renderer.piece("Due").highlighted);
        assertTrue(renderer.piece("Uno").highlighted);
    }

    @Test
    void clickPressesThePointedButtonAndClosesTheMenu() {
        menus.open(viewer, menu("Menu", "Uno", "Due"));
        point("Due");

        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of("Due"), pressed);
        assertEquals(List.of(), renderer.shown());
        assertEquals(sound(SoundCue.BUTTON_PRESSED), viewer.sounds.getLast());
    }

    @Test
    void clickWithoutPointingAtAButtonDoesNothing() {
        menus.open(viewer, menu("Menu", "Uno"));
        viewer.eyes = new Position(0, 65.5, 0, 0, -60);
        clock.tick();

        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of(), pressed);
        assertFalse(renderer.shownTexts().isEmpty());
    }

    @Test
    void clickBeforeTheMenuAppearsPressesNothing() {
        menus.open(viewer, menu("Menu", "Uno"));
        viewer.eyes = MenuFrameTest.lookingAt(viewer.eyes, renderer.piece("Uno").position);

        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of(), pressed);
    }

    @Test
    void figureCannotBePointedAtNorPressed() {
        var figure = new Button(ICON, "Figura", Optional.empty());
        menus.open(viewer, new Menu("Menu", List.of(figure)));
        point("Figura");

        events.publish(new PlayerClicked(viewer));

        assertFalse(renderer.piece("Figura").highlighted);
        assertTrue(viewer.particles.isEmpty());
    }

    @Test
    void closeButtonClosesTheMenu() {
        menus.open(viewer, menu("Menu", "Uno"));
        point("MENU_CLOSE");

        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of(), renderer.shown());
        assertEquals(List.of(), pressed);
    }

    @Test
    void walkingAwayClosesTheMenu() {
        menus.open(viewer, menu("Menu", "Uno"));

        viewer.position = new Position(5, 64, 0, 0, 0);
        clock.tick();

        assertEquals(List.of(), renderer.shown());
    }

    @Test
    void menuStaysOpenWhileTheViewerStaysNear() {
        menus.open(viewer, menu("Menu", "Uno"));

        viewer.position = new Position(3, 64, 0, 0, 0);
        clock.tick();

        assertFalse(renderer.shown().isEmpty());
    }

    @Test
    void newMenuTakesThePlaceOfTheOpenOne() {
        menus.open(viewer, menu("Primo", "Uno"));

        menus.open(viewer, menu("Secondo", "Due"));

        assertEquals(List.of("Secondo", "Due", "MENU_CLOSE"), renderer.shownTexts());
    }

    @Test
    void menuOpenedByAButtonCanGoBackToTheOneBefore() {
        var next = new Button(ICON, "Avanti", () -> menus.open(viewer, menu("Secondo", "Due")));
        menus.open(viewer, new Menu("Primo", List.of(next)));
        point("Avanti");
        events.publish(new PlayerClicked(viewer));
        assertEquals(List.of("Secondo", "Due", "MENU_BACK", "MENU_CLOSE"), renderer.shownTexts());

        point("MENU_BACK");
        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of("Primo", "Avanti", "MENU_CLOSE"), renderer.shownTexts());
    }

    @Test
    void menuWithMoreButtonsThanFitHasPages() {
        String[] labels = IntStream.rangeClosed(1, 8).mapToObj(Integer::toString).toArray(String[]::new);
        menus.open(viewer, menu("Menu", labels));
        assertEquals(
                List.of("Menu 1/2", "1", "2", "3", "4", "5", "6", "MENU_CLOSE", "MENU_NEXT"),
                renderer.shownTexts());

        point("MENU_NEXT");
        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of("Menu 2/2", "7", "8", "MENU_PREVIOUS", "MENU_CLOSE"), renderer.shownTexts());
    }

    @Test
    void leavingTheServerTakesTheMenuAway() {
        menus.open(viewer, menu("Menu", "Uno"));

        events.publish(new PlayerLeft(viewer));

        assertEquals(List.of(), renderer.shown());
    }

    @Test
    void stopTakesEveryMenuAway() {
        menus.open(viewer, menu("Menu", "Uno"));
        menus.open(new FakePlayer("Other"), menu("Altro", "Due"));

        menus.stop();

        assertEquals(List.of(), renderer.shown());
    }

    private Menu menu(String title, String... labels) {
        var buttons = new ArrayList<Button>();
        for (String label : labels) {
            buttons.add(new Button(ICON, label, () -> pressed.add(label)));
        }
        return new Menu(title, buttons);
    }

    /**
     * Turns the viewer towards the piece with {@code text}, then moves the clock on a tick so that they point at it.
     */
    private void point(String text) {
        Piece piece = renderer.piece(text);
        viewer.eyes = MenuFrameTest.lookingAt(viewer.eyes, piece.position);
        clock.tick();
    }

    private static Sound sound(SoundCue cue) {
        return TestConfigs.effects().sounds().get(cue);
    }
}
