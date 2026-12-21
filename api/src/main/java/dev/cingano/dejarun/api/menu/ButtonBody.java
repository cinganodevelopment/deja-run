package dev.cingano.dejarun.api.menu;

/**
 * What the viewer sees of a menu button.
 */
public interface ButtonBody extends Hologram {

    /**
     * Makes the button stand out while the viewer points at it, or brings it back as it was.
     */
    void highlight(boolean pointed);
}
