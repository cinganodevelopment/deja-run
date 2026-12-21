package dev.cingano.dejarun.api.ghost;

import dev.cingano.dejarun.api.platform.Position;

/**
 * Where a runner was at one tick of their run, and whether they were carrying the flag.
 */
public record Step(Position position, boolean carriesFlag) {
}
