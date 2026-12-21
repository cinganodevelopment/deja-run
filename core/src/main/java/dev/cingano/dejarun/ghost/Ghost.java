package dev.cingano.dejarun.ghost;

import dev.cingano.dejarun.api.ghost.GhostBody;
import dev.cingano.dejarun.api.ghost.Run;

final class Ghost {

    private final Run run;
    private final GhostBody body;

    Ghost(Run run, GhostBody body) {
        this.run = run;
        this.body = body;
    }

    void show(int tick) {
        run.stepAt(tick).ifPresentOrElse(body::moveTo, body::remove);
    }

    void remove() {
        body.remove();
    }
}
