package com.airtribe.filesystemassistant.domain_records;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public record ToolCallTrace(
        String toolName,
        String arguments,
        String resultPreview,
        boolean failed,
        long durationMs
) {}
