package com.airtribe.filesystemassistant.domain_records;

import java.time.Instant;

public class FileMetaDataBuilder {
    private String fileName;
    private String filePath;
    private String fileExtension;
    private long fileSizeInBytes;
    private Instant fileCreationDate;
    private Instant fileLastModifiedTime;
    private Instant fileLastAccessTime;

    public static FileMetaDataBuilder builder() {
        return new FileMetaDataBuilder();
    }

    public FileMetaDataBuilder fileName(String fileName) {
        this.fileName = fileName;
        return this;
    }

    public FileMetaDataBuilder filePath(String filePath) {
        this.filePath = filePath;
        return this;
    }

    public FileMetaDataBuilder fileExtension(String fileExtension) {
        this.fileExtension = fileExtension;
        return this;
    }

    public FileMetaDataBuilder fileSizeInBytes(long fileSizeInBytes) {
        this.fileSizeInBytes = fileSizeInBytes;
        return this;
    }

    public FileMetaDataBuilder fileCreationDate(Instant fileCreationDate) {
        this.fileCreationDate = fileCreationDate;
        return this;
    }

    public FileMetaDataBuilder fileLastModifiedTime(Instant fileLastModifiedTime) {
        this.fileLastModifiedTime = fileLastModifiedTime;
        return this;
    }

    public FileMetaDataBuilder fileLastAccessTime(Instant fileLastAccessTime) {
        this.fileLastAccessTime = fileLastAccessTime;
        return this;
    }

    public FileMetaData build() {
        return new FileMetaData(fileName, filePath, fileExtension, fileSizeInBytes, fileCreationDate, fileLastModifiedTime, fileLastAccessTime);
    }
}
