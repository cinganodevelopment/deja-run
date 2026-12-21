package dev.cingano.dejarun.ghost.trail;

import dev.cingano.dejarun.api.ghost.GhostBody;
import dev.cingano.dejarun.api.ghost.Step;
import dev.cingano.dejarun.api.platform.Particles;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;

final class TrailBody implements GhostBody {

    // Half the height of a player, so that the particles cover the ghost from its feet to its head.
    static final double HALF_HEIGHT = 0.9;

    private final GhostBody body;
    private final Player viewer;
    private final Particles particles;

    TrailBody(GhostBody body, Player viewer, Particles particles) {
        this.body = body;
        this.viewer = viewer;
        this.particles = particles;
    }

    @Override
    public void moveTo(Step step) {
        body.moveTo(step);
        Position position = step.position();
        viewer.showParticles(particles, position.x(), position.y() + HALF_HEIGHT, position.z());
    }

    @Override
    public void remove() {
        body.remove();
    }
}
