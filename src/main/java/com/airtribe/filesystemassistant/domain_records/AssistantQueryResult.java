package com.airtribe.filesystemassistant.domain_records;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record AssistantQueryResult(
        boolean success,
        @Nullable String answer,
        String provider,
        String model,
        List<ToolCallTrace> toolCalls,
        @Nullable Integer totalTokens,
        @Nullable String errorMessage
) {}
