package dev.cingano.dejarun.match;

import static dev.cingano.dejarun.clock.GameClock.TICKS_PER_SECOND;

import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.flag.Flag;
import dev.cingano.dejarun.api.ghost.Ghosts;
import dev.cingano.dejarun.api.ghost.Recording;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.match.event.CountdownTicked;
import dev.cingano.dejarun.match.event.FlagTaken;
import dev.cingano.dejarun.match.event.GhostTouched;
import dev.cingano.dejarun.match.event.Rivals;
import dev.cingano.dejarun.match.event.RoundClockTicked;
import dev.cingano.dejarun.match.event.RoundStarted;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * One round: the wait before it with the runners held at their bases, then the race, from the start
 * signal to the first delivery or the end of the time.
 */
final class Round {

    private final int number;
    private final Runner first;
    private final Runner second;
    private final Ghosts firstGhosts;
    private final Ghosts secondGhosts;
    private final MatchSetup setup;
    private final Rivals rivals;
    private final Map<Runner, Recording> recordings = new LinkedHashMap<>();
    private int wait;
    private int tick;

    private Round(
            int number,
            Runner first,
            Runner second,
            Ghosts firstGhosts,
            Ghosts secondGhosts,
            int wait,
            MatchSetup setup) {
        this.number = number;
        this.first = first;
        this.second = second;
        this.firstGhosts = firstGhosts;
        this.secondGhosts = secondGhosts;
        this.wait = wait;
        this.setup = setup;
        this.rivals = new Rivals(first.player(), second.player());
    }

    /**
     * Sends the runners to their bases and spawns the ghosts of the earlier rounds, which wait at the start
     * of their runs. The race starts after {@code wait} ticks, the last of which are the countdown.
     */
    static Round prepare(int number, Runner first, Runner second, int wait, MatchSetup setup) {
        first.sendHome();
        second.sendHome();
        var spawner = setup.spawner();
        Ghosts firstGhosts = spawner.spawn(
                first.world(),
                second.runs(),
                Side.SECOND,
                first.player(),
                first.flag().color());
        Ghosts secondGhosts = spawner.spawn(
                second.world(),
                first.runs(),
                Side.FIRST,
                second.player(),
                second.flag().color());
        return new Round(number, first, second, firstGhosts, secondGhosts, wait, setup);
    }

    /**
     * Moves the round on by one tick. Empty while the round goes on, then how it ended.
     */
    Optional<Outcome> tick() {
        if (wait > 0) {
            countDown();
            return Optional.empty();
        }
        tick++;
        for (Recording recording : recordings.values()) {
            recording.tick();
        }
        firstGhosts.show(tick);
        secondGhosts.show(tick);
        boolean firstDelivered = move(first, second);
        boolean secondDelivered = move(second, first);
        if (tick % TICKS_PER_SECOND == 0) {
            publishClock();
        }
        return outcome(firstDelivered, secondDelivered);
    }

    /**
     * Keeps the runs of the round for the ghosts of the next ones and puts the flags back in their bases.
     */
    void finish() {
        first.addRun(recordings.get(first).finish());
        second.addRun(recordings.get(second).finish());
        first.target().returnToBase();
        second.target().returnToBase();
        stop();
    }

    void stop() {
        firstGhosts.remove();
        secondGhosts.remove();
    }

    private void countDown() {
        if (wait <= setup.config().round().countdownTicks() && wait % TICKS_PER_SECOND == 0) {
            int seconds = wait / TICKS_PER_SECOND;
            setup.events().publish(new CountdownTicked(rivals, number, seconds, second.runs().size()));
        }
        first.holdAtHome();
        second.holdAtHome();
        wait--;
        if (wait == 0) {
            begin();
        }
    }

    private void begin() {
        recordings.put(first, setup.recorder().start(first.player(), first.target()::isCarried));
        recordings.put(second, setup.recorder().start(second.player(), second.target()::isCarried));
        setup.events().publish(new RoundStarted(rivals, number, second.runs().size()));
        publishClock();
    }

    /**
     * Applies the rules to where {@code runner} is now: a ghost of the opponent sends them back, the base of
     * the opponent gives them the flag, their own base takes the delivery.
     *
     * @return whether the runner delivered the flag in this tick
     */
    private boolean move(Runner runner, Runner opponent) {
        Position position = runner.player().position();
        Flag flag = runner.target();
        boolean safe = runner.base().contains(position) || opponent.base().contains(position);
        if (!safe && setup.contact().touches(position, opponent.runs(), tick)) {
            boolean flagLost = flag.isCarried();
            flag.returnToBase();
            runner.sendHome();
            setup.events().publish(new GhostTouched(runner.player(), opponent.player(), flagLost));
            return false;
        }
        if (!flag.isCarried() && opponent.base().contains(position)) {
            flag.take(runner.player());
            setup.events().publish(new FlagTaken(runner.player(), opponent.player()));
            return false;
        }
        return flag.isCarried() && runner.base().contains(position);
    }

    private Optional<Outcome> outcome(boolean firstDelivered, boolean secondDelivered) {
        if (firstDelivered && secondDelivered) {
            return Optional.of(new Outcome.Draw(false));
        }
        if (firstDelivered) {
            return Optional.of(new Outcome.Point(first));
        }
        if (secondDelivered) {
            return Optional.of(new Outcome.Point(second));
        }
        if (tick >= setup.config().round().maxTicks()) {
            return Optional.of(new Outcome.Draw(true));
        }
        return Optional.empty();
    }

    private void publishClock() {
        int ticksLeft = setup.config().round().maxTicks() - tick;
        int seconds = (ticksLeft + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
        setup.events().publish(new RoundClockTicked(rivals, first.points(), second.points(), seconds));
    }
}
