package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;
import tools.jackson.databind.json.JsonMapper;

public class HttpLlmClient implements LlmClient {

    private static final Logger LOG = LoggerFactory.getLogger(HttpLlmClient.class);
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChatResponse(List<Choice> choices) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Message message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String content) {
    }

    private final HttpClient http;
    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final Duration timeout;

    public HttpLlmClient(String baseUrl, String apiKey, String model, Duration timeout) {
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.endpoint = base.endsWith("/chat/completions") ? base : base + "/chat/completions";
        this.apiKey = apiKey;
        this.model = model;
        this.timeout = timeout;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public String complete(String systemPrompt, String userPrompt, double temperature)
            throws GenerationException {
        try {
            String body = MAPPER.writeValueAsString(Map.of(
                    "model", model,
                    "temperature", temperature,
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", userPrompt))));

            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                // Isi respons hanya masuk log server (dipotong), tidak pernah ke pesan untuk layar pengguna.
                LOG.warn("Layanan AI membalas HTTP {}: {}", response.statusCode(), abbreviate(response.body()));
                throw new GenerationException("Layanan AI menolak permintaan (HTTP " + response.statusCode() + ")");
            }
            return extractContent(MAPPER.readValue(response.body(), ChatResponse.class));
        } catch (IOException | RuntimeException ex) {
            throw new GenerationException("Gagal menghubungi layanan AI", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new GenerationException("Permintaan ke layanan AI terputus", ex);
        }
    }

    private static String abbreviate(String body) {
        if (body == null) {
            return "";
        }
        return body.length() <= 300 ? body : body.substring(0, 300) + "...";
    }

    private static String extractContent(ChatResponse response) throws GenerationException {
        if (response == null || response.choices() == null || response.choices().isEmpty()
                || response.choices().get(0) == null || response.choices().get(0).message() == null
                || response.choices().get(0).message().content() == null
                || response.choices().get(0).message().content().isBlank()) {
            throw new GenerationException("Balasan AI kosong");
        }
        return response.choices().get(0).message().content();
    }
}
