package dev.cingano.dejarun.arena.editor;

import static dev.cingano.dejarun.clock.GameClock.TICKS_PER_SECOND;

import dev.cingano.dejarun.api.arena.Base;
import dev.cingano.dejarun.api.arena.Side;
import dev.cingano.dejarun.api.flag.Flag;
import dev.cingano.dejarun.api.ghost.Ghosts;
import dev.cingano.dejarun.api.ghost.Recording;
import dev.cingano.dejarun.api.ghost.Run;
import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.api.platform.Position;
import dev.cingano.dejarun.api.platform.World;
import dev.cingano.dejarun.config.ArenaConfig;
import dev.cingano.dejarun.config.GameConfig.Range;
import dev.cingano.dejarun.config.Message;
import dev.cingano.dejarun.config.SoundCue;
import dev.cingano.dejarun.message.Messages;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A run the administrator tries in the arena being prepared, like a round with no ghosts and no opponent:
 * after the countdown, from the first base to the flag of the second and back, timed, then shown again as a
 * ghost.
 */
final class TestRun {

    private static final int TICKS_PER_TENTH = TICKS_PER_SECOND / 10;

    private final Player admin;
    private final World world;
    private final Base start;
    private final Base goal;
    private final Flag flag;
    private final EditorSetup setup;
    private final Messages messages;
    private int wait;
    private int tick;
    private Recording recording;
    private Ghosts replay;
    private int replayLength;
    private int replayed;

    private TestRun(Player admin, World world, Base start, Base goal, Flag flag, EditorSetup setup) {
        this.admin = admin;
        this.world = world;
        this.start = start;
        this.goal = goal;
        this.flag = flag;
        this.setup = setup;
        this.messages = setup.messages();
        this.wait = setup.config().round().countdownTicks();
    }

    /**
     * Sends {@code admin} to the first base of {@code arena}, which has both, to wait for the start.
     * {@code flag} is the flag shown on the second base.
     */
    static TestRun start(Player admin, World world, ArenaConfig arena, Flag flag, EditorSetup setup) {
        double radius = setup.config().baseRadius();
        var start = new Base(arena.first().orElseThrow(), radius);
        var goal = new Base(arena.second().orElseThrow(), radius);
        admin.teleport(world, start.spawn());
        return new TestRun(admin, world, start, goal, flag, setup);
    }

    /**
     * Moves the test run on by one tick.
     *
     * @return whether it is over, ghost included
     */
    boolean tick() {
        if (wait > 0) {
            countDown();
            return false;
        }
        if (replay != null) {
            return showReplay();
        }
        return race();
    }

    void stop() {
        flag.returnToBase();
        if (replay != null) {
            replay.remove();
        }
    }

    private void countDown() {
        if (wait % TICKS_PER_SECOND == 0) {
            var values = Map.of("seconds", wait / TICKS_PER_SECOND);
            messages.title(admin, Message.TEST_RUN_COUNTDOWN_TITLE, Message.TEST_RUN_COUNTDOWN_SUBTITLE, values);
            play(SoundCue.COUNTDOWN);
        }
        holdAtStart();
        wait--;
        if (wait == 0) {
            recording = setup.recorder().start(admin, flag::isCarried);
            messages.title(admin, Message.TEST_RUN_GO_TITLE, Message.TEST_RUN_GO_SUBTITLE, Map.of());
            play(SoundCue.ROUND_START);
        }
    }

    private boolean race() {
        tick++;
        recording.tick();
        Position here = admin.position();
        if (!flag.isCarried() && goal.contains(here)) {
            flag.take(admin);
            messages.subtitle(admin, Message.TEST_RUN_FLAG_TAKEN, Map.of());
            play(SoundCue.FLAG_TAKEN);
        } else if (flag.isCarried() && start.contains(here)) {
            finish();
            return false;
        } else if (tick >= setup.config().round().maxTicks()) {
            flag.returnToBase();
            messages.send(admin, Message.TEST_RUN_TIME_UP);
            return true;
        }
        messages.actionBar(admin, Message.TEST_RUN_CLOCK, time());
        return false;
    }

    /**
     * Tells how long the run took against how long a round is expected to last, and sends its ghost off.
     */
    private void finish() {
        Run run = recording.finish();
        flag.returnToBase();
        Range expected = setup.config().editor().roundTicks();
        Message verdict = Message.TEST_RUN_ON_TIME;
        if (tick < expected.min()) {
            verdict = Message.TEST_RUN_FAST;
        } else if (tick > expected.max()) {
            verdict = Message.TEST_RUN_SLOW;
        }
        var values = new HashMap<String, Object>(time());
        values.put("min", expected.min() / TICKS_PER_SECOND);
        values.put("max", expected.max() / TICKS_PER_SECOND);
        messages.title(admin, Message.TEST_RUN_FINISHED_TITLE, verdict, values);
        play(SoundCue.TEST_RUN_FINISHED);
        messages.send(admin, Message.TEST_RUN_REPLAY);
        replay = setup.spawner().spawn(world, List.of(run), Side.FIRST, admin, flag.color());
        replayLength = run.steps().size();
    }

    private boolean showReplay() {
        replayed++;
        replay.show(replayed);
        if (replayed < replayLength) {
            return false;
        }
        replay.remove();
        return true;
    }

    private void holdAtStart() {
        Position here = admin.position();
        Position spawn = start.spawn();
        if (here.x() != spawn.x() || here.z() != spawn.z()) {
            admin.teleport(world, new Position(spawn.x(), spawn.y(), spawn.z(), here.yaw(), here.pitch()));
        }
    }

    private Map<String, Integer> time() {
        return Map.of("seconds", tick / TICKS_PER_SECOND, "tenths", tick % TICKS_PER_SECOND / TICKS_PER_TENTH);
    }

    private void play(SoundCue cue) {
        admin.playSound(setup.effects().sounds().get(cue));
    }
}
