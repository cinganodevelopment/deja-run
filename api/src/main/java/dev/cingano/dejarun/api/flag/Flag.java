package dev.cingano.dejarun.api.flag;

import dev.cingano.dejarun.api.platform.DyeColor;
import dev.cingano.dejarun.api.platform.Player;

/**
 * The flag of a base, standing there until the opponent takes it.
 */
public interface Flag {

    /**
     * The color of the flag.
     */
    DyeColor color();

    /**
     * Whether someone has taken the flag from its base.
     */
    boolean isCarried();

    /**
     * Gives the flag to {@code carrier}, who takes it away from its base.
     */
    void take(Player carrier);

    /**
     * Puts the flag back in its base, taking it from whoever carries it. Does nothing if it is already there.
     */
    void returnToBase();

    /**
     * Takes the flag out of the world, also from whoever carries it.
     */
    void remove();
}
