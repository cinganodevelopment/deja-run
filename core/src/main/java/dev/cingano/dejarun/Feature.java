package dev.cingano.dejarun;

/**
 * A part of the game with its own life: it starts when the plugin is enabled and stops when it is
 * disabled, leaving nothing behind in the world.
 */
public interface Feature {

    void start();

    void stop();
}
