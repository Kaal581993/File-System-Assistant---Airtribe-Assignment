package com.airtribe.filesystemassistant.domain_records;

public class KeywordMatchBuilder {
    private int lineNumber;
    private String contextSnippet;
    private int startPosition;
    private int endPosition;

    public static KeywordMatchBuilder builder() {
        return new KeywordMatchBuilder();
    }

    public KeywordMatchBuilder lineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
        return this;
    }

    public KeywordMatchBuilder contextSnippet(String contextSnippet) {
        this.contextSnippet = contextSnippet;
        return this;
    }

    public KeywordMatchBuilder startPosition(int startPosition) {
        this.startPosition = startPosition;
        return this;
    }

    public KeywordMatchBuilder endPosition(int endPosition) {
        this.endPosition = endPosition;
        return this;
    }

    public KeywordMatch build() {
        return new KeywordMatch(lineNumber, contextSnippet, startPosition, endPosition);
    }
}
