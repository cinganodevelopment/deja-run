package dev.cingano.dejarun.flag;

import dev.cingano.dejarun.api.flag.Flag;
import dev.cingano.dejarun.api.flag.FlagBody;
import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;

final class RenderedFlag implements Flag {

    private final FlagBody body;
    private final DyeColor color;
    private boolean carried;

    RenderedFlag(FlagBody body, DyeColor color) {
        this.body = body;
        this.color = color;
    }

    @Override
    public DyeColor color() {
        return color;
    }

    @Override
    public boolean isCarried() {
        return carried;
    }

    @Override
    public void take(Player carrier) {
        carried = true;
        body.carry(carrier);
    }

    @Override
    public void returnToBase() {
        if (carried) {
            carried = false;
            body.standAtBase();
        }
    }

    @Override
    public void remove() {
        body.remove();
    }
}
