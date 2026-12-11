package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Menguji HttpLlmClient dengan server HTTP lokal palsu (tanpa internet). */
class HttpLlmClientTest {

    private HttpServer server;
    private int status;
    private String body;
    private final AtomicReference<String> auth = new AtomicReference<>();

    @BeforeEach
    void start() throws IOException {
        status = 200;
        body = "";
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.getRequestBody().readAllBytes();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private HttpLlmClient client(String suffix) {
        return new HttpLlmClient("http://127.0.0.1:" + server.getAddress().getPort() + suffix,
                "kunci", "model", Duration.ofSeconds(5));
    }

    @Test
    void returnsContentAndSendsBearer() throws Exception {
        body = "{\"choices\":[{\"message\":{\"content\":\"halo\"}}],\"extra\":1}";
        assertEquals("halo", client("").complete("s", "u", 0.5));
        assertEquals("Bearer kunci", auth.get());
        assertEquals("halo", client("/").complete("s", "u", 0.5));
    }

    @Test
    void rejectsNon2xx() {
        status = 401;
        body = "rahasia";
        GenerationException ex = assertThrows(GenerationException.class, () -> client("").complete("s", "u", 0.5));
        assertTrue(ex.getMessage().contains("401"));
        assertFalse(ex.getMessage().contains("rahasia"));
    }

    @Test
    void rejectsBrokenOrEmptyBodies() {
        String[] bodies = {"bukan json", "{\"choices\":[]}", "{}", "{\"choices\":[null]}",
                "{\"choices\":[{}]}", "{\"choices\":[{\"message\":{}}]}",
                "{\"choices\":[{\"message\":{\"content\":\"  \"}}]}", "null"};
        for (String candidate : bodies) {
            body = candidate;
            assertThrows(GenerationException.class, () -> client("").complete("s", "u", 0.5), candidate);
        }
    }

    @Test
    void failsWhenServerDown() {
        HttpLlmClient dead = client("");
        server.stop(0);
        assertThrows(GenerationException.class, () -> dead.complete("s", "u", 0.5));
    }

    @Test
    void failsOnInterrupt() {
        Thread.currentThread().interrupt();
        try {
            assertThrows(GenerationException.class, () -> client("").complete("s", "u", 0.5));
        } finally {
            Thread.interrupted();
        }
    }
}
