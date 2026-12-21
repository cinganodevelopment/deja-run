package dev.cingano.dejarun.api.arena;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.platform.Position;
import org.junit.jupiter.api.Test;

class BaseTest {

    private final Base base = new Base(new Position(10, 64, 10, 0, 0), 2);

    @Test
    void pointWithinTheRadiusIsInside() {
        assertTrue(base.contains(new Position(11.5, 64, 11, 90, 0)));
    }

    @Test
    void pointOnTheEdgeIsInside() {
        assertTrue(base.contains(new Position(12, 64, 10, 0, 0)));
    }

    @Test
    void pointBeyondTheRadiusIsOutside() {
        assertFalse(base.contains(new Position(11.5, 64, 11.5, 0, 0)));
    }

    @Test
    void heightDoesNotMatter() {
        assertTrue(base.contains(new Position(10, 70, 10, 0, 0)));
    }
}
