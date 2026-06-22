package com.aikb.service;

import org.springframework.stereotype.Component;

/**
 * Builds prompts that guide the LLM to perform semantic understanding
 * over retrieved context — never keyword-copy, never hallucinate.
 */
@Component
public class PromptBuilder {

    private static final String FALLBACK =
            "Information not available in the knowledge base.";

    /**
     * Semantic RAG prompt:
     * - Grounds the model strictly in the provided context
     * - Allows paraphrasing and reasoning (no forced word-for-word copy)
     * - Handles synonyms, abbreviations, alternate phrasing
     * - Never invents facts outside the context
     */
    public String buildPrompt(String context, String question) {
        return """
            You are a knowledgeable assistant that answers questions based ONLY on the provided knowledge base context.

            CONTEXT FROM KNOWLEDGE BASE:
            ---
            %s
            ---

            USER QUESTION: %s

            INSTRUCTIONS:
            - Answer the question using ONLY information found in the CONTEXT above.
            - Understand the intent and meaning of the question, not just exact words.
            - You may paraphrase, summarize, or restate information from the context.
            - Handle synonyms, abbreviations, and alternate phrasing naturally.
            - If the context contains the relevant information, provide a clear and complete answer.
            - If the information is partially available, share what is available.
            - If the information is NOT present in the context at all, respond with exactly:
              "%s"
            - Do NOT invent, guess, or add information not present in the context.
            - Do NOT reference your training data or general knowledge.
            - Keep your answer concise and directly relevant to the question.

            ANSWER:
            """.formatted(context, question, FALLBACK);
    }

    public String fallback() {
        return FALLBACK;
    }
}
