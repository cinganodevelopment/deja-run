package dev.cingano.dejarun.lobby;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.instance.ArenaStatus;
import dev.cingano.dejarun.instance.ArenaStatus.Stage;
import dev.cingano.dejarun.match.event.Rivals;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * An arena taken by two players, from the countdown in the lobby until both have left after the match and its
 * results are saved.
 */
final class Booking {

    private final Arena arena;
    private final Rivals rivals;
    private final Set<UUID> present = new HashSet<>();
    private Stage stage = Stage.STARTING;
    private int ticksLeft;
    private boolean saved;

    Booking(Arena arena, Rivals rivals, int countdownTicks) {
        this.arena = arena;
        this.rivals = rivals;
        this.ticksLeft = countdownTicks;
        for (Player player : rivals.both()) {
            present.add(player.id());
        }
    }

    Arena arena() {
        return arena;
    }

    Rivals rivals() {
        return rivals;
    }

    Stage stage() {
        return stage;
    }

    ArenaStatus status() {
        return new ArenaStatus(stage, present.size());
    }

    int ticksLeft() {
        return ticksLeft;
    }

    void tick() {
        ticksLeft--;
    }

    void matchStarted() {
        stage = Stage.PLAYING;
    }

    void matchEnded() {
        stage = Stage.ENDING;
    }

    void resultsSaved() {
        saved = true;
    }

    boolean has(Player player) {
        return present.contains(player.id());
    }

    void leave(Player player) {
        present.remove(player.id());
    }

    boolean isOver() {
        return present.isEmpty() && saved;
    }

    Player opponent(Player player) {
        return player.id().equals(rivals.first().id()) ? rivals.second() : rivals.first();
    }
}
