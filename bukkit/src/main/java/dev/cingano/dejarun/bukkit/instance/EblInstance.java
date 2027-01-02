package dev.cingano.dejarun.bukkit.instance;

import dev.cingano.dejarun.instance.ArenaStatus;
import dev.cingano.dejarun.instance.Instance;
import dev.cingano.dejarun.match.event.MatchEnded;
import it.eblcraft.instance.api.ArenaSnapshot;
import it.eblcraft.instance.api.GamePhase;
import it.eblcraft.instance.api.GameStatus;
import it.eblcraft.instance.api.InstanceApi;
import it.eblcraft.instance.api.InstanceIdentity.Kind;
import it.eblcraft.instance.api.MatchOutcome;
import it.eblcraft.instance.api.PlayerAdmission;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.ChatColor;

/**
 * The instance as EBLInstanceAPI manages it, in its multi-arena mode. There every match goes through the same
 * phases in the same order and is closed after its results are saved, and only then its arena can open another.
 * So each report moves an arena one phase towards what the game says it is doing.
 */
public final class EblInstance implements Instance {

    private static final int PLAYERS_PER_MATCH = 2;
    private static final String MATCH_TYPE = "1v1";
    // The manual of EBLInstanceAPI suggests this margin.
    private static final int MATCHES_PER_SESSION = InstanceApi.Arenas.MAX_SESSION_MATCHES - 500;
    private static final GameStatus CLOSED = status(GamePhase.FINISHED, 0);
    private static final GameStatus UNUSED = new GameStatus(GamePhase.WAITING, 0, PLAYERS_PER_MATCH, 0, false);

    private final InstanceApi api;
    private final Logger logger;
    private final Set<String> refused = new HashSet<>();
    private final Map<String, MatchOutcome> outcomes = new HashMap<>();
    private Consumer<UUID> confirmation;
    private boolean unsaved;

    private EblInstance(InstanceApi api, Logger logger) {
        this.api = api;
        this.logger = logger;
    }

    /**
     * Opens the session of this server, which lasts until the manager drains the instance.
     */
    public static EblInstance open(InstanceApi api, Logger logger) {
        var instance = new EblInstance(api, logger);
        if (api.game().matchId().isEmpty()) {
            instance.unlessDraining(() -> api.arenas().beginSession(UUID.randomUUID()));
        }
        return instance;
    }

    @Override
    public boolean isWorkspace() {
        return api.instance().identity().kind() == Kind.WORKSPACE;
    }

    @Override
    public boolean isDraining() {
        return api.instance().draining();
    }

    @Override
    public Set<UUID> party(UUID player) {
        return api.instance().admission(player).map(PlayerAdmission::partyMembers).map(Set::copyOf)
                .orElse(Set.of(player));
    }

    @Override
    public void report(Map<String, ArenaStatus> arenas) {
        // Without a session the server was already draining when it started, and nobody can come in.
        if (api.game().matchId().isEmpty() || api.game().snapshot().phase() == GamePhase.FINISHED) {
            return;
        }
        List<Change> changes = changes(arenas);
        // Whoever left an arena is taken away before anyone is added to another: the total can never be more
        // than the players the server has room for.
        changes.sort(Comparator.comparingInt(Change::growth));
        for (Change change : changes) {
            if (change.from().phase() == GamePhase.FINISHED) {
                openMatch(change);
            } else {
                advance(change);
            }
        }
        if (!isDraining()) {
            renewBeforeTheLimit();
        } else if (arenas.isEmpty()) {
            // A match can go on without the manager knowing of it, if its arena was refused.
            closeSession();
        }
    }

    @Override
    public void matchEnded(MatchEnded match) {
        outcomes.put(match.arena().name(), outcome(match));
    }

    /**
     * The id EBLInstanceAPI knows the match being played in {@code arena} by, if it knows of it.
     */
    public Optional<UUID> match(String arena) {
        return api.arenas().snapshots().stream()
                .filter(match -> match.arenaId().equals(arena) && match.status().phase() == GamePhase.INGAME)
                .map(ArenaSnapshot::matchId)
                .findFirst();
    }

    public UUID id() {
        return api.instance().identity().uuid();
    }

    /**
     * Has {@code confirmation} tell Instance Manager that the results of a session are saved, once the session with
     * that id is closed.
     */
    public void confirmWith(Consumer<UUID> confirmation) {
        this.confirmation = confirmation;
    }

    /**
     * Keeps this session from being confirmed, because the results of one of its matches may not be saved.
     */
    public void unsaved() {
        unsaved = true;
    }

    private List<Change> changes(Map<String, ArenaStatus> arenas) {
        var matches = new HashMap<String, ArenaSnapshot>();
        for (ArenaSnapshot match : api.arenas().snapshots()) {
            matches.put(match.arenaId(), match);
        }
        var names = new TreeSet<>(matches.keySet());
        names.addAll(arenas.keySet());
        var changes = new ArrayList<Change>();
        for (String name : names) {
            GameStatus wanted = arenas.containsKey(name) ? status(arenas.get(name)) : CLOSED;
            ArenaSnapshot match = matches.get(name);
            if (match != null && match.status().phase() != GamePhase.FINISHED) {
                changes.add(new Change(name, match.matchId(), match.status(), next(match.status().phase(), wanted)));
            } else if (wanted.phase() != GamePhase.FINISHED) {
                changes.add(new Change(name, UUID.randomUUID(), CLOSED, next(GamePhase.FINISHED, wanted)));
            }
        }
        return changes;
    }

    private void openMatch(Change change) {
        if (isDraining() || refused.contains(change.arena())) {
            return;
        }
        try {
            unlessDraining(() -> api.arenas().status(change.arena(), change.match(), change.to()));
        } catch (IllegalStateException | IllegalArgumentException e) {
            // A session has a limit of arenas and one of matches, and no arena can have more room than the server.
            refused.add(change.arena());
            logger.log(Level.WARNING, "EBLInstanceAPI opens no more matches in the arena " + change.arena(), e);
        }
    }

    private void advance(Change change) {
        if (change.to().phase() == GamePhase.FINISHED) {
            MatchOutcome outcome = Optional.ofNullable(outcomes.remove(change.arena()))
                    .orElseGet(MatchOutcome::unreported);
            api.arenas().resultsCommitted(change.arena(), change.match(), outcome)
                    .whenComplete((done, failure) -> logFailure(change.match(), failure));
        }
        api.arenas().status(change.arena(), change.match(), change.to());
    }

    /**
     * Asks for the instance to be drained, and so replaced, before it runs out of the matches of its session.
     */
    private void renewBeforeTheLimit() {
        if (api.arenas().sessionMatchCount() >= MATCHES_PER_SESSION) {
            api.instance().requestDrain();
            logger.info("The session is close to its limit of matches: the instance asked to be replaced");
        }
    }

    private void closeSession() {
        for (ArenaSnapshot match : api.arenas().snapshots()) {
            if (match.status().phase() != GamePhase.FINISHED && !match.status().equals(UNUSED)) {
                return;
            }
        }
        UUID session = api.game().matchId().orElseThrow();
        api.arenas().finishSession(session);
        logger.info("The instance is draining and every match is over: session closed");
        // Only the instances where people play wait for a confirmation.
        if (confirmation != null && api.instance().identity().kind() == Kind.GAME) {
            confirm(session);
        }
    }

    private void confirm(UUID session) {
        if (unsaved) {
            logger.warning("Some results of this session may not be in the database: Instance Manager keeps the"
                    + " instance until the staff confirms them");
        } else {
            confirmation.accept(session);
        }
    }

    /**
     * Runs {@code opening}, which EBLInstanceAPI refuses while the instance is draining. The drain comes from
     * another thread, so it can start right after having checked that there is none.
     */
    private void unlessDraining(Runnable opening) {
        try {
            opening.run();
        } catch (IllegalStateException e) {
            if (!isDraining()) {
                throw e;
            }
        }
    }

    private void logFailure(UUID match, Throwable failure) {
        // A workspace has no journal, so there it always fails.
        if (failure != null && !isWorkspace()) {
            logger.log(Level.WARNING, "The end of the match " + match + " is not in the journal", failure);
        }
    }

    private static MatchOutcome outcome(MatchEnded match) {
        String arena = ChatColor.stripColor(match.arena().displayName());
        // EBLInstanceAPI refuses longer names and matches.
        return MatchOutcome.versus1v1(
                MATCH_TYPE,
                arena.substring(0, Math.min(arena.length(), MatchOutcome.MAX_MAP_LEN)),
                Math.min(match.seconds(), MatchOutcome.MAX_DURATION_SECONDS),
                match.winner().id(),
                match.winner().name(),
                match.loser().id(),
                match.loser().name(),
                match.winnerPoints() + " - " + match.loserPoints());
    }

    /**
     * The status that comes after the phase {@code from} on the way to {@code wanted}. If {@code wanted} is
     * behind, it belongs to the next match of the arena, and this one goes on to its end without players. A
     * match that is closed before it starts stays empty, and ends with the session.
     */
    private static GameStatus next(GamePhase from, GameStatus wanted) {
        if (isBeforeMatch(from) && wanted.equals(CLOSED)) {
            return UNUSED;
        }
        GamePhase phase = switch (from) {
            case FINISHED -> GamePhase.WAITING;
            case WAITING, STARTING -> isBeforeMatch(wanted.phase()) ? wanted.phase() : GamePhase.INGAME;
            case INGAME -> wanted.phase() == GamePhase.INGAME ? GamePhase.INGAME : GamePhase.ENDING;
            case ENDING -> wanted.phase() == GamePhase.ENDING ? GamePhase.ENDING : GamePhase.FINISHED;
            case BOOTING, MAINTENANCE, ERROR -> throw new IllegalStateException("The game never sets " + from);
        };
        return phase == wanted.phase() ? wanted : status(phase, 0);
    }

    private static boolean isBeforeMatch(GamePhase phase) {
        return phase == GamePhase.WAITING || phase == GamePhase.STARTING;
    }

    private static GameStatus status(ArenaStatus arena) {
        GamePhase phase = switch (arena.stage()) {
            case WAITING -> GamePhase.WAITING;
            case STARTING -> GamePhase.STARTING;
            case PLAYING -> GamePhase.INGAME;
            case ENDING -> GamePhase.ENDING;
        };
        return status(phase, arena.players());
    }

    private static GameStatus status(GamePhase phase, int players) {
        return new GameStatus(phase, players, PLAYERS_PER_MATCH, 0, phase == GamePhase.WAITING);
    }

    /**
     * The move of a match from a status to the next.
     */
    private record Change(String arena, UUID match, GameStatus from, GameStatus to) {

        int growth() {
            return to.players() - from.players();
        }
    }
}
