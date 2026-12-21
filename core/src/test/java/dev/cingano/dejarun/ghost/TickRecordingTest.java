package dev.cingano.dejarun.ghost;

import static dev.cingano.dejarun.ghost.Positions.at;
import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.Position;
import java.util.ArrayDeque;
import java.util.List;
import org.junit.jupiter.api.Test;

class TickRecordingTest {

    @Test
    void startsWithTheStepOfTheFirstTick() {
        var recording = new TickRecording(() -> at(5), () -> false);

        assertEquals(List.of(new Step(at(5), false)), recording.finish().steps());
    }

    @Test
    void addsOnePositionPerTickInOrder() {
        var positions = new ArrayDeque<>(List.of(at(0), at(0.3), at(0.3), at(0.7)));
        var recording = new TickRecording(positions::poll, () -> false);

        recording.tick();
        recording.tick();
        recording.tick();

        assertEquals(List.of(at(0), at(0.3), at(0.3), at(0.7)), positions(recording.finish()));
    }

    @Test
    void recordsWhetherTheRunnerCarriesTheFlagAtEachTick() {
        var flags = new ArrayDeque<>(List.of(false, true, true, false));
        var recording = new TickRecording(() -> at(0), flags::poll);

        recording.tick();
        recording.tick();
        recording.tick();

        assertEquals(List.of(false, true, true, false), flags(recording.finish()));
    }

    private static List<Position> positions(Run run) {
        return run.steps().stream().map(Step::position).toList();
    }

    private static List<Boolean> flags(Run run) {
        return run.steps().stream().map(Step::carriesFlag).toList();
    }
}
