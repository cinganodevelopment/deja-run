package dev.cingano.dejarun.sidebar;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.match.event.Rivals;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What the sidebars of a match tell, followed from the events of the match.
 */
final class MatchStatus {

    private final Rivals rivals;
    private final String arena;
    private final int pointsToWin;
    private final Set<UUID> carriers = new HashSet<>();
    private Phase phase = Phase.COUNTDOWN;
    private int round;
    private int seconds;
    private int ghosts;
    private int firstPoints;
    private int secondPoints;

    MatchStatus(Rivals rivals, String arena, int pointsToWin) {
        this.rivals = rivals;
        this.arena = arena;
        this.pointsToWin = pointsToWin;
    }

    Rivals rivals() {
        return rivals;
    }

    Phase phase() {
        return phase;
    }

    /**
     * The countdown before {@code round}: the flags are in their bases, {@code ghosts} wait for each player in
     * the corridor and the whole {@code seconds} of the round are still to go.
     */
    void countdown(int round, int ghosts, int seconds) {
        phase = Phase.COUNTDOWN;
        this.round = round;
        this.ghosts = ghosts;
        this.seconds = seconds;
        carriers.clear();
    }

    /**
     * A second of the round went by, with {@code secondsLeft} still to go.
     */
    void clock(int secondsLeft) {
        phase = Phase.ROUND;
        seconds = secondsLeft;
    }

    void flagTaken(Player runner) {
        carriers.add(runner.id());
    }

    void flagLost(Player runner) {
        carriers.remove(runner.id());
    }

    void scored(Player scorer, int scorerPoints, int opponentPoints) {
        firstPoints = isFirst(scorer) ? scorerPoints : opponentPoints;
        secondPoints = isFirst(scorer) ? opponentPoints : scorerPoints;
        roundOver();
    }

    /**
     * The round ended and the flags went back to their bases, until the countdown of the next one.
     */
    void roundOver() {
        phase = Phase.PAUSE;
        carriers.clear();
    }

    /**
     * The numbers and names of the match as {@code viewer} sees them, by the name of their placeholder.
     */
    Map<String, Object> values(Player viewer) {
        boolean first = isFirst(viewer);
        return Map.ofEntries(
                Map.entry("arena", arena),
                Map.entry("round", round),
                Map.entry("seconds", seconds),
                Map.entry("ghosts", ghosts),
                Map.entry("points-to-win", pointsToWin),
                Map.entry("first", rivals.first().name()),
                Map.entry("second", rivals.second().name()),
                Map.entry("first-points", firstPoints),
                Map.entry("second-points", secondPoints),
                Map.entry("player", viewer.name()),
                Map.entry("opponent", opponent(viewer).name()),
                Map.entry("points", first ? firstPoints : secondPoints),
                Map.entry("opponent-points", first ? secondPoints : firstPoints));
    }

    /**
     * The placeholders filled with a text of {@code messages.yml}, and which text, as {@code viewer} sees the
     * match: the color of each side, where the flag of the viewer is and what they have to do.
     */
    Map<String, Message> texts(Player viewer) {
        Player opponent = opponent(viewer);
        return Map.of(
                "color", color(viewer),
                "opponent-color", color(opponent),
                "flag", carriers.contains(opponent.id()) ? Message.SIDEBAR_FLAG_STOLEN : Message.SIDEBAR_FLAG_HOME,
                "goal", carriers.contains(viewer.id()) ? Message.SIDEBAR_GOAL_BRING : Message.SIDEBAR_GOAL_TAKE);
    }

    private boolean isFirst(Player player) {
        return player.id().equals(rivals.first().id());
    }

    private Player opponent(Player player) {
        return isFirst(player) ? rivals.second() : rivals.first();
    }

    private Message color(Player player) {
        return isFirst(player) ? Message.SIDEBAR_FIRST_COLOR : Message.SIDEBAR_SECOND_COLOR;
    }
}
