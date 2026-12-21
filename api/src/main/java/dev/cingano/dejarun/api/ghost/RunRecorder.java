package dev.cingano.dejarun.api.ghost;

import dev.cingano.dejarun.api.platform.Player;
import java.util.function.BooleanSupplier;

/**
 * Source of the runs that ghosts repeat.
 */
public interface RunRecorder {

    /**
     * Starts recording {@code runner} from the tick this is called in, which becomes tick 0 of the run.
     * {@code carriesFlag} is asked at every tick whether the runner has the flag.
     */
    Recording start(Player runner, BooleanSupplier carriesFlag);
}
