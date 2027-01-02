package dev.cingano.dejarun.bukkit.stats;

import dev.cingano.dejarun.api.platform.Player;
import dev.cingano.dejarun.config.GameConfig.LedgerSettings;
import dev.cingano.dejarun.match.event.MatchEnded;
import dev.cingano.dejarun.stats.Ledger;
import dev.cingano.dejarun.stats.Results;
import dev.cingano.dejarun.stats.Standing;
import it.eblcraft.stats.api.GameDescriptor;
import it.eblcraft.stats.api.StatBatchBuilder;
import it.eblcraft.stats.api.StatDefinition;
import it.eblcraft.stats.api.StatsManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * The results as EBLStatsAPI keeps them, in the database of the network and with the name this server has there.
 * It answers from its cache, which has the players online and the top of the leaderboard.
 */
public final class EblLedger implements Ledger {

    // Changing a key leaves behind what was saved with the old one.
    private static final String PLAYED = "games_played";
    private static final String WON = "wins";
    private static final String POINTS = "points";

    private final Supplier<StatsManager> api;
    private final LedgerSettings settings;
    private final Function<String, Optional<UUID>> matches;
    private final Runnable unsaved;
    private final Executor retry;
    private final Logger logger;

    private EblLedger(
            Supplier<StatsManager> api,
            LedgerSettings settings,
            Function<String, Optional<UUID>> matches,
            Runnable unsaved,
            Executor retry,
            Logger logger) {
        this.api = api;
        this.settings = settings;
        this.matches = matches;
        this.unsaved = unsaved;
        this.retry = retry;
        this.logger = logger;
    }

    /**
     * Tells EBLStatsAPI which statistics the game has. {@code api} is asked every time, because
     * {@code /eblstats reload} replaces the manager. {@code matches} gives the id of the match in an arena,
     * {@code unsaved} runs when it's not certain that the results of a match are in the database, and {@code retry}
     * runs a task on the thread of the server after the time to wait before trying again.
     */
    public static EblLedger open(
            Supplier<StatsManager> api,
            LedgerSettings settings,
            Function<String, Optional<UUID>> matches,
            Runnable unsaved,
            Executor retry,
            Logger logger) {
        var ledger = new EblLedger(api, settings, matches, unsaved, retry, logger);
        StatsManager stats = api.get();
        if (saves(stats)) {
            ledger.register(stats);
        } else {
            logger.warning("The results of the matches are not saved: EBLStatsAPI has the role "
                    + stats.getServerRole() + " and the game " + stats.getBoundGameSlug().orElse("(none)"));
        }
        return ledger;
    }

    @Override
    public Future<?> record(MatchEnded match) {
        var saved = new CompletableFuture<Void>();
        save(match, matches.apply(match.arena().name()).orElse(null), saved);
        return saved;
    }

    @Override
    public Optional<Results> find(UUID player) {
        return stat(player, PLAYED).map(played -> new Results(
                played,
                stat(player, WON).orElse(0),
                stat(player, POINTS).orElse(0)));
    }

    @Override
    public List<Standing> top(int size) {
        StatsManager stats = api.get();
        return stats.getBoundGameSlug().map(game -> stats.getTop(game, WON, size)).orElse(List.of()).stream()
                .map(entry -> new Standing(entry.playerUuid(), entry.playerName(), whole(entry.value())))
                .toList();
    }

    private Optional<Integer> stat(UUID player, String key) {
        StatsManager stats = api.get();
        return stats.getBoundGameSlug()
                .flatMap(game -> stats.getPlayerStat(player, game, key))
                .map(EblLedger::whole);
    }

    private void save(MatchEnded match, UUID id, CompletableFuture<Void> saved) {
        StatsManager stats = api.get();
        if (!saves(stats)) {
            unsaved.run();
            saved.complete(null);
        } else if (stats.getBoundGameSlug().flatMap(stats::getGame).isEmpty()) {
            // Without the game EBLStatsAPI has never reached the database, and could drop the batch.
            logger.warning(notSaved(match));
            register(stats);
            retry.execute(() -> save(match, id, saved));
        } else {
            StatBatchBuilder batch = stats.batch(id);
            add(batch, match.winner(), match.winnerPoints());
            add(batch, match.loser(), match.loserPoints());
            batch.add(match.winner().id(), WON, 1);
            commit(new Save(match, stats, batch, saved));
        }
    }

    private void commit(Save save) {
        Future<?> attempt = save.batch().commitAsync().thenAccept(save::answered);
        retry.execute(() -> check(save, attempt));
    }

    /**
     * Commits the same batch again if the database has not confirmed it: a batch counts only once, however many
     * times it is committed.
     */
    private void check(Save save, Future<?> attempt) {
        if (save.done().isDone()) {
            return;
        }
        if (api.get() != save.stats()) {
            // The new manager saves what the old one left in the spool, but never says so.
            logger.warning("EBLStatsAPI was reloaded before it confirmed " + results(save.match()));
            unsaved.run();
            save.done().complete(null);
        } else if (attempt.isDone()) {
            logger.warning(notSaved(save.match()));
            commit(save);
        } else {
            retry.execute(() -> check(save, attempt));
        }
    }

    private void register(StatsManager stats) {
        stats.registerGame(GameDescriptor.builder(stats.getBoundGameSlug().orElseThrow())
                .displayName(settings.name())
                .description(settings.description())
                .icon(settings.icon())
                .stat(StatDefinition.counter(WON, settings.won()))
                .stat(StatDefinition.counter(PLAYED, settings.played()))
                .stat(StatDefinition.counter(POINTS, settings.points()))
                .build());
    }

    private static void add(StatBatchBuilder batch, Player player, int points) {
        batch.playerName(player.id(), player.name()).add(player.id(), PLAYED, 1).add(player.id(), POINTS, points);
    }

    private static boolean saves(StatsManager stats) {
        return stats.isMinigame() && stats.getBoundGameSlug().isPresent();
    }

    private static String notSaved(MatchEnded match) {
        return "Results not saved yet, " + match.arena().name() + " stays closed until they are: " + results(match);
    }

    private static String results(MatchEnded match) {
        return match.winner().name() + " " + match.winnerPoints()
                + " - " + match.loserPoints() + " " + match.loser().name();
    }

    private static int whole(double value) {
        return Math.toIntExact(Math.round(value));
    }

    /**
     * The results of {@code match} on their way to the database.
     */
    private record Save(MatchEnded match, StatsManager stats, StatBatchBuilder batch, CompletableFuture<Void> done) {

        void answered(boolean confirmed) {
            if (confirmed) {
                done.complete(null);
            }
        }
    }
}
