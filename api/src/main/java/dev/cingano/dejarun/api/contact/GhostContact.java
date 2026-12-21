package dev.cingano.dejarun.api.contact;

import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.platform.Position;
import java.util.List;

/**
 * Tells when a runner touches a ghost.
 */
public interface GhostContact {

    /**
     * Whether a runner standing at {@code runner} touches one of the ghosts of {@code ghosts} at this tick of
     * the round. A ghost whose run is over touches nobody.
     */
    boolean touches(Position runner, List<Run> ghosts, int tick);
}
