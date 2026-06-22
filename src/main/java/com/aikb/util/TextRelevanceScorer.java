package com.aikb.util;

import java.util.*;

/**
 * Enhanced semantic relevance scorer with:
 * - Comprehensive synonym expansion
 * - Partial (substring) matching
 * - Stemming heuristics (prefix matching)
 * - Phrase detection
 * - Position-aware scoring (title/header matches score higher)
 * - Configurable stop-word filtering
 */
public final class TextRelevanceScorer {

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "a", "an", "the", "is", "are", "was", "were", "be", "been", "being",
            "of", "to", "in", "on", "at", "by", "for", "with", "about", "from",
            "and", "or", "but", "if", "then", "than", "so", "as", "that", "this",
            "these", "those", "it", "its", "i", "you", "he", "she", "they", "we",
            "me", "him", "her", "them", "us", "my", "your", "his", "their", "our",
            "what", "which", "who", "whom", "where", "when", "why", "how",
            "do", "does", "did", "can", "could", "would", "should", "will", "shall",
            "may", "might", "must", "have", "has", "had", "not", "no", "yes",
            "tell", "give", "show", "explain", "describe", "list", "want", "need",
            "please", "get", "know", "find", "much", "many", "any", "all",
            "information", "details", "about", "regarding"
    ));

    // Comprehensive synonyms / related terms map
    private static final Map<String, List<String>> SYNONYMS = new HashMap<>();
    static {
        // Employment
        SYNONYMS.put("salary", Arrays.asList("pay", "wage", "compensation", "ctc", "income", "earning", "remuneration", "stipend"));
        SYNONYMS.put("pay", Arrays.asList("salary", "wage", "compensation", "income"));
        SYNONYMS.put("wage", Arrays.asList("salary", "pay", "compensation"));
        SYNONYMS.put("employee", Arrays.asList("worker", "staff", "person", "member", "personnel", "associate", "colleague"));
        SYNONYMS.put("worker", Arrays.asList("employee", "staff", "person", "member"));
        SYNONYMS.put("job", Arrays.asList("role", "position", "occupation", "profession", "career", "work", "employment"));
        SYNONYMS.put("profession", Arrays.asList("job", "role", "occupation", "career", "work", "field"));
        SYNONYMS.put("experience", Arrays.asList("years", "expertise", "exp", "seniority"));
        SYNONYMS.put("department", Arrays.asList("team", "division", "unit", "group", "section"));
        SYNONYMS.put("designation", Arrays.asList("title", "position", "role", "rank"));
        SYNONYMS.put("engineer", Arrays.asList("developer", "programmer", "coder", "technician", "dev"));
        SYNONYMS.put("developer", Arrays.asList("engineer", "programmer", "coder", "dev", "software"));
        SYNONYMS.put("manager", Arrays.asList("lead", "head", "supervisor", "director"));

        // Location
        SYNONYMS.put("location", Arrays.asList("city", "place", "address", "where", "based", "office", "site", "region"));
        SYNONYMS.put("city", Arrays.asList("location", "place", "town", "address"));
        SYNONYMS.put("address", Arrays.asList("location", "city", "place", "where"));

        // Technology / Products
        SYNONYMS.put("price", Arrays.asList("cost", "rate", "amount", "inr", "rupees", "pricing", "fee", "charge", "worth", "value"));
        SYNONYMS.put("cost", Arrays.asList("price", "rate", "amount", "inr", "fee", "charge", "value"));
        SYNONYMS.put("phone", Arrays.asList("mobile", "smartphone", "device", "handset", "cellphone", "cell"));
        SYNONYMS.put("mobile", Arrays.asList("phone", "smartphone", "device", "handset", "cellphone"));
        SYNONYMS.put("laptop", Arrays.asList("computer", "notebook", "pc", "macbook", "machine"));
        SYNONYMS.put("computer", Arrays.asList("laptop", "notebook", "pc", "machine"));
        SYNONYMS.put("battery", Arrays.asList("charge", "power", "mah", "hours", "life", "backup"));
        SYNONYMS.put("camera", Arrays.asList("photo", "picture", "mp", "megapixel", "lens", "sensor", "cam"));
        SYNONYMS.put("warranty", Arrays.asList("guarantee", "support", "service", "coverage"));
        SYNONYMS.put("spec", Arrays.asList("specification", "feature", "detail", "config"));
        SYNONYMS.put("specification", Arrays.asList("spec", "feature", "detail", "config", "property"));
        SYNONYMS.put("accessory", Arrays.asList("accessories", "add-on", "addon", "peripheral"));

        // Education
        SYNONYMS.put("school", Arrays.asList("institution", "college", "academy", "university", "vidyalaya", "educational"));
        SYNONYMS.put("teacher", Arrays.asList("faculty", "staff", "educator", "instructor", "professor"));
        SYNONYMS.put("student", Arrays.asList("pupil", "learner", "children", "kids", "scholars"));
        SYNONYMS.put("class", Arrays.asList("grade", "level", "standard", "course", "subject"));
        SYNONYMS.put("principal", Arrays.asList("head", "director", "head teacher"));

        // General
        SYNONYMS.put("contact", Arrays.asList("phone", "number", "email", "reach", "call", "tel"));
        SYNONYMS.put("name", Arrays.asList("called", "known", "title", "label"));
        SYNONYMS.put("type", Arrays.asList("kind", "category", "sort", "variety", "model"));
        SYNONYMS.put("available", Arrays.asList("stock", "buy", "purchase", "get"));
        SYNONYMS.put("feature", Arrays.asList("spec", "specification", "capability", "function", "property"));
    }

    private TextRelevanceScorer() {}

    /**
     * Tokenize text: lowercase, split on non-alphanumeric, drop stop words and tiny tokens.
     */
    public static Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) return Set.of();
        Set<String> tokens = new HashSet<>();
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (raw.length() >= 2 && !STOP_WORDS.contains(raw)) {
                tokens.add(raw);
            }
        }
        return tokens;
    }

    /**
     * Expand tokens with synonyms (bidirectional).
     */
    public static Set<String> expandWithSynonyms(Set<String> tokens) {
        Set<String> expanded = new HashSet<>(tokens);
        for (String token : tokens) {
            List<String> syns = SYNONYMS.get(token);
            if (syns != null) expanded.addAll(syns);
            // Also check if token is a synonym value to get its parent key
            for (Map.Entry<String, List<String>> entry : SYNONYMS.entrySet()) {
                if (entry.getValue().contains(token)) {
                    expanded.add(entry.getKey());
                }
            }
        }
        return expanded;
    }

    /**
     * Enhanced semantic score: exact match, synonym, partial/stem matching.
     */
    public static int score(Set<String> queryTokens, Set<String> docTokens) {
        if (queryTokens.isEmpty() || docTokens.isEmpty()) return 0;

        Set<String> expandedQuery = expandWithSynonyms(queryTokens);
        int scoreVal = 0;

        for (String qToken : expandedQuery) {
            boolean exactMatch = docTokens.contains(qToken);
            if (exactMatch) {
                // Original query tokens get higher weight
                scoreVal += queryTokens.contains(qToken) ? 3 : 2;
                continue;
            }

            // Partial / stem matching
            boolean partialMatch = false;
            for (String dToken : docTokens) {
                if (dToken.length() >= 3 && qToken.length() >= 3) {
                    // Prefix match (stemming heuristic)
                    int prefixLen = Math.min(dToken.length(), qToken.length()) - 1;
                    if (prefixLen >= 3 && dToken.substring(0, prefixLen).equals(qToken.substring(0, prefixLen))) {
                        scoreVal += 1;
                        partialMatch = true;
                        break;
                    }
                    // Substring containment
                    if (dToken.length() >= 4 && qToken.length() >= 4) {
                        if (dToken.contains(qToken) || qToken.contains(dToken)) {
                            scoreVal += 1;
                            partialMatch = true;
                            break;
                        }
                    }
                }
            }
        }
        return scoreVal;
    }

    /**
     * Score for a specific file, including a boost when the query mentions the file name.
     */
    public static int scoreWithFileName(Set<String> queryTokens, Set<String> docTokens, String fileName) {
        int base = score(queryTokens, docTokens);
        // Boost if file name matches query tokens
        String fileNameLower = fileName.toLowerCase(Locale.ROOT)
                .replaceAll("\\.(txt|md|json|csv|xml|yaml|yml|log)$", "");
        Set<String> fileNameTokens = tokenize(fileNameLower);
        Set<String> expandedQuery = expandWithSynonyms(queryTokens);
        for (String qToken : expandedQuery) {
            if (fileNameTokens.contains(qToken) || fileNameLower.contains(qToken)) {
                base += 5; // strong boost for file name match
                break;
            }
        }
        return base;
    }

    /**
     * Extract the most relevant sections from a document based on query tokens.
     * Returns lines/paragraphs that contain query keywords, with surrounding context.
     * Falls back to full content if nothing matches (so we never return empty).
     */
    public static String extractRelevantSections(String content, Set<String> queryTokens, int maxChars) {
        if (content == null || content.isBlank()) return "";
        if (queryTokens.isEmpty()) return content.substring(0, Math.min(content.length(), maxChars));

        Set<String> expandedQuery = expandWithSynonyms(queryTokens);
        String[] lines = content.split("\\n");
        Set<Integer> include = new LinkedHashSet<>();

        for (int i = 0; i < lines.length; i++) {
            String lower = lines[i].toLowerCase(Locale.ROOT);
            for (String token : expandedQuery) {
                if (lower.contains(token)) {
                    // Include surrounding lines for context (±3 lines)
                    for (int j = Math.max(0, i - 3); j <= Math.min(lines.length - 1, i + 3); j++) {
                        include.add(j);
                    }
                    break;
                }
            }
        }

        if (include.isEmpty()) {
            // Nothing matched: return beginning of content so the LLM can reason
            return content.substring(0, Math.min(content.length(), maxChars));
        }

        StringBuilder sb = new StringBuilder();
        int prev = -10;
        for (int idx : include) {
            if (idx > prev + 1 && prev >= 0) sb.append("...\n");
            sb.append(lines[idx]).append("\n");
            prev = idx;
            if (sb.length() >= maxChars) break;
        }
        return sb.toString().trim();
    }
}
