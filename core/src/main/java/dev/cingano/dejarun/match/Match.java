package dev.cingano.dejarun.match;

import static dev.cingano.dejarun.clock.GameClock.TICKS_PER_SECOND;

import dev.cingano.dejarun.api.arena.Arena;
import dev.cingano.dejarun.api.flag.Flag;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.match.event.MatchStarted;
import dev.cingano.dejarun.match.event.PointScored;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.match.event.RoundDrawn;
import java.util.function.Consumer;

/**
 * A match between two players in an arena, round after round until one of them has the points to win.
 */
public final class Match {

    private final Arena arena;
    private final Rivals rivals;
    private final Runner first;
    private final Runner second;
    private final MatchSetup setup;
    private final Consumer<Match> onEnd;
    private Round round;
    private int rounds;
    private int ticks;

    private Match(Arena arena, Rivals rivals, Runner first, Runner second, MatchSetup setup, Consumer<Match> onEnd) {
        this.arena = arena;
        this.rivals = rivals;
        this.first = first;
        this.second = second;
        this.setup = setup;
        this.onEnd = onEnd;
    }

    /**
     * Places the flags, gets the players ready and starts the countdown of the first round. {@code onEnd}
     * is called once the match is over and its players are back where they were.
     */
    public static Match begin(Arena arena, Rivals rivals, MatchSetup setup, Consumer<Match> onEnd) {
        var config = setup.config();
        Flag firstFlag = setup.flags().place(arena.world(), arena.first().spawn(), config.firstFlag());
        Flag secondFlag = setup.flags().place(arena.world(), arena.second().spawn(), config.secondFlag());
        var match = new Match(
                arena,
                rivals,
                Runner.enter(rivals.first(), arena.world(), arena.first(), firstFlag, secondFlag),
                Runner.enter(rivals.second(), arena.world(), arena.second(), secondFlag, firstFlag),
                setup,
                onEnd);
        setup.events().publish(new MatchStarted(rivals, arena.displayName(), config.pointsToWin()));
        match.nextRound(config.round().countdownTicks());
        return match;
    }

    public Rivals rivals() {
        return rivals;
    }

    public void tick() {
        ticks++;
        round.tick().ifPresent(this::roundOver);
    }

    /**
     * Ends the match because {@code leaver} left it: the other player wins.
     */
    public void forfeit(Player leaver) {
        end(leaver.id().equals(first.player().id()) ? second : first, true);
    }

    /**
     * Ends the match without a winner, as when the server stops.
     */
    public void cancel() {
        close();
    }

    private void nextRound(int wait) {
        rounds++;
        round = Round.prepare(rounds, first, second, wait, setup);
    }

    private void roundOver(Outcome outcome) {
        round.finish();
        switch (outcome) {
            case Outcome.Point(Runner scorer) -> scored(scorer);
            case Outcome.Draw(boolean timeUp) -> setup.events().publish(new RoundDrawn(rivals, timeUp));
        }
        int pointsToWin = setup.config().pointsToWin();
        if (first.points() >= pointsToWin) {
            end(first, false);
        } else if (second.points() >= pointsToWin) {
            end(second, false);
        } else {
            var times = setup.config().round();
            nextRound(times.pauseTicks() + times.countdownTicks());
        }
    }

    private void scored(Runner scorer) {
        scorer.scorePoint();
        Runner opponent = scorer == first ? second : first;
        setup.events().publish(new PointScored(scorer.player(), opponent.player(), scorer.points(), opponent.points()));
    }

    private void end(Runner winner, boolean forfeit) {
        Runner loser = winner == first ? second : first;
        close();
        setup.events().publish(new MatchEnded(
                arena,
                winner.player(),
                loser.player(),
                winner.points(),
                loser.points(),
                ticks / TICKS_PER_SECOND,
                forfeit));
        onEnd.accept(this);
    }

    private void close() {
        round.stop();
        first.flag().remove();
        second.flag().remove();
        first.leave();
        second.leave();
    }
}
