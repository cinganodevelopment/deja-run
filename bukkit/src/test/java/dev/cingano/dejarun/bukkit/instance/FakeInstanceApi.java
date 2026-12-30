package dev.cingano.dejarun.bukkit.instance;

import it.eblcraft.instance.api.ArenaSnapshot;
import it.eblcraft.instance.api.GamePhase;
import it.eblcraft.instance.api.GameStatus;
import it.eblcraft.instance.api.InstanceApi;
import it.eblcraft.instance.api.InstanceIdentity;
import it.eblcraft.instance.api.InstanceIdentity.Kind;
import it.eblcraft.instance.api.MatchOutcome;
import it.eblcraft.instance.api.PlayerAdmission;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * EBLInstanceAPI without a server, with the rules of its multi-arena mode that a game can break.
 */
final class FakeInstanceApi implements InstanceApi, InstanceApi.Game, InstanceApi.Instance, InstanceApi.Arenas {

    private static final UUID ID = UUID.fromString("01a2b2fe-93bc-7468-adb7-3beee649cf90");
    private static final Map<GamePhase, Set<GamePhase>> NEXT = Map.of(
            GamePhase.WAITING, Set.of(GamePhase.WAITING, GamePhase.STARTING, GamePhase.INGAME),
            GamePhase.STARTING, Set.of(GamePhase.STARTING, GamePhase.WAITING, GamePhase.INGAME),
            GamePhase.INGAME, Set.of(GamePhase.INGAME, GamePhase.ENDING),
            GamePhase.ENDING, Set.of(GamePhase.ENDING, GamePhase.FINISHED),
            GamePhase.FINISHED, Set.of(GamePhase.FINISHED));

    final List<MatchOutcome> outcomes = new ArrayList<>();
    private final int maxPlayers;
    private final Map<String, ArenaSnapshot> matches = new TreeMap<>();
    private final Map<UUID, PlayerAdmission> admissions = new HashMap<>();
    private Kind kind = Kind.GAME;
    private UUID session;
    private int opened;
    private boolean draining;
    private boolean finished;

    FakeInstanceApi(int maxPlayers) {
        this.maxPlayers = maxPlayers;
    }

    void becomeWorkspace() {
        kind = Kind.WORKSPACE;
    }

    void admit(PlayerAdmission admission) {
        admissions.put(admission.playerId(), admission);
    }

    void playMatches(int count) {
        opened += count;
    }

    @Override
    public Game game() {
        return this;
    }

    @Override
    public Arenas arenas() {
        return this;
    }

    @Override
    public Instance instance() {
        return this;
    }

    @Override
    public boolean enabled() {
        return session != null;
    }

    @Override
    public boolean draining() {
        return draining;
    }

    @Override
    public void requestDrain() {
        draining = true;
    }

    @Override
    public Optional<PlayerAdmission> admission(UUID playerId) {
        return Optional.ofNullable(admissions.get(playerId));
    }

    @Override
    public int sessionMatchCount() {
        requireSession();
        return opened;
    }

    @Override
    public void beginSession(UUID sessionId) {
        require(session == null && !draining, "Session already assigned or draining");
        session = sessionId;
    }

    @Override
    public void status(GameStatus status) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void status(String arenaId, UUID matchId, GameStatus status) {
        require(session != null && !finished, "Session not open");
        ArenaSnapshot previous = matches.get(arenaId);
        boolean sameMatch = previous != null && previous.matchId().equals(matchId);
        if (sameMatch) {
            require(NEXT.get(previous.status().phase()).contains(status.phase()), "Invalid arena phase transition");
        } else {
            require(!draining, "Draining");
            require(previous == null || previous.status().phase() == GamePhase.FINISHED, "Arena in use");
            require(status.phase() == GamePhase.WAITING, "New arena must begin in WAITING");
            opened++;
        }
        int others = players() - (previous == null ? 0 : previous.status().players());
        if (status.capacity() > maxPlayers || others + status.players() > maxPlayers) {
            throw new IllegalArgumentException("Aggregate physical limit exceeded");
        }
        matches.put(arenaId, new ArenaSnapshot(arenaId, matchId, status, sameMatch && previous.resultsCommitted()));
    }

    @Override
    public void resultsCommitted(UUID matchId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void resultsCommitted(UUID matchId, MatchOutcome outcome) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletionStage<Void> resultsCommitted(String arenaId, UUID matchId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletionStage<Void> resultsCommitted(String arenaId, UUID matchId, MatchOutcome outcome) {
        ArenaSnapshot match = matches.get(arenaId);
        require(match.matchId().equals(matchId), "Unknown arena match");
        require(match.status().phase() == GamePhase.ENDING, "Arena not ending");
        matches.put(arenaId, new ArenaSnapshot(arenaId, matchId, match.status(), true));
        outcomes.add(outcome);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public List<ArenaSnapshot> snapshots() {
        requireSession();
        return List.copyOf(matches.values());
    }

    @Override
    public CompletionStage<Void> finishSession(UUID sessionId) {
        require(sessionId.equals(session) && draining, "Drain before sealing session");
        require(
                matches.values().stream().map(ArenaSnapshot::status).allMatch(FakeInstanceApi::isClosable),
                "Unfinished arenas or occupants");
        finished = true;
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public Optional<UUID> matchId() {
        return Optional.ofNullable(session);
    }

    @Override
    public GameStatus snapshot() {
        GamePhase phase = finished ? GamePhase.FINISHED : GamePhase.WAITING;
        return new GameStatus(phase, players(), maxPlayers, 0, false);
    }

    @Override
    public InstanceIdentity identity() {
        return new InstanceIdentity(ID, "deja-run-1", "deja-run", "1", kind);
    }

    @Override
    public boolean controllerHealthy() {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletionStage<Void> requestDrainDurably() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void beginMatch(UUID matchId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletionStage<Void> beginMatchDurably(UUID matchId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletionStage<Void> beginSessionDurably(UUID sessionId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletionStage<Void> statusDurably(GameStatus status) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletionStage<Void> statusDurably(String arenaId, UUID matchId, GameStatus status) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletionStage<Void> resultsCommittedDurably(UUID matchId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletionStage<Void> resultsCommittedDurably(UUID matchId, MatchOutcome outcome) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void playerArena(UUID playerId, String arenaId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void playerSubLobby(UUID playerId) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void clearPlayerScope(UUID playerId) {
        throw new UnsupportedOperationException();
    }

    private void requireSession() {
        require(session != null, "Multi-arena not enabled");
    }

    private int players() {
        return matches.values().stream().mapToInt(match -> match.status().players()).sum();
    }

    private static boolean isClosable(GameStatus status) {
        return status.players() == 0
                && (status.phase() == GamePhase.FINISHED || status.phase() == GamePhase.WAITING);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
