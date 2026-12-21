package dev.cingano.dejarun.ghost;

import dev.cingano.dejarun.api.ghost.Ghosts;
import java.util.List;

final class GhostGroup implements Ghosts {

    private final List<Ghost> ghosts;

    GhostGroup(List<Ghost> ghosts) {
        this.ghosts = List.copyOf(ghosts);
    }

    @Override
    public void show(int tick) {
        for (Ghost ghost : ghosts) {
            ghost.show(tick);
        }
    }

    @Override
    public void remove() {
        for (Ghost ghost : ghosts) {
            ghost.remove();
        }
    }
}
