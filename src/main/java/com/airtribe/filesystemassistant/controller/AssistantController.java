package com.airtribe.filesystemassistant.controller;

import com.airtribe.filesystemassistant.domain_records.AssistantQueryResult;
import com.airtribe.filesystemassistant.domain_records.AssistantStatusResult;
import com.airtribe.filesystemassistant.tool.ToolCaller;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Map;

@Controller("/api/assistant")
public class AssistantController {

    private final ToolCaller toolCaller;

    @Inject
    public AssistantController(ToolCaller toolCaller) {
        this.toolCaller = toolCaller;
    }

    @Get("/status")
    public HttpResponse<AssistantStatusResult> status() {
        return HttpResponse.ok(toolCaller.getStatus());
    }

    @Post("/query")
    public HttpResponse<?> query(@Body AssistantQueryRequest request) {
        if (request == null || request.query() == null || request.query().isBlank()) {
            return HttpResponse.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("field", "query", "message", "Query is required"));
        }

        AssistantQueryResult result = toolCaller.processQueryDetailed(
                request.query(),
                request.directory(),
                request.provider(),
                request.model(),
                request.apiKey()
        );

        return HttpResponse.ok(result);
    }

    @Serdeable
    public record AssistantQueryRequest(
            String query,
            @Nullable String directory,
            @Nullable String provider,
            @Nullable String model,
            @Nullable String apiKey
    ) {}
}
