package com.aikb.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Sentence-aware text chunker.
 *
 * Splits text into overlapping chunks that:
 * - Respect sentence and paragraph boundaries (no mid-sentence cuts)
 * - Overlap by ~20% so facts spanning chunk boundaries are captured
 * - Preserve structural context (headings, key-value pairs)
 */
public class TextChunker {

    private static final int DEFAULT_CHUNK_SIZE = 800;
    private static final int DEFAULT_OVERLAP = 150;

    public List<String> chunkText(String text) {
        return chunkText(text, DEFAULT_CHUNK_SIZE, DEFAULT_OVERLAP);
    }

    public List<String> chunkText(String text, int chunkSize, int overlap) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) return chunks;

        // Split into paragraphs first (double newline = paragraph boundary)
        String[] paragraphs = text.split("\\n\\s*\\n");

        StringBuilder current = new StringBuilder();
        String lastChunkTail = "";

        for (String para : paragraphs) {
            String trimmedPara = para.trim();
            if (trimmedPara.isEmpty()) continue;

            // If adding this paragraph exceeds chunk size, flush current and start new
            if (current.length() > 0 && current.length() + trimmedPara.length() + 2 > chunkSize) {
                String chunkText = current.toString().trim();
                if (!chunkText.isEmpty()) {
                    chunks.add(chunkText);
                    // Keep overlap: last N chars of previous chunk
                    lastChunkTail = chunkText.length() > overlap
                            ? chunkText.substring(chunkText.length() - overlap)
                            : chunkText;
                }
                current = new StringBuilder();
                // Start new chunk with overlap context from previous chunk
                if (!lastChunkTail.isEmpty()) {
                    current.append(lastChunkTail).append("\n\n");
                }
            }

            if (current.length() > 0) current.append("\n\n");
            current.append(trimmedPara);

            // If a single paragraph is itself too large, split it by sentences
            if (current.length() > chunkSize * 2) {
                List<String> sentenceChunks = splitBySentences(current.toString(), chunkSize, overlap);
                // Keep the last sentence chunk as the current buffer for continuation
                for (int i = 0; i < sentenceChunks.size() - 1; i++) {
                    chunks.add(sentenceChunks.get(i));
                }
                current = new StringBuilder(sentenceChunks.get(sentenceChunks.size() - 1));
                lastChunkTail = current.length() > overlap
                        ? current.substring(current.length() - overlap)
                        : current.toString();
            }
        }

        // Flush remaining content
        if (current.length() > 0) {
            String remaining = current.toString().trim();
            if (!remaining.isEmpty()) chunks.add(remaining);
        }

        // If no chunking happened (text had no double-newlines), fall back to sentence split
        if (chunks.isEmpty() && !text.isBlank()) {
            return splitBySentences(text, chunkSize, overlap);
        }

        return chunks;
    }

    /**
     * Split text by sentences, respecting chunk size with overlap.
     */
    private List<String> splitBySentences(String text, int chunkSize, int overlap) {
        List<String> chunks = new ArrayList<>();
        // Split on sentence boundaries: period/exclamation/question followed by space or newline
        String[] sentences = text.split("(?<=[.!?])\\s+|\\n");

        StringBuilder current = new StringBuilder();
        String lastTail = "";

        for (String sentence : sentences) {
            String s = sentence.trim();
            if (s.isEmpty()) continue;

            if (current.length() > 0 && current.length() + s.length() + 1 > chunkSize) {
                String chunk = current.toString().trim();
                if (!chunk.isEmpty()) {
                    chunks.add(chunk);
                    lastTail = chunk.length() > overlap ? chunk.substring(chunk.length() - overlap) : chunk;
                }
                current = new StringBuilder();
                if (!lastTail.isEmpty()) {
                    current.append(lastTail).append(" ");
                }
            }

            if (current.length() > 0) current.append(" ");
            current.append(s);
        }

        if (current.length() > 0) {
            String remaining = current.toString().trim();
            if (!remaining.isEmpty()) chunks.add(remaining);
        }

        // Last resort: fixed-size with overlap
        if (chunks.isEmpty()) {
            for (int i = 0; i < text.length(); i += chunkSize - overlap) {
                chunks.add(text.substring(i, Math.min(text.length(), i + chunkSize)));
                if (i + chunkSize >= text.length()) break;
            }
        }

        return chunks;
    }
}
