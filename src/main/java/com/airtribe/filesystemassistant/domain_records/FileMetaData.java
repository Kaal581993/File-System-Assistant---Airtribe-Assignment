package com.airtribe.filesystemassistant.domain_records;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import io.micronaut.sourcegen.annotations.StagedBuilder;
import java.time.Instant;

@Serdeable
@StagedBuilder
public record FileMetaData(
        String fileName,
        String filePath,
        String fileExtension,
        long fileSizeInBytes,
        Instant fileCreationDate,
        Instant fileLastModifiedTime,
        @Nullable Instant fileLastAccessTime // Optional since some OS filesystems don't track access time
) implements Comparable<FileMetaData> {
    @Override
    public int compareTo(FileMetaData other) {
        return fileName.compareTo(other.fileName);
    }
}

/**
 *
 *
 * How Will I  Build It in my list_files Tool
 * With @StagedBuilder active, Micronaut SourceGen generates FileMetaDataBuilder, which you invoke in your file-listing service like this:
 *
 * Java
 * BasicFileAttributes attrs = Files
 *                              .readAttributes(
 *                                  path,
 *                                  BasicFileAttributes.class);
 *
 * FileMetaData meta = FileMetaDataBuilder.builder()
 *         .fileName(path.getFileName().toString())
 *         .filePath(path.toAbsolutePath().toString())
 *         .fileExtension(extension)
 *         .fileSizeInBytes(attrs.size())
 *         .fileCreationDate(attrs.creationTime().toInstant())
 *         .fileLastModifiedTime(attrs.lastModifiedTime().toInstant())
 *         .fileLastAccessTime(attrs.lastAccessTime().toInstant())
 *         .build();
 *
 *
 * **/