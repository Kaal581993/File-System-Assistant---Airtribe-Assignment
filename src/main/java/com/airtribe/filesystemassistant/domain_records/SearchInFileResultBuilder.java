package com.airtribe.filesystemassistant.domain_records;

import java.util.List;

public class SearchInFileResultBuilder {
    private OperationStatus status;
    private String filePath;
    private String keyword;
    private int totalMatches;
    private List<KeywordMatch> matches;
    private String errorMessage;

    public static SearchInFileResultBuilder builder() {
        return new SearchInFileResultBuilder();
    }

    public SearchInFileResultBuilder status(OperationStatus status) {
        this.status = status;
        return this;
    }

    public SearchInFileResultBuilder filePath(String filePath) {
        this.filePath = filePath;
        return this;
    }

    public SearchInFileResultBuilder keyword(String keyword) {
        this.keyword = keyword;
        return this;
    }

    public SearchInFileResultBuilder totalMatches(int totalMatches) {
        this.totalMatches = totalMatches;
        return this;
    }

    public SearchInFileResultBuilder matches(List<KeywordMatch> matches) {
        this.matches = matches;
        return this;
    }

    public SearchInFileResultBuilder errorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
        return this;
    }

    public SearchInFileResult build() {
        return new SearchInFileResult(status, filePath, keyword, totalMatches, matches, errorMessage);
    }
}
