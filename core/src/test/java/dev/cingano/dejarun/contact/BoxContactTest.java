package dev.cingano.dejarun.contact;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.config.GameConfig.ContactBox;
import java.util.List;
import org.junit.jupiter.api.Test;

class BoxContactTest {

    private final BoxContact contact = new BoxContact(new ContactBox(0.6, 1.8));
    private final Run ghost = new Run(List.of(step(0, 64, 0), step(1, 64, 0), step(2, 64, 0)));

    @Test
    void runnerCloserThanTheWidthTouchesTheGhost() {
        assertTrue(contact.touches(new Position(1.5, 64, 0.3, 0, 0), List.of(ghost), 1));
    }

    @Test
    void runnerAtTheWidthDoesNotTouchTheGhost() {
        assertFalse(contact.touches(new Position(1.6, 64, 0, 0, 0), List.of(ghost), 1));
    }

    @Test
    void ghostCountsWhereItIsAtTheGivenTick() {
        var runner = new Position(2, 64, 0, 0, 0);

        assertFalse(contact.touches(runner, List.of(ghost), 0));
        assertTrue(contact.touches(runner, List.of(ghost), 2));
    }

    @Test
    void runnerJumpingOverTheGhostDoesNotTouchIt() {
        assertFalse(contact.touches(new Position(1, 65.9, 0, 0, 0), List.of(ghost), 1));
    }

    @Test
    void ghostWhoseRunIsOverTouchesNobody() {
        assertFalse(contact.touches(new Position(2, 64, 0, 0, 0), List.of(ghost), 3));
    }

    @Test
    void anyGhostCanTouchTheRunner() {
        var far = new Run(List.of(step(9, 64, 9)));

        assertTrue(contact.touches(new Position(0, 64, 0, 0, 0), List.of(far, ghost), 0));
    }

    private static Step step(double x, double y, double z) {
        return new Step(new Position(x, y, z, 0, 0), false);
    }
}
