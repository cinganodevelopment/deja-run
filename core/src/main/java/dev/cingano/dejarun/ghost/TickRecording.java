package dev.cingano.dejarun.ghost;

import dev.cingano.dejarun.api.ghost.Recording;
import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.Position;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

final class TickRecording implements Recording {

    private final Supplier<Position> position;
    private final BooleanSupplier carriesFlag;
    private final List<Step> steps = new ArrayList<>();

    TickRecording(Supplier<Position> position, BooleanSupplier carriesFlag) {
        this.position = position;
        this.carriesFlag = carriesFlag;
        tick();
    }

    @Override
    public void tick() {
        steps.add(new Step(position.get(), carriesFlag.getAsBoolean()));
    }

    @Override
    public Run finish() {
        return new Run(steps);
    }
}
