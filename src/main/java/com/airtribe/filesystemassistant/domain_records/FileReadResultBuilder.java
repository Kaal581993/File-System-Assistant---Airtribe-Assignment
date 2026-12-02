package com.airtribe.filesystemassistant.domain_records;

public class FileReadResultBuilder {
    private OperationStatus status;
    private int wordCount;
    private int characterCount;
    private String content;
    private FileMetaData metadata;
    private String errorMessage;

    public static FileReadResultBuilder builder() {
        return new FileReadResultBuilder();
    }

    public FileReadResultBuilder status(OperationStatus status) {
        this.status = status;
        return this;
    }

    public FileReadResultBuilder wordCount(int wordCount) {
        this.wordCount = wordCount;
        return this;
    }

    public FileReadResultBuilder characterCount(int characterCount) {
        this.characterCount = characterCount;
        return this;
    }

    public FileReadResultBuilder content(String content) {
        this.content = content;
        return this;
    }

    public FileReadResultBuilder metadata(FileMetaData metadata) {
        this.metadata = metadata;
        return this;
    }

    public FileReadResultBuilder errorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
        return this;
    }

    public FileReadResult build() {
        return new FileReadResult(status, wordCount, characterCount, content, metadata, errorMessage);
    }
}
