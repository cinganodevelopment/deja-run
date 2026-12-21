package dev.cingano.dejarun.api.menu;

import java.util.UUID;

/**
 * What a menu button shows above its label: a Minecraft item or the head of a player.
 */
public sealed interface Icon {

    /**
     * A Minecraft item by its name, such as {@code CLOCK}.
     */
    record Item(String material) implements Icon {
    }

    /**
     * The head of the player whose account has the id {@code owner}, with their skin.
     */
    record Head(UUID owner) implements Icon {
    }
}
