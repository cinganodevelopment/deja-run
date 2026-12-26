package dev.cingano.dejarun.api.platform;

import java.util.List;
import java.util.UUID;

/**
 * A player online on the server. The same player can be represented by more than one object, so players
 * are told apart by {@link #id()}.
 */
public interface Player extends CommandSender {

    /**
     * The id of the player's account, the same on every server and across name changes.
     */
    UUID id();

    /**
     * The name the player is shown with.
     */
    String name();

    /**
     * The world the player is in.
     */
    World world();

    /**
     * Where the player is standing and where they are looking.
     */
    Position position();

    /**
     * Where the player's eyes are and where they are looking.
     */
    Position eyes();

    /**
     * Moves the player to {@code position} in {@code world}, looking the way the position says.
     */
    void teleport(World world, Position position);

    /**
     * Shows {@code particles} around the given point to this player only.
     */
    void showParticles(Particles particles, double x, double y, double z);

    /**
     * Shows a speck of dust of {@code color} at the given point to this player only. {@code size} goes up
     * to 4, 1 being the size of the dust that redstone gives off.
     */
    void showDust(DyeColor color, float size, double x, double y, double z);

    /**
     * Shows {@code title} in the middle of the screen.
     */
    void showTitle(Title title);

    /**
     * Shows {@code text} just above the hotbar. Chat colors are written with the {@code §} sign.
     */
    void showActionBar(String text);

    /**
     * Plays {@code sound} where the player is, for this player only.
     */
    void playSound(Sound sound);

    /**
     * Plays {@code sound} as a piece of music, for this player only. It follows them as they move, and is as loud
     * as they set jukeboxes and note blocks in their options.
     */
    void playMusic(Sound sound);

    /**
     * Cuts off all the music the player is hearing.
     */
    void stopMusic();

    /**
     * Gets the player ready for a match: saves their inventory, game mode, effects, hunger and position,
     * then empties the inventory, protects them from damage and hunger and puts them in adventure mode, so
     * that they cannot break blocks.
     *
     * @return what was saved, to give back when the match is over
     */
    SavedState prepareForMatch();

    /**
     * Puts {@code tools} in the hotbar in place of everything the player carries, armor included.
     *
     * @return what the player carried, to give back when they no longer need the tools
     */
    SavedState holdTools(List<Tool> tools);
}
