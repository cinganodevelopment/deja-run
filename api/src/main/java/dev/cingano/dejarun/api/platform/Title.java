package dev.cingano.dejarun.api.platform;

/**
 * A title with its subtitle, and how many ticks it takes to appear, how long it stays and how long it
 * takes to fade out. Either text can be empty.
 */
public record Title(String title, String subtitle, int fadeIn, int stay, int fadeOut) {
}
