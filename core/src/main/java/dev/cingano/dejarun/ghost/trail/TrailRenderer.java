package dev.cingano.dejarun.ghost.trail;

import dev.cingano.dejarun.api.ghost.GhostBody;
import dev.cingano.dejarun.api.ghost.GhostLook;
import dev.cingano.dejarun.api.ghost.GhostRenderer;
import dev.cingano.dejarun.api.platform.Particles;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.config.EffectsConfig.GhostTrail;

/**
 * Adds a trail of particles to the ghosts of another renderer. Only the viewer sees it, and it gets
 * thinner as the run of the ghost gets older.
 */
public final class TrailRenderer implements GhostRenderer {

    private final GhostRenderer renderer;
    private final GhostTrail trail;

    public TrailRenderer(GhostRenderer renderer, GhostTrail trail) {
        this.renderer = renderer;
        this.trail = trail;
    }

    @Override
    public GhostBody spawn(World world, Position position, GhostLook look) {
        var particles = new Particles(
                trail.particle(),
                trail.countForAge(look.age()),
                trail.spread(),
                TrailBody.HALF_HEIGHT / 2,
                trail.spread(),
                trail.speed());
        return new TrailBody(renderer.spawn(world, position, look), look.viewer(), particles);
    }
}
