package dev.cingano.dejarun.ghost;

import static dev.cingano.dejarun.ghost.Positions.at;
import static dev.cingano.dejarun.ghost.Positions.straightRun;
import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.ghost.GhostLook;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.fake.FakePlayer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RenderedGhostSpawnerTest {

    private final List<Position> spawnedAt = new ArrayList<>();
    private final List<GhostLook> looks = new ArrayList<>();
    private final RenderedGhostSpawner spawner = new RenderedGhostSpawner(
            (world, position, look) -> spawn(position, look));
    private final FakePlayer viewer = new FakePlayer();

    @Test
    void everyGhostStartsAtTheFirstPositionOfItsRun() {
        var runs = List.of(straightRun(5, 0.1), straightRun(5, 0.2));

        spawner.spawn(FakePlayer.WORLD, runs, Side.SECOND, viewer, DyeColor.ORANGE);

        assertEquals(List.of(at(0), at(0)), spawnedAt);
    }

    @Test
    void everyGhostIsShownAsRunByTheSideWithItsAgeInRoundsAndTheLastAtZero() {
        var runs = List.of(straightRun(5, 0.1), straightRun(5, 0.2), straightRun(5, 0.3));

        spawner.spawn(FakePlayer.WORLD, runs, Side.SECOND, viewer, DyeColor.ORANGE);

        var expected = List.of(
                new GhostLook(viewer, Side.SECOND, 2, DyeColor.ORANGE),
                new GhostLook(viewer, Side.SECOND, 1, DyeColor.ORANGE),
                new GhostLook(viewer, Side.SECOND, 0, DyeColor.ORANGE));
        assertEquals(expected, looks);
    }

    private FakeBody spawn(Position position, GhostLook look) {
        spawnedAt.add(position);
        looks.add(look);
        return new FakeBody();
    }
}
