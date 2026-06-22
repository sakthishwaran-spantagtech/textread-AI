package com.aikb.service;

import com.aikb.config.OllamaProperties;
import com.aikb.dto.OllamaRequest;
import com.aikb.dto.OllamaResponse;
import com.aikb.exception.OllamaServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Calls the local Ollama daemon.
 *
 * Settings tuned for semantic RAG:
 * - temperature: 0.1  (slight creativity to handle paraphrasing, not pure greedy)
 * - top_p: 0.9        (broad enough for semantic reasoning)
 * - num_predict: 512  (long enough for complete answers)
 * - repeat_penalty: 1.1 (mild repetition penalty)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OllamaService {

    private final WebClient ollamaWebClient;
    private final OllamaProperties properties;

    private static final String FALLBACK = "Information not available in the knowledge base.";

    public String generate(String prompt) {
        Map<String, Object> options = new HashMap<>();
        // Low temperature for factual RAG (slight creativity helps with paraphrasing)
        options.put("temperature", 0.1);
        // Broader sampling than before so model can reason semantically
        options.put("top_p", 0.9);
        options.put("top_k", 40);
        // Mild repetition penalty
        options.put("repeat_penalty", 1.1);
        // Allow longer answers so complex questions get complete responses
        options.put("num_predict", 512);

        OllamaRequest request = OllamaRequest.builder()
                .model(properties.getModel())
                .prompt(prompt)
                .stream(false)
                .options(options)
                .build();

        log.debug("Sending prompt to Ollama (model={}, len={})",
                properties.getModel(), prompt.length());

        try {
            OllamaResponse response = ollamaWebClient.post()
                    .uri(properties.getEndpoint())
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .retrieve()
                    .onStatus(s -> s.is4xxClientError() || s.is5xxServerError(), r ->
                            r.bodyToMono(String.class).flatMap(body -> Mono.error(
                                    new OllamaServiceException(
                                            "Ollama returned status " + r.statusCode() + ": " + body))))
                    .bodyToMono(OllamaResponse.class)
                    .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                    .block();

            if (response == null || response.getResponse() == null) {
                throw new OllamaServiceException("Empty response from Ollama");
            }

            String answer = response.getResponse().trim();
            log.debug("Raw Ollama response ({} chars): {}", answer.length(), answer);

            answer = cleanAnswer(answer);

            log.info("Final answer ({} chars): {}", answer.length(), answer);
            return answer;

        } catch (WebClientResponseException e) {
            log.error("Ollama HTTP error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new OllamaServiceException(
                    "Ollama request failed: " + e.getStatusCode() + " - " + e.getMessage(), e);
        } catch (OllamaServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error calling Ollama", e);
            throw new OllamaServiceException(
                    "Unable to reach Ollama. Make sure 'ollama run " + properties.getModel() + "' is running.", e);
        }
    }

    /**
     * Clean up model output artifacts without over-filtering.
     * Only removes prompt echo artifacts — does NOT apply domain-specific
     * hallucination filters that would incorrectly block valid answers.
     */
    private String cleanAnswer(String answer) {
        if (answer == null || answer.isBlank()) return FALLBACK;

        // Remove [INST] / [/INST] artifacts that some models echo
        answer = answer.replaceAll("(?i)\\[/?INST\\]", "").trim();

        // Remove "ANSWER:" prefix if model echoes the prompt template
        answer = answer.replaceAll("(?i)^ANSWER:\\s*", "").trim();

        // Remove "CONTEXT FROM KNOWLEDGE BASE:" echo if present
        answer = answer.replaceAll("(?i)^CONTEXT FROM KNOWLEDGE BASE:.*?---\\s*", "").trim();

        // If somehow empty after cleaning, return fallback
        if (answer.isBlank()) return FALLBACK;

        return answer;
    }
}
