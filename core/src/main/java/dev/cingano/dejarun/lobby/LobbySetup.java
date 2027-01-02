package dev.cingano.dejarun.lobby;

import dev.cingano.dejarun.Players;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.config.GameConfig.LobbySettings;
import dev.cingano.dejarun.instance.Instance;
import java.util.function.Consumer;

/**
 * What the lobby needs from outside the game: who is online, the instance it runs in, where players arrive,
 * how they are sent to the hub, its times, and the points to win a match, for the instructions.
 */
public record LobbySetup(
        Players players,
        Instance instance,
        LobbySpawn spawn,
        Consumer<Player> toHub,
        LobbySettings settings,
        int pointsToWin) {
}
