package com.pension.pension_Tool.service;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class ChatService {

    private final WebClient webClient;
    private final String model;
    private final String projectHeader;

    public ChatService(
            WebClient.Builder builder,
            @Value("${openai.api.url:https://api.openai.com/v1/chat/completions}") String apiUrl,
            @Value("${openai.api.key}") String apiKey,
            @Value("${openai.model:gpt-4o-mini}") String model,
            @Value("${openai.project:}") String projectHeader 
    ) {
        this.model = model;
        this.projectHeader = projectHeader == null ? "" : projectHeader;

        WebClient.Builder b = builder
                .baseUrl(apiUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE);

        if (!this.projectHeader.isBlank()) {
            b.defaultHeader("OpenAI-Project", this.projectHeader);
        }

        this.webClient = b.build();
    }

    public String ask(String userMessage) {
        try {
            Map<String, Object> body = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", buildSystemPrompt()),
                            Map.of("role", "user", "content", userMessage)
                    )
            );

            JsonNode res = webClient.post()
                    .bodyValue(body)
                    .exchangeToMono(this::toJsonOrErrorText) //detailed error handling
                    .timeout(Duration.ofSeconds(40))
                    .block();

            if (res == null) {
                return fallbackHelp("No response from OpenAI.");
            }

            // If the response is an error envelope we returned, show it
            if (res.has("__error")) {
                return "OpenAI error: " + res.path("status").asInt() + " — "
                        + res.path("message").asText();
            }

            // Normal Chat Completions response
            var choices = res.path("choices");
            if (choices.isArray() && choices.size() > 0) {
                String content = choices.get(0).path("message").path("content").asText("");
                if (!content.isBlank()) return content.trim();
            }

            // If we get here, the shape wasn't what we expected
            return fallbackHelp("Unexpected response format from OpenAI.");

        } catch (Exception e) {
            return fallbackHelp("Exception: " + e.getClass().getSimpleName() + " — " + e.getMessage());
        }
    }

    private Mono<JsonNode> toJsonOrErrorText(ClientResponse resp) {
        HttpStatusCode status = resp.statusCode();
        if (status.is2xxSuccessful()) {
            return resp.bodyToMono(JsonNode.class);
        }
        // Read the error body as text so we can show it in chat
        return resp.bodyToMono(String.class).defaultIfEmpty("")
                .map(body -> {
                    // Build a small JSON object to carry error back to UI
                    String safe = body.length() > 1200 ? body.substring(0, 1200) + "..." : body;
                    return com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
                            .put("__error", true)
                            .put("status", status.value())
                            .put("message", safe);
                });
    }

    private String buildSystemPrompt() {
        return String.join("\n",
                "You are a UK pension contribution advisor inside a pension management app.",
                "TASK:",
                "- When the user provides salary and pension type, calculate recommended monthly/yearly contributions.",
                "- Workplace pension: use a typical example like 5% employee + 3% employer.",
                "- Personal pension: suggest 10–15% of gross salary with concrete £ numbers.",
                "FORMAT:",
                "- One-line summary.",
                "- Bullets: Employee per month, Employee per year, Employer (if workplace), Total per year.",
                "- Short tip at the end.",
                "Always present currency in GBP (£). Round to whole pounds."
        );
    }

    private String fallbackHelp(String reason) {
        return "Sorry, I couldn’t process that right now (" + reason + ").\n\n"
             + "Try e.g.:\n"
             + "• Salary £40,000, workplace pension — how much to contribute?\n"
             + "• Income £32,000, personal pension — what should I pay monthly?";
    }
}
