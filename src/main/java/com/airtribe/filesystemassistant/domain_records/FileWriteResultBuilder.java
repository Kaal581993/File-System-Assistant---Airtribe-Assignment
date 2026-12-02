package com.airtribe.filesystemassistant.domain_records;

public class FileWriteResultBuilder {
    private boolean success;
    private String path;
    private long bytesWritten;
    private String message;

    public static FileWriteResultBuilder builder() {
        return new FileWriteResultBuilder();
    }

    public FileWriteResultBuilder success(boolean success) {
        this.success = success;
        return this;
    }

    public FileWriteResultBuilder path(String path) {
        this.path = path;
        return this;
    }

    public FileWriteResultBuilder bytesWritten(long bytesWritten) {
        this.bytesWritten = bytesWritten;
        return this;
    }

    public FileWriteResultBuilder message(String message) {
        this.message = message;
        return this;
    }

    public FileWriteResult build() {
        return new FileWriteResult(success, path, bytesWritten, message);
    }
}
