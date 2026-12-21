package dev.cingano.dejarun.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.fake.FakePlayer;
import dev.cingano.dejarun.menu.MenuFrame.Point;
import org.junit.jupiter.api.Test;

class MenuFrameTest {

    private static final double PRECISION = 1e-4;

    private final FakePlayer viewer = new FakePlayer();

    @Test
    void frameStandsInFrontOfTheEyesAtTheirHeight() {
        viewer.eyes = new Position(0, 65.5, 0, 0, 30);

        MenuFrame frame = MenuFrame.before(viewer, 3);

        assertPosition(new Position(0, 65.5, 3, 0, 0), frame.at(new Point(0, 0)));
    }

    @Test
    void rightIsTheRightOfTheViewer() {
        viewer.eyes = new Position(0, 65.5, 0, 0, 0);

        MenuFrame frame = MenuFrame.before(viewer, 3);

        assertPosition(new Position(-2, 66.5, 3, 0, 0), frame.at(new Point(2, 1)));
    }

    @Test
    void frameFollowsTheWayTheViewerLooks() {
        viewer.eyes = new Position(10, 65.5, 10, 90, 0);

        MenuFrame frame = MenuFrame.before(viewer, 3);

        assertPosition(new Position(7, 65.5, 10, 0, 0), frame.at(new Point(0, 0)));
        assertPosition(new Position(7, 65.5, 8, 0, 0), frame.at(new Point(2, 0)));
    }

    @Test
    void lookingStraightAheadPointsAtTheMiddle() {
        viewer.eyes = new Position(0, 65.5, 0, 0, 0);
        MenuFrame frame = MenuFrame.before(viewer, 3);

        Point pointed = frame.pointed(viewer.eyes).orElseThrow();

        assertEquals(0, pointed.right(), PRECISION);
        assertEquals(0, pointed.up(), PRECISION);
    }

    @Test
    void lookingAtAPointOfTheFramePointsAtIt() {
        viewer.eyes = new Position(4, 65.5, -2, 45, 0);
        MenuFrame frame = MenuFrame.before(viewer, 3);
        Position target = frame.at(new Point(1.2, -0.7));

        Point pointed = frame.pointed(lookingAt(viewer.eyes, target)).orElseThrow();

        assertEquals(1.2, pointed.right(), PRECISION);
        assertEquals(-0.7, pointed.up(), PRECISION);
    }

    @Test
    void lookingAwayPointsAtNothing() {
        viewer.eyes = new Position(0, 65.5, 0, 0, 0);
        MenuFrame frame = MenuFrame.before(viewer, 3);

        assertTrue(frame.pointed(new Position(0, 65.5, 0, 180, 0)).isEmpty());
        assertTrue(frame.pointed(new Position(0, 65.5, 0, 100, 0)).isEmpty());
    }

    @Test
    void viewerBehindTheFramePointsAtNothing() {
        viewer.eyes = new Position(0, 65.5, 0, 0, 0);
        MenuFrame frame = MenuFrame.before(viewer, 3);

        assertTrue(frame.pointed(new Position(0, 65.5, 5, 0, 0)).isEmpty());
    }

    /**
     * {@code eyes} turned towards {@code target}, with the yaw and pitch of Minecraft.
     */
    static Position lookingAt(Position eyes, Position target) {
        double x = target.x() - eyes.x();
        double y = target.y() - eyes.y();
        double z = target.z() - eyes.z();
        float yaw = (float) Math.toDegrees(Math.atan2(-x, z));
        float pitch = (float) Math.toDegrees(-Math.atan2(y, Math.hypot(x, z)));
        return new Position(eyes.x(), eyes.y(), eyes.z(), yaw, pitch);
    }

    private static void assertPosition(Position expected, Position actual) {
        assertEquals(expected.x(), actual.x(), PRECISION);
        assertEquals(expected.y(), actual.y(), PRECISION);
        assertEquals(expected.z(), actual.z(), PRECISION);
    }
}
