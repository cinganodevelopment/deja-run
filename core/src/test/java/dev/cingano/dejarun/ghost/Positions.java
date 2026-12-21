package dev.cingano.dejarun.ghost;

import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.Position;
import java.util.stream.IntStream;

final class Positions {

    private Positions() {
    }

    static Position at(double x) {
        return new Position(x, 64, 0, 0, 0);
    }

    static Step step(double x) {
        return new Step(at(x), false);
    }

    static Run straightRun(int ticks, double blocksPerTick) {
        return new Run(IntStream.range(0, ticks).mapToObj(tick -> step(tick * blocksPerTick)).toList());
    }
}
