package dev.cingano.dejarun.lobby;

import dev.cingano.dejarun.api.arena.Arenas;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.instance.ArenaStatus;
import dev.cingano.dejarun.instance.ArenaStatus.Stage;
import dev.cingano.dejarun.match.event.Rivals;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The arenas taken by the players of the lobby. An arena stays taken after its match until both players have
 * left and its results are saved, so that whoever manages the instance never finds two matches in the same arena
 * and never closes one whose results could still be lost.
 */
final class Bookings {

    private final Arenas arenas;
    private final int countdownTicks;
    private final List<Booking> bookings = new ArrayList<>();

    Bookings(Arenas arenas, int countdownTicks) {
        this.arenas = arenas;
        this.countdownTicks = countdownTicks;
    }

    /**
     * Takes a free arena for {@code rivals} and starts their countdown, or gives nothing if every arena is
     * taken.
     */
    Optional<Booking> book(Rivals rivals) {
        Optional<Booking> booking = arenas.reserve().map(arena -> new Booking(arena, rivals, countdownTicks));
        booking.ifPresent(bookings::add);
        return booking;
    }

    /**
     * Stops the countdown {@code player} is in, if any, and frees its arena.
     *
     * @return the opponent left without a match
     */
    Optional<Player> cancel(Player player) {
        for (Booking booking : starting()) {
            if (booking.has(player)) {
                bookings.remove(booking);
                arenas.release(booking.arena());
                return Optional.of(booking.opponent(player));
            }
        }
        return Optional.empty();
    }

    void matchEnded(Player winner) {
        for (Booking booking : bookings) {
            if (booking.has(winner)) {
                booking.matchEnded();
            }
        }
    }

    void leave(Player player) {
        for (Booking booking : bookings) {
            booking.leave(player);
        }
    }

    void resultsSaved(String arena) {
        for (Booking booking : bookings) {
            if (booking.arena().name().equals(arena)) {
                booking.resultsSaved();
            }
        }
    }

    void releaseOver() {
        for (Booking booking : List.copyOf(bookings)) {
            if (booking.isOver()) {
                bookings.remove(booking);
                arenas.release(booking.arena());
            }
        }
    }

    void clear() {
        bookings.clear();
    }

    List<Booking> starting() {
        return bookings.stream().filter(booking -> booking.stage() == Stage.STARTING).toList();
    }

    int playing() {
        return Math.toIntExact(bookings.stream().filter(booking -> booking.stage() == Stage.PLAYING).count());
    }

    boolean hasRoom() {
        return !arenas.free().isEmpty();
    }

    /**
     * What every open arena is being used for, by name. The first free arena is the one where whoever is
     * {@code waiting} is going to play. When the instance is {@code draining} the free ones are closed.
     */
    Map<String, ArenaStatus> statuses(int waiting, boolean draining) {
        var statuses = new TreeMap<String, ArenaStatus>();
        List<String> free = draining ? List.of() : arenas.free();
        for (String arena : free) {
            statuses.put(arena, new ArenaStatus(Stage.WAITING, 0));
        }
        if (waiting > 0 && !free.isEmpty()) {
            statuses.put(free.getFirst(), new ArenaStatus(Stage.WAITING, 1));
        }
        for (Booking booking : bookings) {
            statuses.put(booking.arena().name(), booking.status());
        }
        return statuses;
    }
}
