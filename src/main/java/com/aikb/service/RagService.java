package com.aikb.service;

import com.aikb.config.KnowledgeProperties;
import com.aikb.dto.AnswerResponse;
import com.aikb.dto.FileInfo;
import com.aikb.dto.QuestionRequest;
import com.aikb.repository.KnowledgeFileRepository;
import com.aikb.util.TextRelevanceScorer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Semantic RAG retrieval service.
 *
 * Strategy:
 *  1. Score ALL files using semantic token matching + synonym expansion + filename boost.
 *  2. Retrieve the top-K most relevant files (score > 0), with fallback to top-1.
 *  3. From each file, extract the most relevant sections using expanded token matching.
 *  4. Merge all sections into a unified context window.
 *  5. Send to LLM with a semantic understanding prompt.
 *
 * Files are re-listed on every request — new files are auto-detected with zero code changes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    private final KnowledgeFileRepository repository;
    private final OllamaService ollamaService;
    private final PromptBuilder promptBuilder;
    private final KnowledgeProperties knowledgeProperties;

    // Retrieve from top-5 files to maximize recall across a multi-file knowledge base
    private static final int TOP_K_FILES = 5;

    public AnswerResponse answer(QuestionRequest request) {
        long started = System.currentTimeMillis();
        String question = request.getQuestion().trim();
        log.info("Answering question: '{}'", question);

        RetrievedContext retrieved = retrieveContext(question, request.getFileName());

        if (retrieved.context().isBlank()) {
            log.info("No relevant content found for: '{}'", question);
            return AnswerResponse.builder()
                    .question(question)
                    .answer(promptBuilder.fallback())
                    .sources(retrieved.sources())
                    .generationTimeMs(System.currentTimeMillis() - started)
                    .build();
        }

        log.debug("Context being sent to model ({} chars):\n{}", retrieved.context().length(), retrieved.context());

        String prompt = promptBuilder.buildPrompt(retrieved.context(), question);
        String answer = ollamaService.generate(prompt);

        long elapsed = System.currentTimeMillis() - started;
        log.info("Answered in {} ms | sources={}", elapsed, retrieved.sources());

        return AnswerResponse.builder()
                .question(question)
                .answer(answer)
                .sources(retrieved.sources())
                .generationTimeMs(elapsed)
                .build();
    }

    private RetrievedContext retrieveContext(String question, String requestedFile) {
        Set<String> queryTokens = TextRelevanceScorer.tokenize(question);
        Set<String> expandedTokens = TextRelevanceScorer.expandWithSynonyms(queryTokens);
        log.debug("Query tokens: {} | Expanded: {}", queryTokens, expandedTokens);

        // Pinned file: user selected a specific file → search within it
        if (requestedFile != null && !requestedFile.isBlank()) {
            String content = repository.readFile(requestedFile);
            String extracted = TextRelevanceScorer.extractRelevantSections(
                    content, queryTokens, knowledgeProperties.getMaxContextChars());
            log.debug("Pinned file '{}': extracted {} chars", requestedFile, extracted.length());
            return new RetrievedContext(extracted, List.of(requestedFile));
        }

        // Re-list files every call → new files are auto-detected automatically
        List<FileInfo> files = repository.listFiles();
        if (files.isEmpty()) {
            log.warn("Knowledge base is empty");
            return new RetrievedContext("", List.of());
        }

        // Score all files semantically
        List<ScoredFile> scored = new ArrayList<>();
        for (FileInfo info : files) {
            try {
                String content = repository.readFile(info.getName());
                Set<String> docTokens = TextRelevanceScorer.tokenize(content);
                int s = TextRelevanceScorer.scoreWithFileName(queryTokens, docTokens, info.getName());
                scored.add(new ScoredFile(info.getName(), content, s));
                log.debug("  score({}) = {}", info.getName(), s);
            } catch (Exception e) {
                log.warn("Could not read file {}: {}", info.getName(), e.getMessage());
            }
        }

        // Sort by score descending
        scored.sort(Comparator.comparingInt((ScoredFile sf) -> sf.score()).reversed());

        // Candidates: files with score > 0, limited to TOP_K_FILES
        List<ScoredFile> candidates = scored.stream()
                .filter(sf -> sf.score() > 0)
                .limit(TOP_K_FILES)
                .toList();

        // If no scored match found, use top-3 files as fallback
        // (ensures we always try to answer from the most likely sources)
        if (candidates.isEmpty()) {
            log.debug("No semantic match — using top-3 files as fallback");
            candidates = scored.stream().limit(3).toList();
        }

        if (candidates.isEmpty()) {
            return new RetrievedContext("", List.of());
        }

        // Build merged context: relevant sections from each candidate file
        StringBuilder ctx = new StringBuilder();
        List<String> sources = new ArrayList<>();
        int perFile = knowledgeProperties.getMaxContextChars() / candidates.size();

        for (ScoredFile sf : candidates) {
            String extracted = TextRelevanceScorer.extractRelevantSections(
                    sf.content(), queryTokens, perFile);
            if (!extracted.isBlank()) {
                ctx.append("=== Source: ").append(sf.name()).append(" ===\n")
                   .append(extracted).append("\n\n");
                sources.add(sf.name());
            }
        }

        String result = ctx.toString().trim();
        // Truncate to max context size if needed
        if (result.length() > knowledgeProperties.getMaxContextChars()) {
            result = result.substring(0, knowledgeProperties.getMaxContextChars());
        }

        log.debug("Final context: {} chars from {} sources", result.length(), sources.size());
        return new RetrievedContext(result, sources);
    }

    private record ScoredFile(String name, String content, int score) {}
    private record RetrievedContext(String context, List<String> sources) {}
}
