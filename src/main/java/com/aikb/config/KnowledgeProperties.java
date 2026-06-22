package com.aikb.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "knowledge")
public class KnowledgeProperties {

    /**
     * Base directory where knowledge .txt files are stored.
     */
    private String basePath;

    /**
     * File extension accepted as a knowledge source.
     */
    private String fileExtension;

    /**
     * Maximum number of characters of context to push to the LLM.
     * TinyLlama has a small context window, so keep this modest.
     */
    private int maxContextChars;
}
