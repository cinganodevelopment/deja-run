package dev.cingano.dejarun.lobby;

import dev.cingano.dejarun.api.platform.Player;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The players on their way to the hub. Each is sent there after a delay, and the proxy then has some time to
 * move them.
 */
final class Departures {

    private final Consumer<Player> toHub;
    private final int timeoutTicks;
    private final Map<UUID, Departure> leaving = new LinkedHashMap<>();
    private int now;

    Departures(Consumer<Player> toHub, int timeoutTicks) {
        this.toHub = toHub;
        this.timeoutTicks = timeoutTicks;
    }

    /**
     * Sends {@code player} to the hub in {@code delayTicks}, in place of the departure they already had, if any.
     */
    void add(Player player, int delayTicks) {
        leaving.put(player.id(), new Departure(player, now + delayTicks));
    }

    void remove(Player player) {
        leaving.remove(player.id());
    }

    void clear() {
        leaving.clear();
    }

    /**
     * Moves the departures on by one tick.
     *
     * @return the players who are still here after the time the proxy had to move them
     */
    List<Player> tick() {
        var stranded = new ArrayList<Player>();
        Iterator<Departure> departures = leaving.values().iterator();
        while (departures.hasNext()) {
            Departure departure = departures.next();
            if (now == departure.at()) {
                toHub.accept(departure.player());
            } else if (now >= departure.at() + timeoutTicks) {
                departures.remove();
                stranded.add(departure.player());
            }
        }
        now++;
        return stranded;
    }

    private record Departure(Player player, int at) {
    }
}
