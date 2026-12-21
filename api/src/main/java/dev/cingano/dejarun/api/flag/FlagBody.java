package dev.cingano.dejarun.api.flag;

import dev.cingano.dejarun.api.platform.Player;

/**
 * What players see of a flag.
 */
public interface FlagBody {

    /**
     * Shows the flag on {@code carrier} and no longer in its base.
     */
    void carry(Player carrier);

    /**
     * Shows the flag in its base again, taking it from whoever was carrying it.
     */
    void standAtBase();

    /**
     * Takes the flag out of the world, also from whoever carries it.
     */
    void remove();
}
