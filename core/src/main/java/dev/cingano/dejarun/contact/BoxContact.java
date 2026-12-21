package dev.cingano.dejarun.contact;

import dev.cingano.dejarun.api.contact.GhostContact;
import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.config.GameConfig.ContactBox;
import java.util.List;
import java.util.Optional;

/**
 * A runner touches a ghost when the boxes they take up overlap. Both boxes are as big as {@code box}, with
 * the position at the middle of the bottom face.
 */
public final class BoxContact implements GhostContact {

    private final ContactBox box;

    public BoxContact(ContactBox box) {
        this.box = box;
    }

    @Override
    public boolean touches(Position runner, List<Run> ghosts, int tick) {
        for (Run ghost : ghosts) {
            Optional<Step> step = ghost.stepAt(tick);
            if (step.isPresent() && overlaps(runner, step.get().position())) {
                return true;
            }
        }
        return false;
    }

    private boolean overlaps(Position runner, Position ghost) {
        return Math.abs(runner.x() - ghost.x()) < box.width()
                && Math.abs(runner.z() - ghost.z()) < box.width()
                && Math.abs(runner.y() - ghost.y()) < box.height();
    }
}
