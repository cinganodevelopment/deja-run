package dev.cingano.dejarun.bukkit.instance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ResultExportTest {

    private static final Logger LOGGER = Logger.getAnonymousLogger();
    private static final UUID INSTANCE = UUID.fromString("01a2b2fe-93bc-7468-adb7-3beee649cf90");
    private static final UUID SESSION = UUID.fromString("5f0c7c52-6d0f-4b0e-9d3c-2f6a51c0d7ab");
    private static final String TOKEN = "0123456789abcdef".repeat(4);
    private static final String PANEL = "/api/extensions/ebl-instance-manager";

    static {
        LOGGER.setUseParentHandlers(false);
    }

    private final BlockingQueue<Runnable> later = new LinkedBlockingQueue<>();
    private final BlockingQueue<Request> requests = new LinkedBlockingQueue<>();
    private final BlockingQueue<Integer> answers = new LinkedBlockingQueue<>();
    private HttpServer panel;

    @BeforeEach
    void startPanel() throws IOException {
        panel = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        panel.createContext("/", this::answer);
        panel.start();
    }

    @AfterEach
    void stopPanel() {
        panel.stop(0);
    }

    @Test
    void sessionIsConfirmedWithTheCredentialOfTheMode() throws InterruptedException {
        answers.add(200);

        export(TOKEN).confirm(SESSION);
        runLater();

        assertEquals(
                new Request(
                        "POST",
                        PANEL + "/results/v1/commits",
                        "Bearer " + TOKEN,
                        "application/json",
                        "{\"instance_id\": \"" + INSTANCE + "\", \"match_id\": \"" + SESSION
                                + "\", \"evidence\": \"The results are in the database of EBLStatsAPI\"}"),
                nextRequest());
    }

    @Test
    void panelIsToldAgainUntilItAccepts() throws InterruptedException {
        answers.add(409);
        answers.add(503);
        answers.add(200);

        export(TOKEN).confirm(SESSION);
        runLater();
        Request first = nextRequest();
        runLater();
        assertEquals(first, nextRequest());
        runLater();
        assertEquals(first, nextRequest());

        assertNull(later.poll(200, TimeUnit.MILLISECONDS));
    }

    @Test
    void panelThatIsDownIsTriedAgain() throws InterruptedException {
        ResultExport export = export(TOKEN);
        panel.stop(0);

        export.confirm(SESSION);
        runLater();

        assertNotNull(later.poll(5, TimeUnit.SECONDS));
    }

    @Test
    void nothingIsSentWithoutACredential() {
        export("").confirm(SESSION);
        export("{{secret.results_token}}").confirm(SESSION);

        assertEquals(0, later.size());
    }

    private ResultExport export(String token) {
        var bridge = URI.create("http://127.0.0.1:" + panel.getAddress().getPort() + PANEL + "/bridge/v1/");
        return new ResultExport(bridge, INSTANCE, token, later::add, LOGGER);
    }

    private void runLater() throws InterruptedException {
        later.poll(5, TimeUnit.SECONDS).run();
    }

    private Request nextRequest() throws InterruptedException {
        return requests.poll(5, TimeUnit.SECONDS);
    }

    private void answer(HttpExchange exchange) throws IOException {
        requests.add(new Request(
                exchange.getRequestMethod(),
                exchange.getRequestURI().getPath(),
                exchange.getRequestHeaders().getFirst("Authorization"),
                exchange.getRequestHeaders().getFirst("Content-Type"),
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
        exchange.sendResponseHeaders(answers.remove(), -1);
        exchange.close();
    }

    private record Request(String method, String path, String authorization, String contentType, String body) {
    }
}
