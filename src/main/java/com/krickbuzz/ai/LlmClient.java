package com.krickbuzz.ai;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class LlmClient {

    @Value("${GROQ_API_KEY:}")
    private String key;

    private final RestClient client;

    public LlmClient() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(8));
        client = RestClient.builder().requestFactory(factory).build();
    }

    // returns null if the AI is unavailable, so callers can fall back
    public String ask(String system, String user) {
        if (key.isBlank()) return null;
        try {
            Map<?, ?> res = client.post()
                    .uri("https://api.groq.com/openai/v1/chat/completions")
                    .header("Authorization", "Bearer " + key)
                    .body(Map.of(
                            "model", "openai/gpt-oss-20b",
                            "reasoning_effort", "low",
                            "messages", List.of(
                                    Map.of("role", "system", "content", system),
                                    Map.of("role", "user", "content", user))))
                    .retrieve()
                    .body(Map.class);
            var choice = (Map<?, ?>) ((List<?>) res.get("choices")).get(0);
            return (String) ((Map<?, ?>) choice.get("message")).get("content");
        } catch (Exception e) {
            System.out.println("AI call failed: " + e.getMessage());
            return null;
        }
    }
}