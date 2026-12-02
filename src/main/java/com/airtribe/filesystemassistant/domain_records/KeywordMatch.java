package com.airtribe.filesystemassistant.domain_records;

import io.micronaut.serde.annotation.Serdeable;
import io.micronaut.sourcegen.annotations.StagedBuilder;

@Serdeable
@StagedBuilder
public record KeywordMatch(
        int lineNumber,
        String contextSnippet,
        int startPosition,
        int endPosition
) {}