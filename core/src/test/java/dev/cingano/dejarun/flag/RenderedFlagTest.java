package dev.cingano.dejarun.flag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.cingano.dejarun.api.flag.Flag;
import dev.cingano.dejarun.api.flag.FlagBody;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.fake.FakeFlagRenderer;
import dev.cingano.dejarun.fake.FakePlayer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RenderedFlagTest {

    private final List<String> shown = new ArrayList<>();
    private final Flag flag = new RenderedFlagPlacer(new FakeFlagRenderer(color -> new RecordedBody()))
            .place(FakePlayer.WORLD, new Position(0, 64, 0, 0, 0), DyeColor.ORANGE);
    private final FakePlayer carrier = new FakePlayer("Carrier");

    @Test
    void flagStartsInItsBase() {
        assertFalse(flag.isCarried());
        assertEquals(DyeColor.ORANGE, flag.color());
    }

    @Test
    void takenFlagIsShownOnTheCarrier() {
        flag.take(carrier);

        assertTrue(flag.isCarried());
        assertEquals(List.of("carried by Carrier"), shown);
    }

    @Test
    void returnedFlagStandsInItsBaseAgain() {
        flag.take(carrier);

        flag.returnToBase();

        assertFalse(flag.isCarried());
        assertEquals(List.of("carried by Carrier", "at base"), shown);
    }

    @Test
    void flagAlreadyInItsBaseIsNotShownAgain() {
        flag.returnToBase();

        assertEquals(List.of(), shown);
    }

    private final class RecordedBody implements FlagBody {

        @Override
        public void carry(Player carrier) {
            shown.add("carried by " + carrier.name());
        }

        @Override
        public void standAtBase() {
            shown.add("at base");
        }

        @Override
        public void remove() {
            shown.add("removed");
        }
    }
}
