package com.aikb.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "ollama")
public class OllamaProperties {

    /**
     * Base URL where Ollama is running locally.
     * Default: http://localhost:11434
     */
    private String baseUrl;

    /**
     * Model name to use - must match the Ollama model name.
     * For TinyLlama use: tinyllama
     */
    private String model;

    /**
     * Ollama generate endpoint path.
     */
    private String endpoint;

    /**
     * Request timeout in seconds for AI generation.
     */
    private int timeoutSeconds;

    /**
     * Sampling temperature passed to the model.
     */
    private double temperature;

    /**
     * Maximum tokens to predict in one response.
     */
    private int numPredict;
}
