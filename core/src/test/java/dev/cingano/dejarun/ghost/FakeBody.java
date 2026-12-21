package dev.cingano.dejarun.ghost;

import dev.cingano.dejarun.api.ghost.GhostBody;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.Position;
import java.util.ArrayList;
import java.util.List;

final class FakeBody implements GhostBody {

    final List<Step> moves = new ArrayList<>();
    boolean removed;

    @Override
    public void moveTo(Step step) {
        moves.add(step);
    }

    @Override
    public void remove() {
        removed = true;
    }

    Position position() {
        return moves.getLast().position();
    }
}
