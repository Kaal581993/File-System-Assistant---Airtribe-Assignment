package com.airtribe.filesystemassistant.domain_records;

import io.micronaut.serde.annotation.Serdeable;
import io.micronaut.sourcegen.annotations.StagedBuilder;

@Serdeable
@StagedBuilder
public record FileWriteResult(
        boolean success,
        String path,
        long bytesWritten,
        String message
) {}



/**
 *
 *
 * Usage in write_file Tool
 * On Success:
 *
 * byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
 * Files.createDirectories(targetPath.getParent());
 * Files.write(targetPath, bytes);
 *
 * return FileWriteResultBuilder.builder()
 *         .success(true)
 *         .path(targetPath.toAbsolutePath().toString())
 *         .bytesWritten(bytes.length)
 *         .message("File written successfully")
 *         .build();
 * On Failure:
 *
 * return FileWriteResultBuilder.builder()
 *         .success(false)
 *         .path(filepath)
 *         .bytesWritten(0L)
 *         .message("Failed to write file: " + e.getMessage())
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