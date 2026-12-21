package dev.cingano.dejarun.api.ghost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.platform.Position;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunTest {

    private static final Step START = new Step(new Position(0, 64, 0, 0, 0), false);
    private static final Step NEXT = new Step(new Position(0.2, 64, 0, 90, 10), true);

    @Test
    void stepAtGivesTheStepRecordedAtThatTick() {
        var run = new Run(List.of(START, NEXT));

        assertEquals(START, run.stepAt(0).orElseThrow());
        assertEquals(NEXT, run.stepAt(1).orElseThrow());
    }

    @Test
    void stepAtIsEmptyOnceTheRunIsOver() {
        var run = new Run(List.of(START, NEXT));

        assertTrue(run.stepAt(2).isEmpty());
    }

    @Test
    void runWithoutStepsIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Run(List.of()));
    }

    @Test
    void runKeepsItsStepsWhenTheSourceListChanges() {
        var steps = new ArrayList<>(List.of(START));
        var run = new Run(steps);

        steps.add(NEXT);

        assertEquals(List.of(START), run.steps());
    }
}
