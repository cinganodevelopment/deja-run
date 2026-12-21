package dev.cingano.dejarun.api.menu;

/**
 * A piece of a menu in the world.
 */
public interface Hologram {

    /**
     * Grows the piece from nothing to its size. The growth can only be seen if the piece was created at least
     * a tick before.
     */
    void appear();

    /**
     * Takes the piece out of the world.
     */
    void remove();
}
