package dev.cingano.dejarun.api.platform;

/**
 * What a piece of a chat message does when clicked: it runs {@code command}, such as
 * {@code /dejarun arena lista}, or writes it in the chat box for the player to complete and send. Pointing at
 * the piece shows {@code hover}, with chat colors written with the {@code §} sign.
 */
public record ChatButton(Action action, String command, String hover) {

    /**
     * Whether clicking runs the command or only writes it in the chat box.
     */
    public enum Action {
        RUN,
        SUGGEST
    }
}
