package com.airtribe.filesystemassistant.domain_records;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record AssistantStatusResult(
        boolean available,
        String activeProvider,
        String activeModel,
        boolean openaiConfigured,
        boolean ollamaReachable,
        List<String> ollamaModels,
        String message
) {}
