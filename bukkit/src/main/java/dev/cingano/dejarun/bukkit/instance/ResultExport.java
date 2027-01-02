package dev.cingano.dejarun.bukkit.instance;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Tells Instance Manager that the results of this instance are kept somewhere else. It doesn't close an instance where
 * somebody played before hearing so, and EBLInstanceAPI has no way to say it.
 */
public final class ResultExport {

    private static final Pattern TOKEN = Pattern.compile("[0-9a-f]{64}");
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final String BODY = """
            {"instance_id": "%s", "match_id": "%s", "evidence": "The results are in the database of EBLStatsAPI"}""";

    private final HttpClient client = HttpClient.newHttpClient();
    private final URI address;
    private final UUID instance;
    private final String token;
    private final Executor later;
    private final Logger logger;

    /**
     * {@code bridge} is the address EBLInstanceAPI sends its reports to, in the same panel. {@code later} runs a task
     * after the time to wait before trying again.
     */
    public ResultExport(URI bridge, UUID instance, String token, Executor later, Logger logger) {
        this.address = bridge.resolve("../../results/v1/commits");
        this.instance = instance;
        this.token = token;
        this.later = later;
        this.logger = logger;
    }

    /**
     * Confirms the results of {@code session} until Instance Manager accepts. It refuses while it doesn't know that
     * the session is closed, which it hears from EBLInstanceAPI a few seconds later: so the first attempt waits too.
     */
    public void confirm(UUID session) {
        if (!TOKEN.matcher(token).matches()) {
            logger.warning("instance-manager.token in config.yml is not a credential of Instance Manager, which keeps"
                    + " the instance until the staff confirms the results");
            return;
        }
        HttpRequest request = HttpRequest.newBuilder(address)
                .timeout(TIMEOUT)
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(BodyPublishers.ofString(BODY.formatted(instance, session)))
                .build();
        later.execute(() -> send(request));
    }

    private void send(HttpRequest request) {
        client.sendAsync(request, BodyHandlers.discarding())
                .thenApply(HttpResponse::statusCode)
                .whenComplete((status, failure) -> answered(request, status, failure));
    }

    private void answered(HttpRequest request, Integer status, Throwable failure) {
        if (failure == null && status == HttpURLConnection.HTTP_OK) {
            logger.info("Instance Manager knows that the results are saved: it can close the instance");
            return;
        }
        logger.warning("Instance Manager has not accepted that the results are saved, trying again: "
                + (failure == null ? reason(status) : failure));
        later.execute(() -> send(request));
    }

    private static String reason(int status) {
        return switch (status) {
            case HttpURLConnection.HTTP_CONFLICT -> "it doesn't know yet that the session is closed";
            case HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN ->
                    "it refuses instance-manager.token";
            default -> "it answered " + status;
        };
    }
}
