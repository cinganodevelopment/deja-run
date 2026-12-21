package dev.cingano.dejarun.ghost;

import dev.cingano.dejarun.api.ghost.Recording;
import dev.cingano.dejarun.api.ghost.RunRecorder;
import dev.cingano.dejarun.api.platform.Player;
import java.util.function.BooleanSupplier;

public final class PlayerRecorder implements RunRecorder {

    @Override
    public Recording start(Player runner, BooleanSupplier carriesFlag) {
        return new TickRecording(runner::position, carriesFlag);
    }
}
