package com.airtribe.filesystemassistant.domain_records;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import io.micronaut.sourcegen.annotations.StagedBuilder;

@Serdeable
@StagedBuilder
public record FileReadResult(
        OperationStatus status,          // Stage 1 (Mandatory)
        int wordCount,                   // Stage 2 (Mandatory - 0 on error)
        int characterCount,              // Stage 3 (Mandatory - 0 on error)
        @Nullable String content,        // Optional (null on error)
        @Nullable FileMetaData metadata, // Optional (null if file not found)
        @Nullable String errorMessage    // Optional (null on success)
) {}


/**
 *
 * 3. Usage in  read_file Tool
 * On Success:
 *
 *
 *
 *
 * String extractedText = parseDocument(path); // PDFBox / POI / Files.readString
 * int charCount = extractedText.length();
 * int words = extractedText.isBlank() ? 0 : extractedText.trim().split("\\s+").length;
 *
 * return FileReadResultBuilder.builder()
 *         .status(OperationStatus.SUCCESS)
 *         .wordCount(words)
 *         .characterCount(charCount)
 *         .content(extractedText)
 *         .metadata(fileMetaData)
 *         .build(); // errorMessage defaults to null
 *
 *
 *
 * On Failure (Graceful Error Handling):
 *
 * return FileReadResultBuilder.builder()
 *         .status(OperationStatus.ERROR)
 *         .wordCount(0)
 *         .characterCount(0)
 *         .errorMessage("Unsupported or unreadable file: " + e.getMessage())
 *         .build(); // content and metadata default to null
 * Why This Design Works Well for LLM Tool Calling
 * Compact JSON payload: By default, Micronaut Serialization (@Serdeable) omits null properties from serialized JSON, so on SUCCESS the LLM doesn't receive noisy "errorMessage": null tokens, and on ERROR it gets a clean, minimal failure object.
 *
 * Compile-time safety: You cannot accidentally return a FileReadResult without explicitly setting status, wordCount, and characterCount.
 * */