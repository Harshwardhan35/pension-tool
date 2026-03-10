package com.pension.pension_Tool.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.*;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;


class ChatServiceTest {

    private MockWebServer server;
    private ObjectMapper mapper;

    //Start MockWebServer and init ObjectMapper before each test
    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        mapper = new ObjectMapper();
    }

    //Shut down MockWebServer after each test
    @AfterEach
    void tearDown() throws Exception {
        server.shutdown();
    }

    // Helper: build ChatService pointing at the mock server (optional project header)
    private ChatService newService(String projectHeader) {
        WebClient.Builder builder = WebClient.builder();
        // ChatService expects its baseUrl to be the actual endpoint path
        String endpoint = server.url("/v1/chat/completions").toString();
        return new ChatService(
                builder,
                endpoint,            // apiUrl
                "TEST_KEY_123",      // apiKey
                "gpt-4o-mini",       // model
                projectHeader == null ? "" : projectHeader // OpenAI-Project header (optional)
        );
    }

    //Returns assistant text when API responds 200 and verifies headers/path on request
    @Test
    void ask_returnsAssistantText_on200() throws Exception {
        // Arrange: mock OpenAI-style response JSON
        Map<String, Object> message = Map.of("message", Map.of("content", "Hello from the model!"));
        Map<String, Object> choice = new HashMap<>();
        choice.putAll(message);
        Map<String, Object> body = Map.of("choices", List.of(message));

        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody(mapper.writeValueAsString(body))
                .addHeader("Content-Type", "application/json"));

        ChatService svc = newService("");

        // Act
        String reply = svc.ask("hi there");

        // Assert
        assertThat(reply).isEqualTo("Hello from the model!");

        // And verify headers/body of request
        RecordedRequest req = server.takeRequest(2, TimeUnit.SECONDS);
        assertThat(req).isNotNull();
        assertThat(req.getMethod()).isEqualTo("POST");
        assertThat(req.getPath()).isEqualTo("/v1/chat/completions");
        assertThat(req.getHeader("Authorization")).isEqualTo("Bearer TEST_KEY_123");
        assertThat(req.getHeader("Content-Type")).contains("application/json");
        // When project header is blank, it should not be sent
        assertThat(req.getHeader("OpenAI-Project")).isNull();
    }

    //Returns a readable error string when the API responds with a non-2xx status
    @Test
    void ask_returnsReadableError_onNon2xx() {
        // Arrange: 401 with small text body
        server.enqueue(new MockResponse()
                .setResponseCode(401)
                .setBody("Unauthorized"));

        ChatService svc = newService("");

        // Act
        String reply = svc.ask("please fail");

        // Assert: ChatService returns the error envelope as "OpenAI error: <status> — <message>"
        assertThat(reply).isEqualTo("OpenAI error: 401 — Unauthorized");
    }

    //Sends the OpenAI-Project header when provided and still returns the assistant text
    @Test
    void ask_sendsProjectHeader_whenProvided() throws Exception {
        // Arrange success response
        Map<String, Object> ok = Map.of("choices", List.of(Map.of("message", Map.of("content", "ok"))));
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody(mapper.writeValueAsString(ok))
                .addHeader("Content-Type", "application/json"));

        ChatService svc = newService("proj-abc-123");

        // Act
        String reply = svc.ask("hello");

        // Assert normal content
        assertThat(reply).isEqualTo("ok");

        // And the custom header was sent
        RecordedRequest req = server.takeRequest(2, TimeUnit.SECONDS);
        assertThat(req.getHeader("OpenAI-Project")).isEqualTo("proj-abc-123");
    }
}
