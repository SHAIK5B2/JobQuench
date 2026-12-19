package com.jobquench.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Component
public class AiClient {

    public record Turn(String role, String content) {}

    private final ObjectMapper mapper;
    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final int maxTokens;
    private final HttpClient httpClient;

    public AiClient(ObjectMapper mapper,
                    @Value("${app.ai.api-key:}") String apiKey,
                    @Value("${app.ai.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
                    @Value("${app.ai.model:gemini-3.5-flash-lite}") String model,
                    @Value("${app.ai.max-tokens:2048}") int maxTokens) {
        this.mapper = mapper;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.model = model;
        this.maxTokens = maxTokens;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    public String getModel() {
        return model;
    }

    public String complete(String systemPrompt, List<Turn> turns, Integer maxTokensOverride) {
        if (!isConfigured()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI assistant is not configured. Set GEMINI_API_KEY on the server."
            );
        }

        int effectiveMaxTokens = (maxTokensOverride != null && maxTokensOverride > 0)
                ? maxTokensOverride
                : this.maxTokens;

        try {
            ObjectNode root = mapper.createObjectNode();

            if (systemPrompt != null && !systemPrompt.isBlank()) {
                ObjectNode sysInst = root.putObject("systemInstruction");
                ArrayNode sysParts = sysInst.putArray("parts");
                sysParts.addObject().put("text", systemPrompt);
            }

            ArrayNode contents = root.putArray("contents");
            if (turns != null) {
                for (Turn turn : turns) {
                    ObjectNode msgNode = contents.addObject();
                    String geminiRole = "assistant".equalsIgnoreCase(turn.role()) ? "model" : "user";
                    msgNode.put("role", geminiRole);
                    ArrayNode parts = msgNode.putArray("parts");
                    parts.addObject().put("text", turn.content() == null ? "" : turn.content());
                }
            }

            ObjectNode genConfig = root.putObject("generationConfig");
            genConfig.put("maxOutputTokens", effectiveMaxTokens);

           String endpoint = String.format(
        "%s/v1beta/models/%s:generateContent",
        baseUrl, model
);

HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(endpoint))
        .timeout(Duration.ofSeconds(45))
        .header("Content-Type", "application/json")
        .header("x-goog-api-key", apiKey)
        .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(root)))
        .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 400 || response.statusCode() == 401 || response.statusCode() == 403) {
                System.err.println("[AiClient] Gemini auth/request error (" + response.statusCode() + "): " + response.body());
                String detail = extractProviderError(response.body());
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Gemini rejected request (HTTP " + response.statusCode() + ")"
                                + (detail.isBlank() ? ": check GEMINI_API_KEY." : ": " + detail)
                );
            }
            if (response.statusCode() == 429) {
                System.err.println("[AiClient] Gemini rate limit (429): " + response.body());
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "AI rate limit reached. Please wait a moment and try again."
                );
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                System.err.println("[AiClient] Gemini HTTP " + response.statusCode() + ": " + response.body());
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "AI provider returned HTTP " + response.statusCode()
                );
            }

            JsonNode json = mapper.readTree(response.body());
            JsonNode textNode = json.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text");

            if (textNode.isMissingNode() || textNode.asText().isBlank()) {
                System.err.println("[AiClient] Empty/unexpected Gemini response body: " + response.body());
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty response from Gemini API.");
            }

            return textNode.asText();
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            System.err.println("[AiClient] Exception calling Gemini API:");
            e.printStackTrace();
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Failed to reach AI provider: " + e.getMessage(),
                    e
            );
        }
    }

    private String extractProviderError(String body) {
        if (body == null || body.isBlank()) return "";
        try {
            JsonNode errMsg = mapper.readTree(body).path("error").path("message");
            return errMsg.isMissingNode() ? "" : errMsg.asText().trim();
        } catch (Exception ignored) {
            return "";
        }
    }
}