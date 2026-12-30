package dev.cingano.dejarun.fake;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.arena.Base;
import dev.cingano.dejarun.api.platform.Position;

public final class TestArenas {

    private TestArenas() {
    }

    public static Arena corridor(String name) {
        return new Arena(
                name,
                name,
                FakePlayer.WORLD,
                new Base(new Position(0, 64, 0, 0, 0), 2),
                new Base(new Position(30, 64, 0, 0, 0), 2));
    }
}
