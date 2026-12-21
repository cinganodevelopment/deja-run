package dev.cingano.dejarun.api.platform;

import java.util.Optional;

/**
 * A piece of a chat message, which can be clicked when it has a button. Chat colors are written with the
 * {@code §} sign and go on into the pieces that follow.
 */
public record ChatPart(String text, Optional<ChatButton> button) {
}
