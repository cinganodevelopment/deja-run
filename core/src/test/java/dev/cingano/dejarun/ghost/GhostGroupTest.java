package dev.cingano.dejarun.ghost;

import static dev.cingano.dejarun.ghost.Positions.at;
import static dev.cingano.dejarun.ghost.Positions.straightRun;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.ghost.Step;
import java.util.ArrayDeque;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class GhostGroupTest {

    private final FakeBody slow = new FakeBody();
    private final FakeBody fast = new FakeBody();
    private final GhostGroup ghosts = new GhostGroup(List.of(
            new Ghost(straightRun(40, 0.1), slow),
            new Ghost(straightRun(20, 0.3), fast)));

    @Test
    void everyGhostIsWhereItsRunWasAtTheSameTick() {
        ghosts.show(10);

        assertEquals(at(10 * 0.1), slow.position());
        assertEquals(at(10 * 0.3), fast.position());
    }

    @Test
    void ghostDisappearsWhenItsRunIsOver() {
        ghosts.show(19);
        assertFalse(fast.removed);

        ghosts.show(20);
        assertTrue(fast.removed);
    }

    @Test
    void ghostsKeepRunningAfterAShorterRunIsOver() {
        ghosts.show(30);

        assertTrue(fast.removed);
        assertFalse(slow.removed);
        assertEquals(at(30 * 0.1), slow.position());
    }

    @Test
    void removeTakesAwayEveryGhost() {
        ghosts.remove();

        assertTrue(slow.removed);
        assertTrue(fast.removed);
    }

    @Test
    void ghostRepeatsARecordedRunWithTheSamePathTimingAndFlag() {
        var path = List.of(at(0), at(0.2), at(0.2), at(0.2), at(0.5), at(0.4), at(0.9));
        var flags = List.of(false, false, false, true, true, false, false);
        var recording = new TickRecording(new ArrayDeque<>(path)::poll, new ArrayDeque<>(flags)::poll);
        for (var tick = 1; tick < path.size(); tick++) {
            recording.tick();
        }
        Run run = recording.finish();

        var body = new FakeBody();
        var replay = new GhostGroup(List.of(new Ghost(run, body)));
        for (var tick = 1; tick < path.size(); tick++) {
            replay.show(tick);
        }

        var expected = IntStream.range(1, path.size()).mapToObj(tick -> new Step(path.get(tick), flags.get(tick)));
        assertEquals(expected.toList(), body.moves);
    }
}
