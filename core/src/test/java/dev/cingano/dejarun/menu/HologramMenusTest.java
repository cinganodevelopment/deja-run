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
        menus.open(viewer, menu("Menu", "One", "Two"));

        assertEquals(List.of("Menu", "One", "Two", "MENU_CLOSE"), renderer.shownTexts());
        assertTrue(renderer.piece("Menu").position.y() > renderer.piece("One").position.y());
        assertTrue(renderer.piece("One").position.y() > renderer.piece("MENU_CLOSE").position.y());
        assertEquals(List.of(sound(SoundCue.MENU_OPENED)), viewer.sounds);
    }

    @Test
    void buttonsOfARowStandSideBySideFromLeftToRight() {
        menus.open(viewer, menu("Menu", "One", "Two"));

        assertEquals(renderer.piece("One").position.y(), renderer.piece("Two").position.y());
        // The viewer looks south, where their right is west.
        assertTrue(renderer.piece("One").position.x() > renderer.piece("Two").position.x());
    }

    @Test
    void wideLabelsMoveTheButtonsApart() {
        menus.open(viewer, menu("Menu", "Gianluigi_Buffon", "One"));

        Position first = renderer.piece("Gianluigi_Buffon").position;
        Position second = renderer.piece("One").position;
        assertEquals(1.8, Math.hypot(first.x() - second.x(), first.z() - second.z()), 1e-9);
        assertEquals(1.8, renderer.piece("One").width, 1e-9);
    }

    @Test
    void wideLabelsLeaveRoomForFewerButtonsInARow() {
        menus.open(viewer, menu("Menu", "Gianluigi_Buffon", "One", "Two", "Three"));

        assertEquals(renderer.piece("One").position.y(), renderer.piece("Gianluigi_Buffon").position.y());
        assertTrue(renderer.piece("One").position.y() > renderer.piece("Two").position.y());
    }

    @Test
    void buttonsToMoveBetweenMenusKeepTheirOwnSpacing() {
        menus.open(viewer, menu("Menu", "One"));

        assertEquals(1, renderer.piece("One").width, 1e-9);
        assertEquals(1.2, renderer.piece("MENU_CLOSE").width, 1e-9);
    }

    @Test
    void piecesAppearOnTheFirstTick() {
        menus.open(viewer, menu("Menu", "One"));
        assertFalse(renderer.piece("One").appeared);

        clock.tick();

        assertTrue(renderer.shown().stream().allMatch(piece -> piece.appeared));
    }

    @Test
    void buttonPointedAtStandsOutWithASoundAndSparks() {
        menus.open(viewer, menu("Menu", "One", "Two"));

        point("Two");

        assertTrue(renderer.piece("Two").highlighted);
        assertFalse(renderer.piece("One").highlighted);
        assertEquals(sound(SoundCue.BUTTON_POINTED), viewer.sounds.getLast());
        assertEquals(1, viewer.particles.size());
    }

    @Test
    void buttonNoLongerPointedAtGoesBackAsItWas() {
        menus.open(viewer, menu("Menu", "One", "Two"));
        point("Two");

        point("One");

        assertFalse(renderer.piece("Two").highlighted);
        assertTrue(renderer.piece("One").highlighted);
    }

    @Test
    void clickPressesThePointedButtonAndClosesTheMenu() {
        menus.open(viewer, menu("Menu", "One", "Two"));
        point("Two");

        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of("Two"), pressed);
        assertEquals(List.of(), renderer.shown());
        assertEquals(sound(SoundCue.BUTTON_PRESSED), viewer.sounds.getLast());
    }

    @Test
    void clickWithoutPointingAtAButtonDoesNothing() {
        menus.open(viewer, menu("Menu", "One"));
        viewer.eyes = new Position(0, 65.5, 0, 0, -60);
        clock.tick();

        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of(), pressed);
        assertFalse(renderer.shownTexts().isEmpty());
    }

    @Test
    void clickBeforeTheMenuAppearsPressesNothing() {
        menus.open(viewer, menu("Menu", "One"));
        viewer.eyes = MenuFrameTest.lookingAt(viewer.eyes, renderer.piece("One").position);

        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of(), pressed);
    }

    @Test
    void figureCannotBePointedAtNorPressed() {
        var figure = new Button(ICON, "Figure", Optional.empty());
        menus.open(viewer, new Menu("Menu", List.of(figure)));
        point("Figure");

        events.publish(new PlayerClicked(viewer));

        assertFalse(renderer.piece("Figure").highlighted);
        assertTrue(viewer.particles.isEmpty());
    }

    @Test
    void closeButtonClosesTheMenu() {
        menus.open(viewer, menu("Menu", "One"));
        point("MENU_CLOSE");

        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of(), renderer.shown());
        assertEquals(List.of(), pressed);
    }

    @Test
    void walkingAwayClosesTheMenu() {
        menus.open(viewer, menu("Menu", "One"));

        viewer.position = new Position(5, 64, 0, 0, 0);
        clock.tick();

        assertEquals(List.of(), renderer.shown());
    }

    @Test
    void menuStaysOpenWhileTheViewerStaysNear() {
        menus.open(viewer, menu("Menu", "One"));

        viewer.position = new Position(3, 64, 0, 0, 0);
        clock.tick();

        assertFalse(renderer.shown().isEmpty());
    }

    @Test
    void newMenuTakesThePlaceOfTheOpenOne() {
        menus.open(viewer, menu("First", "One"));

        menus.open(viewer, menu("Second", "Two"));

        assertEquals(List.of("Second", "Two", "MENU_CLOSE"), renderer.shownTexts());
    }

    @Test
    void menuOpenedByAButtonCanGoBackToTheOneBefore() {
        var next = new Button(ICON, "Forward", () -> menus.open(viewer, menu("Second", "Two")));
        menus.open(viewer, new Menu("First", List.of(next)));
        point("Forward");
        events.publish(new PlayerClicked(viewer));
        assertEquals(List.of("Second", "Two", "MENU_BACK", "MENU_CLOSE"), renderer.shownTexts());

        point("MENU_BACK");
        events.publish(new PlayerClicked(viewer));

        assertEquals(List.of("First", "Forward", "MENU_CLOSE"), renderer.shownTexts());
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
        menus.open(viewer, menu("Menu", "One"));

        events.publish(new PlayerLeft(viewer));

        assertEquals(List.of(), renderer.shown());
    }

    @Test
    void stopTakesEveryMenuAway() {
        menus.open(viewer, menu("Menu", "One"));
        menus.open(new FakePlayer("Other"), menu("Another", "Two"));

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
