package com.airtribe.filesystemassistant.domain_records;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import io.micronaut.sourcegen.annotations.StagedBuilder;
import java.util.List;

@Serdeable
@StagedBuilder
public record SearchInFileResult(
        OperationStatus status,          // Stage 1 (Mandatory)
        String filePath,                 // Stage 2 (Mandatory)
        String keyword,                  // Stage 3 (Mandatory)
        int totalMatches,                // Stage 4 (Mandatory - 0 if none/error)
        List<KeywordMatch> matches,      // Stage 5 (Mandatory - List.of() if none/error)
        @Nullable String errorMessage    // Optional (null on success)
) {

}




/***
 * Usage in search_in_file Tool
 * On Success:
 *
 * return SearchInFileResultBuilder.builder()
 *         .status(OperationStatus.SUCCESS)
 *         .filePath(filePath)
 *         .keyword(keyword)
 *         .totalMatches(matches.size())
 *         .matches(matches)
 *         .errorMessage(null)
 *         .build();
 * On Failure:
 *
 * return SearchInFileResultBuilder.builder()
 *         .status(OperationStatus.FAILURE)
 *         .filePath(filePath)
 *         .keyword(keyword)
 *         .totalMatches(0)
 *         .matches(List.of())
 *         .errorMessage("Failed to search in file: " + e.getMessage())
 *         .build();
 * Summary Across All 4 Domain Records
 * FileMetaData: record + @Serdeable + @StagedBuilder + Comparable<FileMetaData> (because list_files returns a sorted list).
 *
 * FileReadResult: record + @Serdeable + @StagedBuilder (single tool result, no Comparable/Cloneable).
 *
 * FileWriteResult: record + @Serdeable + @StagedBuilder (single tool result, all 4 fields mandatory).
 *
 * FileSearchResult / SearchMatch (for search_in_file): Same record + @Serdeable + @StagedBuilder pattern—nested List<SearchMatch> inside FileSearchResult.
 *
 *
 *
 *
 * */

/**
 *
 * 3. Implementation Logic for search_in_file
 * Key Details to Handle Properly
 * Extract text first: Reuse your read_file parser logic so search_in_file
 * works seamlessly across .pdf, .docx, and .txt resumes (not just .txt).
 *
 * Line numbers + character offsets + surrounding context: Split the extracted
 * text into lines (content.split("\\R")) so lineNumber is accurate
 * (1-indexed), and extract a fixed character window (e.g.,
 * ±
 * 60
 * ±60 chars around the match) for contextSnippet so huge single-line
 * PDF paragraphs don't flood the LLM's context window.
 *
 * Case-insensitive matching without regex injection: Use
 * Pattern.compile(Pattern.quote(keyword), Pattern.CASE_INSENSITIVE)
 * so keywords like "C++" or ".NET" don't throw PatternSyntaxException.
 *
 * Example Service Implementation:
 * Java
 * public SearchInFileResult searchInFile(String filepath, String keyword) {
 *     if (keyword == null || keyword.isBlank()) {
 *         return SearchInFileResultBuilder.builder()
 *                 .status(OperationStatus.ERROR)
 *                 .filePath(filepath)
 *                 .keyword(keyword == null ? "" : keyword)
 *                 .totalMatches(0)
 *                 .matches(List.of())
 *                 .errorMessage("Keyword must not be empty")
 *                 .build();
 *     }
 *
 *     FileReadResult readResult = readFile(filepath);
 *     if (readResult.status() == OperationStatus.ERROR || readResult.content() == null) {
 *         return SearchInFileResultBuilder.builder()
 *                 .status(OperationStatus.ERROR)
 *                 .filePath(filepath)
 *                 .keyword(keyword)
 *                 .totalMatches(0)
 *                 .matches(List.of())
 *                 .errorMessage(readResult.errorMessage())
 *                 .build();
 *     }
 *
 *     List<KeywordMatch> matches = new ArrayList<>();
 *     Pattern pattern = Pattern.compile(Pattern.quote(keyword), Pattern.CASE_INSENSITIVE);
 *     String[] lines = readResult.content().split("\\R");
 *     int contextWindow = 60;
 *
 *     for (int i = 0; i < lines.length; i++) {
 *         String line = lines[i];
 *         Matcher matcher = pattern.matcher(line);
 *
 *         while (matcher.find()) {
 *             int start = matcher.start();
 *             int end = matcher.end();
 *
 *             int snippetStart = Math.max(0, start - contextWindow);
 *             int snippetEnd = Math.min(line.length(), end + contextWindow);
 *             String snippet = line.substring(snippetStart, snippetEnd).trim();
 *
 *             matches.add(KeywordMatchBuilder.builder()
 *                     .lineNumber(i + 1)
 *                     .contextSnippet(snippet)
 *                     .startPosition(start)
 *                     .endPosition(end)
 *                     .build());
 *         }
 *     }
 *
 *     return SearchInFileResultBuilder.builder()
 *             .status(OperationStatus.SUCCESS)
 *             .filePath(readResult.metadata() != null ? readResult.metadata().filePath() : filepath)
 *             .keyword(keyword)
 *             .totalMatches(matches.size())
 *             .matches(List.copyOf(matches)) // Immutable list copy
 *             .build();
 * }
 * Why List.copyOf(matches) and List.of() Matter
 * Returning an empty List.of() instead of null on zero matches or
 * errors prevents NullPointerException in downstream callers and lets
 * the LLM cleanly read "totalMatches": 0, "matches": [].
 *
 * Wrapping matches with List.copyOf(matches) keeps SearchInFileResult
 * deeply immutable end-to-end.
 *
 *
 * */