# AI Knowledge Base - Improvements

## Problems Fixed

### 1. Inconsistent / Missing Answers
**Root cause:** The tokenizer used exact word matching only, so synonyms and alternate phrasings failed to find the right file.

**Fix:** `TextRelevanceScorer` now:
- Expands query tokens with a synonym dictionary (e.g., "salary" → "pay, wage, compensation, ctc")
- Uses partial/substring matching for flexible word matching
- Boosts score when a query keyword matches the file name (e.g., asking about "workers" boosts `Workers.txt`)

### 2. New TXT Files Not Detected
**Root cause:** Files were not re-read on each request.

**Fix:** `RagService.retrieveContext()` now calls `repository.listFiles()` on **every** request, so any file added to `data/knowledge/` is automatically picked up without restarting the server.

### 3. Context Too Small (4000 chars)
**Root cause:** `max-context-chars: 4000` in `application.yml` was too small, causing large files to be cut off before the relevant content.

**Fix:** Increased to `max-context-chars: 12000`. Also, `extractRelevantSections()` now intelligently extracts only the lines/paragraphs that are relevant to the question rather than blindly taking the first N characters.

### 4. Prompt Too Restrictive
**Root cause:** The prompt said "Maximum 1 sentence" and "Do not explain", causing the model to give truncated or unhelpful responses.

**Fix:** Updated `PromptBuilder` to allow 1-3 sentence answers, handles all data formats (key-value, lists, paragraphs, tables), and gives clearer grounding instructions.

### 5. Mixed-Format Data
**Root cause:** The system had no awareness that files can contain key-value pairs (`Salary: 30000`), bullet lists, headers, etc.

**Fix:** The prompt now explicitly tells the model to read all formats carefully. The `extractRelevantSections()` method preserves surrounding context lines so key-value relationships aren't lost.

## How Auto-Detection of New Files Works

Just add a `.txt` file to `data/knowledge/`. The next question asked will automatically include it — no restart needed. Example:

```
data/knowledge/
├── accessories.txt
├── laptop.txt
├── mobile.txt
├── SCHOOL.txt
├── Workers.txt
└── MyNewFile.txt   ← Automatically detected on next query
```

## Files Changed

- `src/main/java/com/aikb/util/TextRelevanceScorer.java` — Enhanced scoring with synonyms, partial match, filename boost, section extraction
- `src/main/java/com/aikb/service/RagService.java` — Always-fresh file reading, smart section extraction per file
- `src/main/java/com/aikb/service/PromptBuilder.java` — Better prompt for accurate, complete answers
- `src/main/resources/application.yml` — Increased context window, lower temperature for factual accuracy
